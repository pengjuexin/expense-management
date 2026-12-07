-- 业务管理菜单与表单树规范化结构。
-- 新部署可执行 schema-oceanbase-mysql.sql；本文件用于已有数据库补建这两张表。

CREATE TABLE IF NOT EXISTS feikong_config_catalog_node (
  node_id VARCHAR(128) NOT NULL COMMENT '节点唯一标识',
  parent_node_id VARCHAR(128) NULL COMMENT '父节点标识；根节点为空',
  node_name VARCHAR(160) NOT NULL COMMENT '菜单或表单显示名称',
  node_kind VARCHAR(16) NOT NULL COMMENT '节点类型：FOLDER 目录，FORM 表单',
  document_family VARCHAR(32) NULL COMMENT '单据大类，例如 REIMBURSEMENT、PREAPPROVAL',
  form_config_id BIGINT NULL COMMENT '关联外部表单配置记录的主键；继承时为空',
  flow_config_id BIGINT NULL COMMENT '关联外部审批流配置记录的主键；继承时为空',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '同一父节点下的显示顺序',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  publish_status VARCHAR(24) NULL COMMENT '表单发布状态',
  own_form TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否使用本节点独立表单配置',
  own_flow TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否使用本节点独立审批流配置',
  need_invoice TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用发票校验',
  need_payment_detail TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用或关联付款明细',
  need_application_content TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否显示申请内容',
  require_preapproval TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否要求关联事前审批',
  project_budget_control TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用立项预算控制',
  preapproval_form_ids_json JSON NULL COMMENT '允许关联的事前审批表单标识列表',
  PRIMARY KEY (node_id),
  KEY idx_catalog_parent_order (parent_node_id, sort_order)
) COMMENT='业务管理菜单与表单树节点';

-- 科目映射独立存储，便于按表单、部门费用分类和科目代码查询。
CREATE TABLE IF NOT EXISTS feikong_config_account_mapping (
  mapping_id VARCHAR(200) NOT NULL COMMENT '科目映射唯一标识',
  form_node_id VARCHAR(128) NOT NULL COMMENT '所属表单节点标识',
  account_set_code VARCHAR(64) NULL COMMENT '账套编码；为空表示所有账套',
  department_fee_category VARCHAR(100) NOT NULL COMMENT '部门费用分类',
  subject_code VARCHAR(64) NOT NULL COMMENT '科目代码',
  subject_name VARCHAR(200) NOT NULL COMMENT '科目名称',
  auxiliary_person TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要个人辅助核算',
  auxiliary_department TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要部门辅助核算',
  auxiliary_project TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要项目辅助核算',
  auxiliary_supplier TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要供应商辅助核算',
  auxiliary_contract TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要合同辅助核算',
  auxiliary_bank_card TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要银行卡辅助核算',
  auxiliary_business_person TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否需要业务员辅助核算',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '映射显示顺序',
  PRIMARY KEY (mapping_id),
  CONSTRAINT fk_account_mapping_form_node FOREIGN KEY (form_node_id)
    REFERENCES feikong_config_catalog_node (node_id)
    ON DELETE CASCADE
) COMMENT='报销表单科目映射及辅助核算设置';
