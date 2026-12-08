/**
 * 账套与部门组织架构业务实现：通过 feikong_resource_account_set、feikong_resource_department 两张表维护，
 * 由服务层按 parentId 组装部门树，替代原先 account-set payload_json 中的嵌套结构。
 */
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

@Service
public class AccountSetServiceImpl implements AccountSetService {
    private final AccountSetMapper mapper;

    public AccountSetServiceImpl(AccountSetMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<AccountSet> list(Actor actor) {
        String organizationId = actor.organizationId();
        List<AccountSet> accounts = mapper.selectAccounts(organizationId);
        if (accounts.isEmpty()) return accounts;
        Map<String, List<Department>> grouped = new HashMap<>();
        for (Department department : mapper.selectDepartments(organizationId)) {
            grouped.computeIfAbsent(department.getAccountSetId(), key -> new ArrayList<>()).add(department);
        }
        for (AccountSet account : accounts) {
            account.setDepartments(buildTree(grouped.getOrDefault(account.getId(), List.of())));
        }
        return accounts;
    }

    @Override
    public AccountSet get(String id, Actor actor) {
        AccountSet account = mapper.selectAccount(actor.organizationId(), id);
        if (account == null) throw ApiException.notFound("账套不存在");
        account.setDepartments(buildTree(mapper.selectDepartmentsByAccount(actor.organizationId(), id)));
        return account;
    }

    @Override
    @Transactional
    public AccountSet save(String id, AccountSet body, Actor actor) {
        if (body == null) throw ApiException.badRequest("账套数据不能为空");
        String organizationId = actor.organizationId();
        String accountId = text(id);
        if (accountId == null) accountId = text(body.getId());
        AccountSet existing = accountId == null ? null : mapper.selectAccount(organizationId, accountId);
        if (accountId != null && existing == null && text(id) != null) throw ApiException.notFound("账套不存在");
        if (accountId == null) accountId = UUID.randomUUID().toString();

        AccountSet account = existing == null ? new AccountSet() : existing;
        account.setId(accountId);
        account.setCode(body.getCode() != null ? body.getCode().trim()
                : existing == null ? "" : nullToEmpty(existing.getCode()));
        account.setName(body.getName() != null ? body.getName().trim()
                : existing == null ? "" : nullToEmpty(existing.getName()));
        account.setEnabled(body.getEnabled() != null ? body.getEnabled()
                : existing == null || existing.getEnabled() == null ? Boolean.TRUE : existing.getEnabled());
        mapper.upsertAccount(account, organizationId, actor.id());
        if (body.getDepartments() != null) replaceDepartments(accountId, body.getDepartments(), actor);
        return get(accountId, actor);
    }

    @Override
    @Transactional
    public void delete(String id, Actor actor) {
        String organizationId = actor.organizationId();
        if (mapper.selectAccount(organizationId, id) == null) throw ApiException.notFound("账套不存在");
        mapper.deleteDepartmentsByAccount(organizationId, id);
        mapper.deleteAccount(organizationId, id);
    }

    @Override
    public List<Department> departments(Actor actor) {
        String organizationId = actor.organizationId();
        Map<String, AccountSet> accounts = new HashMap<>();
        for (AccountSet account : mapper.selectAccounts(organizationId)) accounts.put(account.getId(), account);
        List<Department> departments = mapper.selectDepartments(organizationId);
        for (Department department : departments) {
            AccountSet account = accounts.get(department.getAccountSetId());
            if (account != null) {
                department.setAccountSetCode(account.getCode());
                department.setAccountSetName(account.getName());
            }
        }
        return departments;
    }

    @Override
    @Transactional
    public Department changeDepartment(String accountId, String departmentId, String parentId, Department body,
                                       boolean delete, Actor actor) {
        String organizationId = actor.organizationId();
        AccountSet account = mapper.selectAccount(organizationId, accountId);
        if (account == null) throw ApiException.notFound("账套不存在");
        List<Department> departments = mapper.selectDepartmentsByAccount(organizationId, accountId);
        Map<String, Department> byId = new HashMap<>();
        for (Department department : departments) byId.put(department.getId(), department);

        if (delete) {
            if (departmentId == null) throw ApiException.badRequest("部门标识不能为空");
            Department target = byId.get(departmentId);
            if (target == null) throw ApiException.notFound("部门不存在");
            Set<String> ids = new HashSet<>();
            collectSubtree(departmentId, departments, ids);
            for (String id : ids) mapper.deleteDepartment(organizationId, id);
            return target;
        }

        Department department;
        if (departmentId == null) {
            if (body == null) throw ApiException.badRequest("部门数据不能为空");
            String newParentId = text(parentId);
            if (newParentId != null && !byId.containsKey(newParentId)) throw ApiException.notFound("上级部门不存在");
            department = new Department();
            String newId = text(body.getId());
            department.setId(newId == null ? UUID.randomUUID().toString() : newId);
            department.setParentId(newParentId);
        } else {
            department = byId.get(departmentId);
            if (department == null) throw ApiException.notFound("部门不存在");
            if (body != null) {
                if (body.getCode() != null) department.setCode(body.getCode().trim());
                if (body.getName() != null) department.setName(body.getName().trim());
                if (body.getCategory() != null) department.setCategory(body.getCategory().trim());
                if (body.getNote() != null) department.setNote(body.getNote().trim());
            }
        }
        department.setAccountSetId(accountId);
        department.setCode(nullToEmpty(department.getCode()));
        department.setName(nullToEmpty(department.getName()));
        department.setCategory(nullToEmpty(department.getCategory()));
        department.setNote(nullToEmpty(department.getNote()));
        mapper.upsertDepartment(department, organizationId, actor.id());
        department.setAccountSetCode(account.getCode());
        department.setAccountSetName(account.getName());
        return department;
    }

    @Override
    public Map<String, Object> syncOrganizationTree(Actor actor) {
        List<AccountSet> accounts = list(actor);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("accounts", accounts);
        result.put("accountCount", accounts.size());
        result.put("departmentCount", mapper.countDepartments(actor.organizationId()));
        result.put("source", "local-database");
        return result;
    }

    @Override
    public boolean existsEnabledAccount(String code, Actor actor) {
        String normalized = text(code);
        if (normalized == null) return false;
        AccountSet account = mapper.selectAccountByCode(actor.organizationId(), normalized);
        return account != null && Boolean.TRUE.equals(account.getEnabled());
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

    /** 账套更新携带 departments 时，先清空该账套部门再按树重建。 */
    private void replaceDepartments(String accountId, List<Department> departments, Actor actor) {
        mapper.deleteDepartmentsByAccount(actor.organizationId(), accountId);
        for (Department department : departments) {
            insertDepartmentTree(accountId, null, department, actor);
        }
    }

    private void insertDepartmentTree(String accountId, String parentId, Department source, Actor actor) {
        Department department = new Department();
        String sourceId = text(source.getId());
        department.setId(sourceId == null ? UUID.randomUUID().toString() : sourceId);
        department.setAccountSetId(accountId);
        department.setParentId(parentId);
        department.setCode(nullToEmpty(source.getCode()));
        department.setName(nullToEmpty(source.getName()));
        department.setCategory(nullToEmpty(source.getCategory()));
        department.setNote(nullToEmpty(source.getNote()));
        mapper.upsertDepartment(department, actor.organizationId(), actor.id());
        List<Department> children = source.getChildren() == null ? List.of() : source.getChildren();
        for (Department child : children) {
            insertDepartmentTree(accountId, department.getId(), child, actor);
        }
    }

    /** 收集部门自身及全部下级标识，用于级联删除。 */
    private void collectSubtree(String rootId, List<Department> departments, Set<String> ids) {
        ids.add(rootId);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Department department : departments) {
                if (department.getParentId() != null && ids.contains(department.getParentId())
                        && ids.add(department.getId())) {
                    changed = true;
                }
            }
        }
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
