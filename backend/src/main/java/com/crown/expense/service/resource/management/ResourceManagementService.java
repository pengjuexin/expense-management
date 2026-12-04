package com.crown.expense.service.resource.management;

import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.crown.expense.common.PageResult;

/** 组织、人员和基础资料业务操作，由 ResourceManagementServiceImpl 实现。 */
public interface ResourceManagementService {
    List<JsonNode> list(String type, Actor actor);
    PageResult<JsonNode> page(String type, int pageNum, int pageSize, String keyword, String status, String department, Actor actor);
    JsonNode get(String type, String id, Actor actor);
    void delete(String type, String id, Actor actor);
    Map<String, Object> syncStaff(Actor actor);
    Object createStaff(JsonNode body, Actor actor);
    List<JsonNode> roles(Actor actor);
    PageResult<JsonNode> pageRoles(int pageNum, int pageSize, String keyword, String status, Actor actor);
    List<JsonNode> roleMembers(String roleId, Actor actor);
    void deleteRole(String roleId, Actor actor);
    Map<String, Object> assignMembers(String roleId, JsonNode body, Actor actor);
    JsonNode updateMember(String roleId, String memberId, JsonNode body, Actor actor);
    void removeMembers(String roleId, JsonNode body, Actor actor);
    Map<String, Object> syncOrganizationTree(Actor actor);
    List<JsonNode> departments(Actor actor);
    JsonNode changeDepartment(String accountId, String departmentId, String parentId, JsonNode body, boolean delete, Actor actor);
    JsonNode save(String type, JsonNode body, Actor actor);
    ObjectNode withId(JsonNode body, String id);
}
