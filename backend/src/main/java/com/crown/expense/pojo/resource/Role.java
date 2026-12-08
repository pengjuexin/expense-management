/**
 * 角色基础资料。
 */
package com.crown.expense.pojo.resource;

import java.util.List;

public class Role {
    /** 角色唯一标识。 */
    private String id;
    /** 角色编码。 */
    private String code;
    /** 角色名称。 */
    private String name;
    /** 角色简介。 */
    private String description;
    /** 生效标记：true 生效、false 停用。 */
    private Boolean enabled;
    /** 角色成员列表。 */
    private List<RoleMember> members;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public List<RoleMember> getMembers() { return members; }
    public void setMembers(List<RoleMember> members) { this.members = members; }
}
