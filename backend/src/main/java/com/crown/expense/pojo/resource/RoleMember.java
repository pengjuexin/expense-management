/**
 * 角色成员及其管理范围。
 */
package com.crown.expense.pojo.resource;


import com.crown.expense.common.Java8Compat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

public class RoleMember {
    /** 角色成员记录唯一标识。 */
    private String id;
    /** 所属角色标识。 */
    private String roleId;
    /** 用户标识。 */
    private String userId;
    /** 关联员工标识。 */
    private String staffId;
    /** 成员姓名。 */
    private String name;
    /** 部门名称。 */
    private String department;
    /** 岗位。 */
    private String position;
    /** 手机号码。 */
    private String mobile;
    /** 卡号。 */
    private String cardNo;
    /** 证件类型。 */
    private String certificateType;
    /** 证件号码。 */
    private String certificateNo;
    /** 状态：在职、离职等。 */
    private String status;
    /** 管理范围类型（持久化列，不直接输出）。 */
    private String scopeType;
    /** 指定组织标识，逗号分隔（持久化列，不直接输出）。 */
    private String scopeDepartments;
    private Long totalCount;

    /** 由持久化列组装管理范围对象。 */
    public RoleMemberScope getScope() {
        RoleMemberScope scope = new RoleMemberScope();
        scope.setType(scopeType == null || Java8Compat.isBlank(scopeType) ? "department" : scopeType);
        scope.setDepartments(parseDepartments(scopeDepartments));
        return scope;
    }

    /** 写入管理范围，拆分保存类型与指定组织。 */
    public void setScope(RoleMemberScope scope) {
        if (scope == null) {
            this.scopeType = "department";
            this.scopeDepartments = "";
            return;
        }
        this.scopeType = scope.getType() == null || Java8Compat.isBlank(scope.getType()) ? "department" : scope.getType();
        this.scopeDepartments = scope.getDepartments() == null ? "" : String.join(",", scope.getDepartments());
    }

    public void setScopeType(String scopeType) { this.scopeType = scopeType; }
    public void setScopeDepartments(String scopeDepartments) { this.scopeDepartments = scopeDepartments; }

    private static List<String> parseDepartments(String value) {
        List<String> departments = new ArrayList<>();
        if (value == null || Java8Compat.isBlank(value)) return departments;
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) departments.add(trimmed);
        }
        return departments;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRoleId() { return roleId; }
    public void setRoleId(String roleId) { this.roleId = roleId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getCardNo() { return cardNo; }
    public void setCardNo(String cardNo) { this.cardNo = cardNo; }

    public String getCertificateType() { return certificateType; }
    public void setCertificateType(String certificateType) { this.certificateType = certificateType; }

    public String getCertificateNo() { return certificateNo; }
    public void setCertificateNo(String certificateNo) { this.certificateNo = certificateNo; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    @JsonIgnore public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }
}
