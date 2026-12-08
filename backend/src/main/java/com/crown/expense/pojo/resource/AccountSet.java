/**
 * 账套基础资料，departments 为服务层组装的部门树。
 */
package com.crown.expense.pojo.resource;

import java.util.List;

public class AccountSet {
    /** 账套唯一标识。 */
    private String id;
    /** 账套编码。 */
    private String code;
    /** 账套名称。 */
    private String name;
    /** 是否启用。 */
    private Boolean enabled;
    /** 账套下的部门树（一级部门列表，children 递归下级）。 */
    private List<Department> departments;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public List<Department> getDepartments() { return departments; }
    public void setDepartments(List<Department> departments) { this.departments = departments; }
}
