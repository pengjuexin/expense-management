-- 已存在数据库的升级补丁。
-- 新增配置关系化表的完整建表定义已经合并到 schema-oceanbase-mysql.sql。
-- 升级顺序：先执行 schema-oceanbase-mysql.sql（CREATE TABLE IF NOT EXISTS 会补齐新增表），
-- 再执行本脚本为已有的 feikong_config_version 增加版本字段。
-- 全新数据库直接执行 schema-oceanbase-mysql.sql，不需要本脚本。
USE my_app;
SET NAMES utf8mb4;

ALTER TABLE feikong_config_version
  ADD COLUMN version_status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'DRAFT、PUBLISHED 或 ARCHIVED',
  ADD COLUMN is_system TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否从标准默认值迁移的系统配置',
  ADD COLUMN published_at DATETIME(3) NULL COMMENT '发布时间',
  ADD COLUMN published_by VARCHAR(100) NULL COMMENT '发布人用户标识',
  ADD COLUMN legacy_json JSON NULL COMMENT '迁移期原始 JSON 副本，校验通过后删除';
