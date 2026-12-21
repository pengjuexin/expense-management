package com.crown.expense.service.resource.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiException;
import com.crown.expense.dao.resource.AccountSetMapper;
import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.AccountSetService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 统一机构服务：层级完全由 parent_id 推导。
 * 顶层（parent_id 为空）= 根节点；根节点下第一层 = 账套；更深层 = 部门。
 * 不依赖 type_id 或固定根节点 id，兼容任意真实数据。
 */
@Service
public class AccountSetServiceImpl implements AccountSetService {
    private static final Set<String> DEPARTMENT_FEE_CATEGORIES = Java8Compat.setOf("管理部门", "销售部门", "制造部门");
    private static final Map<String, String> PAYMENT_SUBJECT_NAMES = Java8Compat.mapOf(
            "100201", "基本账户", "100202", "一般账户", "100203", "其他账户");
    private final AccountSetMapper mapper;

    public AccountSetServiceImpl(AccountSetMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<AccountSet> list(Actor actor) {
        return assembleAccounts(actor.organizationId());
    }

    @Override
    public AccountSet get(String id, Actor actor) {
        String organizationId = actor.organizationId();
        List<Department> orgs = mapper.selectOrgs(organizationId);
        Map<String, Department> byId = index(orgs);
        Department node = id == null ? null : byId.get(id);
        if (node == null || !isAccountSet(node, byId)) throw ApiException.notFound("账套不存在");
        AccountSet account = toAccountSet(node);
        account.setDepartments(buildTree(departmentsUnderAccount(account.getId(), orgs, byId)));
        return account;
    }

    @Override
    public List<Department> departments(Actor actor) {
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        return departments(orgs, index(orgs));
    }

    @Override
    public Department updateDepartmentFeeCategory(String departmentId, String category, Actor actor) {
        String normalizedCategory = text(category);
        if (normalizedCategory == null || !DEPARTMENT_FEE_CATEGORIES.contains(normalizedCategory)) {
            throw ApiException.badRequest("请选择有效的部门费用分类");
        }
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        Department department = byId.get(departmentId);
        if (department == null || !isDepartment(department, byId)) {
            throw ApiException.notFound("部门不存在");
        }
        boolean hasChildren = orgs.stream().anyMatch(item -> departmentId.equals(item.getParentId()));
        if (hasChildren) throw ApiException.badRequest("仅末级部门可以修改费用分类");
        int updated = mapper.updateDepartmentFeeCategory(actor.organizationId(), departmentId,
                normalizedCategory, actor.id());
        if (updated == 0 && !normalizedCategory.equals(department.getCategory())) {
            throw ApiException.notFound("部门不存在或已停用");
        }
        department.setCategory(normalizedCategory);
        return department;
    }

    @Override
    public Map<String, Object> applicationDirectory(Actor actor) {
        List<Department> orgs = mapper.selectDirectoryOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        List<AccountSet> accounts = orgs.stream()
                .filter(org -> isAccountSet(org, byId))
                .map(this::toAccountSet)
                .collect(Collectors.toList());
        return Java8Compat.mapOf("accounts", accounts, "departments", departments(orgs, byId));
    }

    private List<Department> departments(List<Department> orgs, Map<String, Department> byId) {
        Map<String, Department> accountById = new HashMap<>();
        for (Department org : orgs) {
            if (isAccountSet(org, byId)) accountById.put(org.getId(), org);
        }
        List<Department> result = new ArrayList<>();
        for (Department org : orgs) {
            if (!isDepartment(org, byId)) continue;
            String accountSetId = accountSetOf(org, byId);
            org.setAccountSetId(accountSetId);
            Department account = accountSetId == null ? null : accountById.get(accountSetId);
            if (account != null) {
                org.setAccountSetCode(account.getCode());
                org.setAccountSetName(account.getName());
            }
            result.add(org);
        }
        return result;
    }

    @Override
    public Map<String, Object> organizationTree(Actor actor) {
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("root", rootNode(orgs, byId));
        result.put("accounts", assembleAccounts(orgs, byId));
        return result;
    }

    @Override
    public Map<String, Object> syncOrganizationTree(Actor actor) {
        // 同步按钮当前仅读取现有组织数据，不写库。
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        List<AccountSet> accounts = assembleAccounts(orgs, byId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("root", rootNode(orgs, byId));
        result.put("accounts", accounts);
        result.put("accountCount", accounts.size());
        result.put("departmentCount", countDepartments(actor.organizationId()));
        result.put("source", "local-database");
        return result;
    }

    @Override
    public boolean existsEnabledAccount(String code, Actor actor) {
        String normalized = text(code);
        if (normalized == null) return false;
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        for (Department org : orgs) {
            if (normalized.equals(org.getCode()) && isAccountSet(org, byId)
                    && "S".equalsIgnoreCase(org.getStatus())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<Map<String, Object>> paymentMethods(String accountSetCode, Actor actor) {
        String code = requireEnabledAccountSet(accountSetCode, actor);
        return mapper.selectPaymentMethods(actor.organizationId(), code);
    }

    @Override
    public Map<String, Object> paymentMethod(String accountSetCode, String paymentMethodId, Actor actor) {
        String code = requireEnabledAccountSet(accountSetCode, actor);
        String id = text(paymentMethodId);
        if (id == null) return null;
        return mapper.selectPaymentMethod(actor.organizationId(), code, id);
    }

    @Override
    public Map<String, Object> createPaymentMethod(String accountSetCode, String subjectCode,
                                                    String paymentChannelName, String auxiliaryAccount, Actor actor) {
        String code = requireEnabledAccountSet(accountSetCode, actor);
        String normalizedSubject = requirePaymentSubject(subjectCode);
        String channelName = requirePaymentChannelName(normalizedSubject, paymentChannelName);
        String account = requireAuxiliaryAccount(auxiliaryAccount);
        if (mapper.countPaymentMethod(actor.organizationId(), code, normalizedSubject, channelName, account, null) > 0) {
            throw ApiException.badRequest("该账套已配置相同的账户类型、银行名称/支付途径和支付账号");
        }
        String id = UUID.randomUUID().toString();
        mapper.insertPaymentMethod(id, actor.organizationId(), code, normalizedSubject,
                PAYMENT_SUBJECT_NAMES.get(normalizedSubject), channelName, account, actor.id());
        return mapper.selectPaymentMethod(actor.organizationId(), code, id);
    }

    @Override
    public Map<String, Object> updatePaymentMethod(String accountSetCode, String paymentMethodId,
                                                   String subjectCode, String paymentChannelName,
                                                   String auxiliaryAccount, Actor actor) {
        String code = requireEnabledAccountSet(accountSetCode, actor);
        String id = text(paymentMethodId);
        if (id == null || mapper.selectPaymentMethod(actor.organizationId(), code, id) == null) {
            throw ApiException.notFound("支付方式不存在");
        }
        String normalizedSubject = requirePaymentSubject(subjectCode);
        String channelName = requirePaymentChannelName(normalizedSubject, paymentChannelName);
        String account = requireAuxiliaryAccount(auxiliaryAccount);
        if (mapper.countPaymentMethod(actor.organizationId(), code, normalizedSubject, channelName, account, id) > 0) {
            throw ApiException.badRequest("该账套已配置相同的账户类型、银行名称/支付途径和支付账号");
        }
        mapper.updatePaymentMethod(actor.organizationId(), code, id, normalizedSubject,
                PAYMENT_SUBJECT_NAMES.get(normalizedSubject), channelName, account, actor.id());
        return mapper.selectPaymentMethod(actor.organizationId(), code, id);
    }

    @Override
    public void deletePaymentMethod(String accountSetCode, String paymentMethodId, Actor actor) {
        String code = requireEnabledAccountSet(accountSetCode, actor);
        String id = text(paymentMethodId);
        if (id == null || mapper.deletePaymentMethod(actor.organizationId(), code, id) == 0) {
            throw ApiException.notFound("支付方式不存在");
        }
    }

    private String requireEnabledAccountSet(String accountSetCode, Actor actor) {
        String code = text(accountSetCode);
        if (code == null || !existsEnabledAccount(code, actor)) throw ApiException.notFound("账套不存在或已停用");
        return code;
    }

    private String requirePaymentSubject(String subjectCode) {
        String code = text(subjectCode);
        if (code == null || !PAYMENT_SUBJECT_NAMES.containsKey(code)) {
            throw ApiException.badRequest("请选择有效的账户类型");
        }
        return code;
    }

    private String requirePaymentChannelName(String subjectCode, String paymentChannelName) {
        String channelName = text(paymentChannelName);
        if (channelName == null) {
            throw ApiException.badRequest("100203".equals(subjectCode) ? "请输入支付途径" : "请输入银行名称");
        }
        if (channelName.length() > 128) throw ApiException.badRequest("银行名称/支付途径不能超过128个字符");
        return channelName;
    }

    private String requireAuxiliaryAccount(String auxiliaryAccount) {
        String account = text(auxiliaryAccount);
        if (account == null) throw ApiException.badRequest("请输入支付账号");
        if (account.length() > 128) throw ApiException.badRequest("支付账号不能超过128个字符");
        return account;
    }

    /** 读取全部机构节点并按 parent_id 组装账套与其部门树（纯查询）。 */
    private List<AccountSet> assembleAccounts(String organizationId) {
        List<Department> orgs = mapper.selectOrgs(organizationId);
        return assembleAccounts(orgs, index(orgs));
    }

    private List<AccountSet> assembleAccounts(List<Department> orgs, Map<String, Department> byId) {
        Map<String, List<Department>> grouped = new HashMap<>();
        List<Department> accountNodes = new ArrayList<>();
        for (Department org : orgs) {
            if (isAccountSet(org, byId)) {
                accountNodes.add(org);
            } else if (isDepartment(org, byId)) {
                String accountSetId = accountSetOf(org, byId);
                if (accountSetId != null) grouped.computeIfAbsent(accountSetId, key -> new ArrayList<>()).add(org);
            }
        }
        List<AccountSet> accounts = new ArrayList<>();
        for (Department node : accountNodes) {
            AccountSet account = toAccountSet(node);
            account.setDepartments(buildTree(grouped.getOrDefault(node.getId(), Java8Compat.listOf())));
            accounts.add(account);
        }
        return accounts;
    }

    private long countDepartments(String organizationId) {
        List<Department> orgs = mapper.selectOrgs(organizationId);
        Map<String, Department> byId = index(orgs);
        long count = 0;
        for (Department org : orgs) {
            if (isDepartment(org, byId)) count++;
        }
        return count;
    }

    /** 顶层机构节点（根节点）；不存在时返回 null。 */
    private Department rootNode(List<Department> orgs, Map<String, Department> byId) {
        for (Department org : orgs) {
            if (!isTopLevel(org, byId)) continue;
            Department root = new Department();
            root.setId(org.getId());
            root.setName(org.getName());
            root.setCode(org.getCode());
            root.setParentId(null);
            root.setStatus(org.getStatus());
            root.setChildren(new ArrayList<>());
            return root;
        }
        return null;
    }

    private Map<String, Department> index(List<Department> orgs) {
        Map<String, Department> byId = new HashMap<>();
        for (Department org : orgs) byId.put(org.getId(), org);
        return byId;
    }

    /** 顶层节点：parent_id 为空，或父节点已不存在（视作根）。 */
    private boolean isTopLevel(Department node, Map<String, Department> byId) {
        String parentId = text(node.getParentId());
        return parentId == null || !byId.containsKey(parentId);
    }

    /** 沿 parent_id 向上回溯，返回根节点下第一层机构（即所属账套）标识；根节点返回 null。 */
    private String accountSetOf(Department node, Map<String, Department> byId) {
        Department topChild = null;
        Department current = node;
        Set<String> seen = new HashSet<>();
        while (current != null && seen.add(current.getId())) {
            if (isTopLevel(current, byId)) return topChild == null ? null : topChild.getId();
            topChild = current;
            current = current.getParentId() == null ? null : byId.get(current.getParentId());
        }
        return topChild == null ? null : topChild.getId();
    }

    /** 账套节点：根节点下第一层机构（自身即其所属账套）。 */
    private boolean isAccountSet(Department node, Map<String, Department> byId) {
        String accountSetId = accountSetOf(node, byId);
        return accountSetId != null && accountSetId.equals(node.getId());
    }

    /** 部门节点：位于账套之下的机构。 */
    private boolean isDepartment(Department node, Map<String, Department> byId) {
        String accountSetId = accountSetOf(node, byId);
        return accountSetId != null && !accountSetId.equals(node.getId());
    }

    private List<Department> departmentsUnderAccount(String accountId, List<Department> orgs,
                                                     Map<String, Department> byId) {
        List<Department> result = new ArrayList<>();
        for (Department org : orgs) {
            if (isDepartment(org, byId) && accountId.equals(accountSetOf(org, byId))) result.add(org);
        }
        return result;
    }

    private AccountSet toAccountSet(Department node) {
        AccountSet account = new AccountSet();
        account.setId(node.getId());
        account.setCode(node.getCode());
        account.setName(node.getName());
        account.setEnabled("S".equalsIgnoreCase(node.getStatus()));
        return account;
    }

    /** 按 parentId 将扁平部门组装为树，同级顺序沿用查询排序。 */
    private List<Department> buildTree(List<Department> flat) {
        Map<String, Department> byId = new HashMap<>();
        for (Department department : flat) {
            department.setChildren(new ArrayList<>());
            byId.put(department.getId(), department);
        }
        List<Department> roots = new ArrayList<>();
        for (Department department : flat) {
            Department parent = department.getParentId() == null ? null : byId.get(department.getParentId());
            if (parent == null) roots.add(department);
            else parent.getChildren().add(department);
        }
        return roots;
    }

    private static String text(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
