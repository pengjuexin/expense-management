/**
 * 统一机构节点：根节点 / 账套 / 部门，通过 parentId 表达上下级关系，children 由服务层组装。
 */
package com.crown.expense.pojo.resource;

import java.util.List;

public class Department {
    /** 机构唯一标识（根/账套/部门共用）。 */
    private String id;
    /** 机构名称。 */
    private String name;
    /** 机构编码。 */
    private String code;
    /** 企业/法人标识。 */
    private String enterpriseId;
    /** 上级机构标识，根节点为空。 */
    private String parentId;
    /** 机构负责人标识。 */
    private String manager;
    /** 机构负责人姓名。 */
    private String managerName;
    /** 状态：S启用、I失效。 */
    private String status;
    /** 备注。 */
    private String remark;
    /** 同级排序号。 */
    private Integer seq;
    /** 员工数量（查询时实时统计）。 */
    private Integer employeeNum;
    /** 是否已删除：Y是、N否。 */
    private String removeFlag;
    /** 创建时间。 */
    private String createTime;
    /** 最后更新时间。 */
    private String updateTime;

    /** 费用分类（部门沿用）。 */
    private String category;
    /** 所属账套标识（扁平列表查询时填充）。 */
    private String accountSetId;
    /** 所属账套编码（扁平列表查询时填充）。 */
    private String accountSetCode;
    /** 所属账套名称（扁平列表查询时填充）。 */
    private String accountSetName;
    /** 下级机构。 */
    private List<Department> children;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(String enterpriseId) { this.enterpriseId = enterpriseId; }

    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }

    public String getManagerName() { return managerName; }
    public void setManagerName(String managerName) { this.managerName = managerName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    /** 兼容旧字段名 note，映射到 remark。 */
    public String getNote() { return remark; }
    public void setNote(String note) { this.remark = note; }

    public Integer getSeq() { return seq; }
    public void setSeq(Integer seq) { this.seq = seq; }

    public Integer getEmployeeNum() { return employeeNum; }
    public void setEmployeeNum(Integer employeeNum) { this.employeeNum = employeeNum; }

    public String getRemoveFlag() { return removeFlag; }
    public void setRemoveFlag(String removeFlag) { this.removeFlag = removeFlag; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getAccountSetId() { return accountSetId; }
    public void setAccountSetId(String accountSetId) { this.accountSetId = accountSetId; }

    public String getAccountSetCode() { return accountSetCode; }
    public void setAccountSetCode(String accountSetCode) { this.accountSetCode = accountSetCode; }

    public String getAccountSetName() { return accountSetName; }
    public void setAccountSetName(String accountSetName) { this.accountSetName = accountSetName; }

    public List<Department> getChildren() { return children; }
    public void setChildren(List<Department> children) { this.children = children; }
}
