/**
 * 配置数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.config;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface ConfigMapper {
    List<Map<String, Object>> selectCatalogNodes();
    List<Map<String, Object>> selectAccountMappings();
    List<Map<String, Object>> selectPreapprovalForms();
    List<String> selectLegacyCatalog(@Param("active") boolean active);
    int markCatalogNormalized();
    int deletePreapprovalForms();
    int deleteCatalogNodes();
    int deleteNodePreapprovalForms(@Param("nodeId") String nodeId);
    int deleteAccountMapping(@Param("formId") String formId, @Param("mappingId") String mappingId);
    int insertCatalogNode(@Param("node") Map<String, Object> node);
    int catalogNodeExists(@Param("nodeId") String nodeId);
    int updateCatalogNodeName(@Param("nodeId") String nodeId, @Param("nodeName") String nodeName);
    int updateCatalogNodeSettings(@Param("nodeId") String nodeId, @Param("settings") Map<String, Object> settings);
    int insertAccountMapping(@Param("mapping") Map<String, Object> mapping);
    int insertNodePreapprovalForm(@Param("nodeId") String nodeId,
                                  @Param("preapprovalNodeId") String preapprovalNodeId,
                                  @Param("sortOrder") int sortOrder);
    int updateNodeFormConfigId(@Param("nodeId") String nodeId, @Param("versionId") Long versionId);
    int updateNodeFlowConfigId(@Param("nodeId") String nodeId, @Param("versionId") Long versionId);

    List<Map<String, Object>> selectDefaultConfigs();
    List<Map<String, Object>> selectVersionRows();
    Map<String, Object> selectVersionHeader(@Param("versionId") Long versionId);
    Map<String, Object> selectSystemVersion(@Param("kind") String kind, @Param("key") String key);
    Integer nextVersion(@Param("kind") String kind, @Param("key") String key);
    int insertVersionHeader(Map<String, Object> version);
    int updateVersionJson(@Param("json") String json, @Param("versionId") Long versionId);
    List<String> latestVersion(@Param("kind") String kind, @Param("key") String key);
    List<String> version(@Param("kind") String kind, @Param("versionId") Long versionId);

    List<Map<String, Object>> selectFormGroups(@Param("versionId") Long versionId);
    List<Map<String, Object>> selectFormFields(@Param("versionId") Long versionId);
    List<Map<String, Object>> selectFormFieldOptions(@Param("versionId") Long versionId);
    List<Map<String, Object>> selectFormFieldColumns(@Param("versionId") Long versionId);
    Map<String, Object> selectFormSetting(@Param("versionId") Long versionId);
    int insertFormGroup(Map<String, Object> group);
    int insertFormField(Map<String, Object> field);
    int insertFormFieldOption(Map<String, Object> option);
    int insertFormFieldColumn(Map<String, Object> column);
    int insertFormSetting(Map<String, Object> setting);

    List<Map<String, Object>> selectFlowNodes(@Param("versionId") Long versionId);
    List<Map<String, Object>> selectFlowNodeRoles(@Param("versionId") Long versionId);
    List<Map<String, Object>> selectFlowConditions(@Param("versionId") Long versionId);
    int insertFlowNode(Map<String, Object> node);
    int insertFlowNodeRole(Map<String, Object> role);
    int insertFlowCondition(Map<String, Object> condition);

    List<Map<String, Object>> selectRoles(@Param("organizationId") String organizationId);
    List<Map<String, Object>> selectFormTemplates();
    List<Map<String, Object>> selectFormTemplateFields();
    int deleteFormTemplates();
    int insertFormTemplate(Map<String, Object> template);
    int insertFormTemplateField(Map<String, Object> field);

    Integer migrationExists(@Param("key") String key);
    int markMigration(@Param("key") String key);

    Integer templateStateExists();
    List<String> savedTemplates();
    List<String> defaultTemplates();
    int markTemplatesSaved(@Param("actorId") String actorId);
    int deleteTemplates();
    int insertTemplate(@Param("id") String id, @Param("json") String json, @Param("actorId") String actorId);
    List<String> standardDefault(@Param("kind") String kind, @Param("key") String key);
    List<Map<String, Object>> ledgerSubjects();
}
