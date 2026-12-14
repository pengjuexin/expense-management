package com.crown.expense.service.resource.impl;

import com.crown.expense.common.ApiException;
import com.crown.expense.dao.resource.AccountSetMapper;
import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.AccountSetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional
    public List<AccountSet> updateOrganizationTree(List<AccountSet> body, Actor actor) {
        if (body == null) throw ApiException.badRequest("组织架构数据不能为空");
        String organizationId = actor.organizationId();
        Department root = ensureRoot(organizationId, actor.id());
        Set<String> kept = new HashSet<>();
        kept.add(root.getId());
        for (AccountSet source : body) {
            if (source == null) continue;
            String accountId = text(source.getId());
            Department account = new Department();
            account.setId(accountId == null ? UUID.randomUUID().toString() : accountId);
            account.setParentId(root.getId());
            account.setCode(nullToEmpty(source.getCode()));
            account.setName(nullToEmpty(source.getName()));
            account.setStatus(Boolean.FALSE.equals(source.getEnabled()) ? "I" : "S");
            upsertOrg(account, organizationId, actor.id());
            kept.add(account.getId());
            List<Department> departments = source.getDepartments() == null ? List.of() : source.getDepartments();
            for (Department department : departments) {
                upsertDepartmentTree(account.getId(), department, kept, actor);
            }
        }
        for (Department org : mapper.selectOrgs(organizationId)) {
            if (!kept.contains(org.getId())) mapper.deleteOrg(organizationId, org.getId(), actor.id());
        }
        return list(actor);
    }

    @Override
    public List<Department> departments(Actor actor) {
        List<Department> orgs = mapper.selectOrgs(actor.organizationId());
        return departments(orgs, index(orgs));
    }

    @Override
    public Map<String, Object> applicationDirectory(Actor actor) {
        List<Department> orgs = mapper.selectDirectoryOrgs(actor.organizationId());
        Map<String, Department> byId = index(orgs);
        List<AccountSet> accounts = orgs.stream()
                .filter(org -> isAccountSet(org, byId))
                .map(this::toAccountSet)
                .toList();
        return Map.of("accounts", accounts, "departments", departments(orgs, byId));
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
    public Map<String, Object> syncOrganizationTree(Actor actor) {
        // 同步按钮当前仅读取现有组织数据，不写库。
        List<AccountSet> accounts = assembleAccounts(actor.organizationId());
        Map<String, Object> result = new LinkedHashMap<>();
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

    /** 读取全部机构节点并按 parent_id 组装账套与其部门树（纯查询）。 */
    private List<AccountSet> assembleAccounts(String organizationId) {
        List<Department> orgs = mapper.selectOrgs(organizationId);
        Map<String, Department> byId = index(orgs);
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
            account.setDepartments(buildTree(grouped.getOrDefault(node.getId(), List.of())));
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

    /** 确保租户下存在顶层根节点；不存在时创建一个（不依赖固定 id/type）。 */
    private Department ensureRoot(String organizationId, String actorId) {
        List<Department> roots = mapper.selectRoots(organizationId);
        if (!roots.isEmpty()) return roots.get(0);
        Department root = new Department();
        root.setId(UUID.randomUUID().toString());
        root.setName("根节点");
        root.setCode("");
        root.setParentId(null);
        root.setStatus("S");
        upsertOrg(root, organizationId, actorId);
        return root;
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

    /** 递归写入部门树，并把已写入的节点标识收集到 kept 中。 */
    private void upsertDepartmentTree(String parentId, Department source, Set<String> kept, Actor actor) {
        if (source == null) return;
        Department department = new Department();
        String sourceId = text(source.getId());
        department.setId(sourceId == null ? UUID.randomUUID().toString() : sourceId);
        department.setParentId(parentId);
        department.setCode(nullToEmpty(source.getCode()));
        department.setName(nullToEmpty(source.getName()));
        department.setCategory(nullToEmpty(source.getCategory()));
        department.setRemark(nullToEmpty(source.getNote()));
        department.setStatus(normalizeStatus(source.getStatus()));
        department.setSeq(source.getSeq() == null ? 0 : source.getSeq());
        upsertOrg(department, actor.organizationId(), actor.id());
        kept.add(department.getId());
        List<Department> children = source.getChildren() == null ? List.of() : source.getChildren();
        for (Department child : children) {
            upsertDepartmentTree(department.getId(), child, kept, actor);
        }
    }

    private void upsertOrg(Department org, String organizationId, String actorId) {
        org.setStatus(normalizeStatus(org.getStatus()));
        mapper.upsertOrg(org, organizationId, actorId);
    }

    private static String normalizeStatus(String status) {
        String normalized = text(status);
        if (normalized == null) return "S";
        return "I".equalsIgnoreCase(normalized) ? "I" : "S";
    }

    private static String text(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
