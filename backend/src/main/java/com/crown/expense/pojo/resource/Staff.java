/**
 * 员工基础资料。
 */
package com.crown.expense.pojo.resource;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class Staff {
    /** 员工唯一标识。 */
    private String id;
    /** 所属公司/账套机构标识。 */
    private String compId;
    /** 姓名。 */
    private String name;
    /** 所属机构/部门标识。 */
    private String orgId;
    /** 员工号。 */
    private String empNo;
    /** 员工状态：1放弃入职、2待入职、3试用、4正式、5已离职、6已删除。 */
    private String empSts;
    /** 同步时间（供外部接口同步使用，写入时自动刷新）。 */
    private String syncTime;
    /** 所属机构名称（Mapper JOIN 填充，用于展示/角色成员）。 */
    private String orgName;
    /** 所属部门类型（Mapper JOIN 机构表 category 字段填充）。 */
    private String departmentCategory;
    /** 企业/法人名称（Mapper JOIN 所属账套机构 org_name 填充）。 */
    private String enterpriseName;
    private Long totalCount;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCompId() { return compId; }
    public void setCompId(String compId) { this.compId = compId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }

    public String getEmpNo() { return empNo; }
    public void setEmpNo(String empNo) { this.empNo = empNo; }

    public String getEmpSts() { return empSts; }
    public void setEmpSts(String empSts) { this.empSts = empSts; }

    public String getSyncTime() { return syncTime; }
    public void setSyncTime(String syncTime) { this.syncTime = syncTime; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String orgName) { this.orgName = orgName; }

    public String getDepartmentCategory() { return departmentCategory; }
    public void setDepartmentCategory(String departmentCategory) { this.departmentCategory = departmentCategory; }

    public String getEnterpriseName() { return enterpriseName; }
    public void setEnterpriseName(String enterpriseName) { this.enterpriseName = enterpriseName; }
    @JsonIgnore public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }
}
