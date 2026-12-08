/**
 * 账套部门节点，通过 parentId 表达上下级关系，children 由服务层组装。
 */
package com.crown.expense.pojo.resource;

import java.util.List;

public class Department {
    /** 部门唯一标识。 */
    private String id;
    /** 所属账套标识。 */
    private String accountSetId;
    /** 所属账套编码（扁平列表查询时填充）。 */
    private String accountSetCode;
    /** 所属账套名称（扁平列表查询时填充）。 */
    private String accountSetName;
    /** 上级部门标识，NULL 表示账套下的一级部门。 */
    private String parentId;
    /** 部门编码。 */
    private String code;
    /** 部门名称。 */
    private String name;
    /** 费用分类。 */
    private String category;
    /** 备注。 */
    private String note;
    /** 下级部门。 */
    private List<Department> children;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAccountSetId() { return accountSetId; }
    public void setAccountSetId(String accountSetId) { this.accountSetId = accountSetId; }

    public String getAccountSetCode() { return accountSetCode; }
    public void setAccountSetCode(String accountSetCode) { this.accountSetCode = accountSetCode; }

    public String getAccountSetName() { return accountSetName; }
    public void setAccountSetName(String accountSetName) { this.accountSetName = accountSetName; }

    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public List<Department> getChildren() { return children; }
    public void setChildren(List<Department> children) { this.children = children; }
}
