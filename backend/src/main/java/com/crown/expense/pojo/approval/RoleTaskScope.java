/**
 * 角色成员的可审批范围：按角色标识匹配任务，按管理范围限定单据所属部门/门店。
 */
package com.crown.expense.pojo.approval;

import java.util.ArrayList;
import java.util.List;

public class RoleTaskScope {
    private String roleId;
    private String roleName;
    private String roleCode;
    /** 是否覆盖全部组织（管理范围为“全部组织”）。 */
    private boolean all;
    /** 覆盖的组织标识；all=true 时为空。 */
    private List<String> orgIds = new ArrayList<>();

    public RoleTaskScope() { }

    public RoleTaskScope(String roleId, String roleName, String roleCode, boolean all, List<String> orgIds) {
        this.roleId = roleId;
        this.roleName = roleName;
        this.roleCode = roleCode;
        this.all = all;
        this.orgIds = orgIds == null ? new ArrayList<>() : new ArrayList<>(orgIds);
    }

    public String getRoleId() { return roleId; }
    public void setRoleId(String roleId) { this.roleId = roleId; }

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }

    public boolean isAll() { return all; }
    public void setAll(boolean all) { this.all = all; }

    public List<String> getOrgIds() { return orgIds; }
    public void setOrgIds(List<String> orgIds) { this.orgIds = orgIds == null ? new ArrayList<>() : orgIds; }
}
