/**
 * Service 使用的配置数据访问接口，由 ConfigMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.config;

import java.util.List;
import java.util.Map;

public interface ConfigMapper {
    List<Map<String, Object>> selectCatalogNodes();
    List<Map<String, Object>> selectAccountMappings();
    List<String> selectLegacyCatalog(boolean active);
    int markCatalogNormalized();
    int deleteCatalogNodes();
    int deleteAccountMapping(String formId, String mappingId);
    int insertCatalogNode(Map<String, Object> node);
    int insertAccountMapping(Map<String, Object> mapping);
    Integer nextVersion(String kind, String key);
    int insertVersion(String kind, String key, int version, String json, String actorId);
    Long lastInsertId();
    int updateVersionJson(String json, Long versionId);
    List<String> latestVersion(String kind, String key);
    List<String> version(String kind, Long versionId);
    Integer templateStateExists();
    List<String> savedTemplates();
    List<String> defaultTemplates();
    int markTemplatesSaved(String actorId);
    int deleteTemplates();
    int insertTemplate(String id, String json, String actorId);
    List<String> standardDefault(String kind, String key);
}
