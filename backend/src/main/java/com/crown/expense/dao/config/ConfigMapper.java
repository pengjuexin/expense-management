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
    List<Map<String, Object>> selectNodeAccountMappings(@Param("nodeId") String nodeId);
    List<Map<String, Object>> selectNodePreapprovalForms(@Param("nodeId") String nodeId);
    int deletePreapprovalForms();
    int deleteCatalogNodes();
    int deleteNodePreapprovalForms(@Param("nodeId") String nodeId);
    int deleteAccountMapping(@Param("formId") String formId, @Param("mappingId") String mappingId);
    Map<String, Object> selectCatalogConfigNode(@Param("nodeId") String nodeId);
    Map<String, Object> selectAccountMappingContext(@Param("formId") String formId,
                                                    @Param("mappingId") String mappingId);
    int updateAccountMapping(@Param("mapping") Map<String, Object> mapping);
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

    Map<String, Object> selectVersionHeader(@Param("versionId") Long versionId);
    Map<String, Object> selectSystemVersion(@Param("kind") String kind, @Param("key") String key);
    Integer nextVersion(@Param("kind") String kind, @Param("key") String key);
    int insertVersionHeader(Map<String, Object> version);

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

    List<Map<String, Object>> ledgerSubjects();
}
