/**
 * 角色成员管理范围。
 */
package com.crown.expense.pojo.resource;

import java.util.List;

public class RoleMemberScope {
    /** 管理范围类型：department、children、selected、organization。 */
    private String type;
    /** 指定组织（部门/门店）标识列表，用于 selected 类型。 */
    private List<String> departments;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public List<String> getDepartments() { return departments; }
    public void setDepartments(List<String> departments) { this.departments = departments; }
}
