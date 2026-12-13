/**
 * 项目管理基础资料。
 */
package com.crown.expense.pojo.resource;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class ManagedProject {
    /** 项目唯一标识。 */
    private String id;
    /** 项目编码。 */
    private String code;
    /** 项目名称。 */
    private String name;
    /** 组织。 */
    private String organization;
    /** 项目经理姓名。 */
    private String manager;
    private Long totalCount;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getOrganization() { return organization; }
    public void setOrganization(String organization) { this.organization = organization; }

    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }
    @JsonIgnore public Long getTotalCount() { return totalCount; }
    public void setTotalCount(Long totalCount) { this.totalCount = totalCount; }
}
