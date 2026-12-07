package com.crown.expense.dao.config;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/** 配置 Mapper 单例实现：将数据库访问请求转给 SQL Mapper。 */
@Repository
public class ConfigMapperImpl implements ConfigMapper {
    private final ConfigSqlMapper sqlMapper;

    public ConfigMapperImpl(ConfigSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public List<Map<String, Object>> selectCatalogNodes() {
        return sqlMapper.selectCatalogNodes();
    }

    @Override
    public List<Map<String, Object>> selectAccountMappings() {
        return sqlMapper.selectAccountMappings();
    }

    @Override
    public List<String> selectLegacyCatalog(boolean active) {
        return sqlMapper.selectLegacyCatalog(active);
    }

    @Override
    public int markCatalogNormalized() {
        return sqlMapper.markCatalogNormalized();
    }

    @Override
    public int deleteCatalogNodes() {
        return sqlMapper.deleteCatalogNodes();
    }

    @Override
    public int deleteAccountMapping(String formId, String mappingId) {
        return sqlMapper.deleteAccountMapping(formId, mappingId);
    }

    @Override
    public int insertCatalogNode(Map<String, Object> node) {
        return sqlMapper.insertCatalogNode(node);
    }

    @Override
    public int insertAccountMapping(Map<String, Object> mapping) {
        return sqlMapper.insertAccountMapping(mapping);
    }

    @Override
    public Integer nextVersion(String kind, String key) {
        return sqlMapper.nextVersion(kind, key);
    }

    @Override
    public int insertVersion(String kind, String key, int version, String json, String actorId) {
        return sqlMapper.insertVersion(kind, key, version, json, actorId);
    }

    @Override
    public Long lastInsertId() {
        return sqlMapper.lastInsertId();
    }

    @Override
    public int updateVersionJson(String json, Long versionId) {
        return sqlMapper.updateVersionJson(json, versionId);
    }

    @Override
    public List<String> latestVersion(String kind, String key) {
        return sqlMapper.latestVersion(kind, key);
    }

    @Override
    public List<String> version(String kind, Long versionId) {
        return sqlMapper.version(kind, versionId);
    }

    @Override
    public Integer templateStateExists() {
        return sqlMapper.templateStateExists();
    }

    @Override
    public List<String> savedTemplates() {
        return sqlMapper.savedTemplates();
    }

    @Override
    public List<String> defaultTemplates() {
        return sqlMapper.defaultTemplates();
    }

    @Override
    public int markTemplatesSaved(String actorId) {
        return sqlMapper.markTemplatesSaved(actorId);
    }

    @Override
    public int deleteTemplates() {
        return sqlMapper.deleteTemplates();
    }

    @Override
    public int insertTemplate(String id, String json, String actorId) {
        return sqlMapper.insertTemplate(id, json, actorId);
    }

    @Override
    public List<String> standardDefault(String kind, String key) {
        return sqlMapper.standardDefault(kind, key);
    }
}
