-- 全量建表脚本。按需先执行 drop-all-tables.sql 清理旧表。
USE my_app;
SET NAMES utf8mb4;

-- 数据库表结构定义。
-- Consolidated schema for the my_app business database.
-- 动态表单业务值仍以 JSON 保存在单据表；业务管理配置全部使用关系表。

-- 菜单与表单树：每个目录或表单单独一行，菜单层级通过 parent_node_id 表示。
-- 表单配置和审批流配置的内容仍由各自配置表保存，这里只保存关联主键。
CREATE TABLE IF NOT EXISTS feikong_config_catalog_node (
  node_id VARCHAR(128) NOT NULL COMMENT '节点唯一标识',
  parent_node_id VARCHAR(128) NULL COMMENT '父节点标识；根节点为空',
  node_name VARCHAR(160) NOT NULL COMMENT '菜单或表单显示名称',
  node_kind VARCHAR(16) NOT NULL COMMENT '节点类型：FOLDER 目录，FORM 表单',
  document_family VARCHAR(32) NULL COMMENT '单据大类，例如 REIMBURSEMENT、PREAPPROVAL',
  form_config_id BIGINT NULL COMMENT '关联表单配置记录主键；继承时为空',
  flow_config_id BIGINT NULL COMMENT '关联审批流配置记录主键；继承时为空',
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
  PRIMARY KEY (node_id),
  KEY idx_catalog_parent_order (parent_node_id, sort_order)
) COMMENT='业务管理菜单与表单树节点';

-- 科目映射独立存储。删除所属表单节点时，数据库自动清理其映射。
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
    REFERENCES feikong_config_catalog_node (node_id) ON DELETE CASCADE
) COMMENT='报销表单科目映射及辅助核算设置';

-- 表单允许关联的事前审批类型。替代原 preapproval_form_ids_json 数组字段。
CREATE TABLE IF NOT EXISTS feikong_config_node_preapproval_form (
  node_id VARCHAR(128) NOT NULL COMMENT '表单节点标识',
  preapproval_node_id VARCHAR(128) NOT NULL COMMENT '允许关联的事前审批表单节点标识',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  PRIMARY KEY (node_id, preapproval_node_id),
  KEY idx_npf_preapproval (preapproval_node_id),
  CONSTRAINT fk_npf_node FOREIGN KEY (node_id)
    REFERENCES feikong_config_catalog_node (node_id) ON DELETE CASCADE,
  CONSTRAINT fk_npf_preapproval FOREIGN KEY (preapproval_node_id)
    REFERENCES feikong_config_catalog_node (node_id)
) COMMENT='表单允许关联的事前审批类型';

CREATE TABLE IF NOT EXISTS feikong_ledger_subject (
  subject_code VARCHAR(32) NOT NULL PRIMARY KEY COMMENT '标准科目编码',
  subject_name VARCHAR(255) NOT NULL COMMENT '标准科目名称',
  available_auxiliary_accounting VARCHAR(255) NOT NULL DEFAULT '' COMMENT '可用辅助核算',
  balance_direction VARCHAR(32) NOT NULL COMMENT '科目余额方向',
  subject_attribute_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '标准科目属性名称',
  KEY idx_ledger_subject_name (subject_name)
) COMMENT='账簿科目表，数据来自 U9 账簿科目';

CREATE TABLE IF NOT EXISTS feikong_config_version (
  version_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '配置版本全局主键',
  config_kind VARCHAR(16) NOT NULL COMMENT '配置类型：form、folder-form 或 flow',
  config_key VARCHAR(128) NOT NULL COMMENT '表单或流程配置标识',
  version_no INT NOT NULL COMMENT '同一配置下的递增版本序号',
  version_status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' COMMENT 'DRAFT、PUBLISHED 或 ARCHIVED',
  is_system TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否从标准默认值迁移的系统配置',
  published_at DATETIME(3) NULL COMMENT '发布时间',
  published_by VARCHAR(100) NULL COMMENT '发布人用户标识',
  created_by VARCHAR(100) NOT NULL COMMENT '版本创建人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '版本创建时间',
  UNIQUE KEY uk_config_version (config_kind, config_key, version_no),
  KEY idx_config_active_lookup (config_kind, config_key, version_no)
) COMMENT='表单和审批流程的不可变版本头';
ALTER TABLE feikong_config_version AUTO_INCREMENT = 2;

-- 表单版本的分组、字段、选项、表格列和业务规则。
CREATE TABLE IF NOT EXISTS feikong_form_group (
  form_group_id BIGINT NOT NULL AUTO_INCREMENT,
  form_version_id BIGINT NOT NULL COMMENT '所属配置版本',
  group_key VARCHAR(128) NOT NULL COMMENT '原 groups[].id',
  group_name VARCHAR(160) NOT NULL COMMENT '原 groups[].name',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '同一版本内的分组顺序',
  PRIMARY KEY (form_group_id),
  UNIQUE KEY uk_form_group_key (form_version_id, group_key),
  UNIQUE KEY uk_form_group_version_pair (form_version_id, form_group_id),
  KEY idx_form_group_order (form_version_id, sort_order),
  CONSTRAINT fk_form_group_version FOREIGN KEY (form_version_id)
    REFERENCES feikong_config_version (version_id)
) COMMENT='表单分组';

CREATE TABLE IF NOT EXISTS feikong_form_field (
  form_field_id BIGINT NOT NULL AUTO_INCREMENT,
  form_version_id BIGINT NOT NULL COMMENT '所属配置版本',
  form_group_id BIGINT NULL COMMENT '所属分组；为空表示未分组字段',
  field_key VARCHAR(128) NOT NULL COMMENT '绑定字段名，原 field.key',
  field_label VARCHAR(160) NOT NULL COMMENT '字段显示名，原 field.label',
  component_type VARCHAR(24) NOT NULL COMMENT 'text/textarea/number/amount/date/select/file/table',
  value_type VARCHAR(16) NULL COMMENT 'String/Number/Date/Boolean',
  is_required TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否必填',
  grid_width TINYINT NOT NULL DEFAULT 12 COMMENT '24 栅格宽度',
  placeholder VARCHAR(255) NULL COMMENT '占位提示',
  data_source VARCHAR(16) NULL COMMENT 'static/dictionary',
  dictionary_key VARCHAR(64) NULL COMMENT '数据字典标识',
  business_field_key VARCHAR(64) NULL COMMENT '对应 feikong_business_field.business_field_key，决定单据落哪一业务列',
  show_when_linked TINYINT(1) NOT NULL DEFAULT 0 COMMENT '关联立项时是否展示',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '组内或未分组字段顺序',
  max_length INT NULL COMMENT '最大长度',
  min_value DECIMAL(18,4) NULL COMMENT '最小值',
  max_value DECIMAL(18,4) NULL COMMENT '最大值',
  default_value VARCHAR(500) NULL COMMENT '默认值',
  PRIMARY KEY (form_field_id),
  UNIQUE KEY uk_form_field_key (form_version_id, field_key),
  KEY idx_form_field_group (form_group_id, sort_order),
  KEY idx_form_field_version (form_version_id, sort_order),
  CONSTRAINT fk_form_field_version FOREIGN KEY (form_version_id)
    REFERENCES feikong_config_version (version_id),
  CONSTRAINT fk_form_field_group FOREIGN KEY (form_version_id, form_group_id)
    REFERENCES feikong_form_group (form_version_id, form_group_id)
) COMMENT='表单字段';

CREATE TABLE IF NOT EXISTS feikong_form_field_option (
  form_field_option_id BIGINT NOT NULL AUTO_INCREMENT,
  form_field_id BIGINT NOT NULL,
  option_value VARCHAR(255) NOT NULL COMMENT '选项值',
  option_label VARCHAR(255) NOT NULL COMMENT '选项显示名',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (form_field_option_id),
  UNIQUE KEY uk_form_field_option (form_field_id, option_value),
  KEY idx_form_field_option_order (form_field_id, sort_order),
  CONSTRAINT fk_form_field_option FOREIGN KEY (form_field_id)
    REFERENCES feikong_form_field (form_field_id) ON DELETE CASCADE
) COMMENT='表单静态下拉选项';

CREATE TABLE IF NOT EXISTS feikong_form_field_column (
  form_field_column_id BIGINT NOT NULL AUTO_INCREMENT,
  form_field_id BIGINT NOT NULL,
  column_key VARCHAR(128) NOT NULL COMMENT '表格列标识',
  column_label VARCHAR(160) NOT NULL COMMENT '表格列显示名',
  column_type VARCHAR(24) NULL COMMENT '列数据类型',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (form_field_column_id),
  UNIQUE KEY uk_form_field_column (form_field_id, column_key),
  KEY idx_form_field_column_order (form_field_id, sort_order),
  CONSTRAINT fk_form_field_column FOREIGN KEY (form_field_id)
    REFERENCES feikong_form_field (form_field_id) ON DELETE CASCADE
) COMMENT='表单表格控件列定义';

-- 业务字段字典：表单字段通过 feikong_form_field.business_field_key 映射到 typed 业务列。
CREATE TABLE IF NOT EXISTS feikong_business_field (
  business_field_key VARCHAR(64) NOT NULL COMMENT '业务字段标识，驼峰，如 projectCode',
  field_label VARCHAR(160) NOT NULL COMMENT '业务字段显示名',
  target_table VARCHAR(64) NOT NULL DEFAULT 'feikong_document_business' COMMENT '目标业务表',
  target_column VARCHAR(64) NOT NULL COMMENT '目标列，snake_case，如 project_code',
  value_type VARCHAR(16) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT/NUMBER/DATE/PERIOD/BOOLEAN/JSON',
  collection_scope VARCHAR(16) NOT NULL DEFAULT 'HEADER' COMMENT 'HEADER/ITEM/PAYMENT',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '字典展示顺序',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
  description VARCHAR(255) NULL COMMENT '字段说明',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (business_field_key),
  UNIQUE KEY uk_business_field_target (target_table, target_column)
) COMMENT='业务字段字典';

CREATE TABLE IF NOT EXISTS feikong_form_version_setting (
  form_version_id BIGINT NOT NULL PRIMARY KEY,
  amount_min DECIMAL(18,2) NULL COMMENT '原 rules.amountMin',
  amount_max DECIMAL(18,2) NULL COMMENT '金额上限',
  amount_allow_negative TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否允许负数金额',
  CONSTRAINT fk_form_setting_version FOREIGN KEY (form_version_id)
    REFERENCES feikong_config_version (version_id)
) COMMENT='表单级业务规则';

-- 流程版本的节点、角色和条件。
CREATE TABLE IF NOT EXISTS feikong_flow_node (
  flow_node_id BIGINT NOT NULL AUTO_INCREMENT,
  flow_version_id BIGINT NOT NULL COMMENT '所属配置版本',
  node_key VARCHAR(128) NOT NULL COMMENT '原 nodes[].id',
  node_name VARCHAR(160) NOT NULL COMMENT '原 nodes[].name',
  node_type VARCHAR(16) NOT NULL COMMENT 'START/APPROVER/SIGN/CONDITION/END',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '流程节点顺序',
  sign_rule VARCHAR(8) NULL COMMENT '会签规则 ALL/ANY',
  condition_logic VARCHAR(8) NULL COMMENT '条件关系 AND/OR',
  yes_route_label VARCHAR(64) NULL COMMENT '条件满足分支名称',
  no_route_label VARCHAR(64) NULL COMMENT '条件不满足分支名称',
  PRIMARY KEY (flow_node_id),
  UNIQUE KEY uk_flow_node_key (flow_version_id, node_key),
  KEY idx_flow_node_order (flow_version_id, sort_order),
  CONSTRAINT fk_flow_node_version FOREIGN KEY (flow_version_id)
    REFERENCES feikong_config_version (version_id)
) COMMENT='流程节点';

CREATE TABLE IF NOT EXISTS feikong_flow_node_role (
  flow_node_role_id BIGINT NOT NULL AUTO_INCREMENT,
  flow_node_id BIGINT NOT NULL,
  assignment_type VARCHAR(16) NOT NULL COMMENT 'APPROVER/SIGN/YES/NO',
  role_key VARCHAR(128) NOT NULL COMMENT '角色资源标识，例如 role-store-manager',
  role_name_snapshot VARCHAR(160) NOT NULL COMMENT '发布时角色名称快照',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (flow_node_role_id),
  UNIQUE KEY uk_flow_node_role (flow_node_id, assignment_type, role_key),
  KEY idx_flow_node_role_order (flow_node_id, assignment_type, sort_order),
  CONSTRAINT fk_flow_node_role FOREIGN KEY (flow_node_id)
    REFERENCES feikong_flow_node (flow_node_id) ON DELETE CASCADE
) COMMENT='流程节点角色';

CREATE TABLE IF NOT EXISTS feikong_flow_condition (
  flow_condition_id BIGINT NOT NULL AUTO_INCREMENT,
  flow_node_id BIGINT NOT NULL,
  field_code VARCHAR(64) NOT NULL COMMENT 'document_amount/document_department/document_account_set/form_fee_type/form.<key>',
  field_label_snapshot VARCHAR(160) NOT NULL COMMENT '发布时条件字段显示名',
  operator_code VARCHAR(16) NOT NULL COMMENT 'GT/GTE/LT/LTE/EQ/NE/CONTAINS',
  compare_value VARCHAR(500) NOT NULL COMMENT '条件值',
  value_type VARCHAR(16) NULL COMMENT 'NUMBER/TEXT/DATE',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (flow_condition_id),
  KEY idx_flow_condition_order (flow_node_id, sort_order),
  CONSTRAINT fk_flow_condition_node FOREIGN KEY (flow_node_id)
    REFERENCES feikong_flow_node (flow_node_id) ON DELETE CASCADE
) COMMENT='流程条件';

-- 可复用的表单分组模板。
CREATE TABLE IF NOT EXISTS feikong_form_template (
  template_id VARCHAR(128) NOT NULL PRIMARY KEY,
  template_name VARCHAR(160) NOT NULL,
  form_key VARCHAR(128) NULL COMMENT '适用表单标识；为空表示通用',
  sort_order INT NOT NULL DEFAULT 0,
  updated_by VARCHAR(100) NOT NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
    ON UPDATE CURRENT_TIMESTAMP(3)
) COMMENT='表单分组模板';

CREATE TABLE IF NOT EXISTS feikong_form_template_field (
  template_field_id BIGINT NOT NULL AUTO_INCREMENT,
  template_id VARCHAR(128) NOT NULL,
  field_key VARCHAR(128) NOT NULL,
  field_label VARCHAR(160) NOT NULL,
  component_type VARCHAR(24) NOT NULL,
  is_required TINYINT(1) NOT NULL DEFAULT 0,
  grid_width TINYINT NOT NULL DEFAULT 12,
  show_when_linked TINYINT(1) NOT NULL DEFAULT 0,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (template_field_id),
  UNIQUE KEY uk_form_template_field (template_id, field_key),
  KEY idx_form_template_field_order (template_id, sort_order),
  CONSTRAINT fk_form_template_field FOREIGN KEY (template_id)
    REFERENCES feikong_form_template (template_id) ON DELETE CASCADE
) COMMENT='表单分组模板字段';

CREATE TABLE IF NOT EXISTS feikong_document_sequence (
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  month_key CHAR(6) NOT NULL COMMENT '流水所属月份，格式为 yyyyMM',
  sequence_value BIGINT NOT NULL DEFAULT 0 COMMENT '当前已分配的最大流水号',
  PRIMARY KEY (document_type, month_key)
) COMMENT='按单据类型和月份维护的单号流水';

CREATE TABLE IF NOT EXISTS feikong_reimbursement_doc (
  document_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '单据唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_no VARCHAR(64) NOT NULL COMMENT '单据编号',
  form_id VARCHAR(128) NOT NULL COMMENT '动态表单配置标识',
  business_type_id VARCHAR(128) NOT NULL COMMENT '业务类型配置标识',
  form_version_id BIGINT NOT NULL DEFAULT 1 COMMENT '创建单据时使用的表单版本号',
  document_type_name VARCHAR(160) NOT NULL COMMENT '单据业务类型名称',
  summary VARCHAR(500) NOT NULL COMMENT '单据摘要或标题',
  status VARCHAR(32) NOT NULL COMMENT '单据当前业务状态',
  account_set_code VARCHAR(64) NOT NULL COMMENT '所属账套编码',
  applicant_id VARCHAR(128) NOT NULL COMMENT '申请人用户标识',
  applicant_name VARCHAR(160) NOT NULL COMMENT '申请人姓名快照',
  department VARCHAR(160) NULL COMMENT '申请部门名称快照',
  total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '单据汇总金额，单位为人民币元',
  change_request TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否存在待处理的变更申请',
  change_reason VARCHAR(1000) NULL COMMENT '变更申请原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  submitted_at DATETIME(3) NULL COMMENT '最近一次提交时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记，1 表示已删除',
  UNIQUE KEY uk_reimbursement_doc_no (document_no),
  KEY idx_reimbursement_owner_status (applicant_id, status, created_at),
  KEY idx_reimbursement_business (business_type_id, created_at)
) COMMENT='报销单业务主表';

CREATE TABLE IF NOT EXISTS feikong_preapproval_doc (
  document_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '单据唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_no VARCHAR(64) NOT NULL COMMENT '单据编号',
  form_id VARCHAR(128) NOT NULL COMMENT '动态表单配置标识',
  business_type_id VARCHAR(128) NOT NULL COMMENT '业务类型配置标识',
  form_version_id BIGINT NOT NULL DEFAULT 1 COMMENT '创建单据时使用的表单版本号',
  document_type_name VARCHAR(160) NOT NULL COMMENT '单据业务类型名称',
  summary VARCHAR(500) NOT NULL COMMENT '单据摘要或标题',
  status VARCHAR(32) NOT NULL COMMENT '单据当前业务状态',
  account_set_code VARCHAR(64) NOT NULL COMMENT '所属账套编码',
  applicant_id VARCHAR(128) NOT NULL COMMENT '申请人用户标识',
  applicant_name VARCHAR(160) NOT NULL COMMENT '申请人姓名快照',
  department VARCHAR(160) NULL COMMENT '申请部门名称快照',
  total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '单据汇总金额，单位为人民币元',
  change_request TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否存在待处理的变更申请',
  change_reason VARCHAR(1000) NULL COMMENT '变更申请原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  submitted_at DATETIME(3) NULL COMMENT '最近一次提交时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记，1 表示已删除',
  UNIQUE KEY uk_preapproval_doc_no (document_no),
  KEY idx_preapproval_owner_status (applicant_id, status, created_at),
  KEY idx_preapproval_business (business_type_id, created_at)
) COMMENT='事前审批及立项单业务主表';

CREATE TABLE IF NOT EXISTS feikong_advance_doc (
  document_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '单据唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_no VARCHAR(64) NOT NULL COMMENT '单据编号',
  form_id VARCHAR(128) NOT NULL COMMENT '动态表单配置标识',
  business_type_id VARCHAR(128) NOT NULL COMMENT '业务类型配置标识',
  form_version_id BIGINT NOT NULL DEFAULT 1 COMMENT '创建单据时使用的表单版本号',
  document_type_name VARCHAR(160) NOT NULL COMMENT '单据业务类型名称',
  summary VARCHAR(500) NOT NULL COMMENT '单据摘要或标题',
  status VARCHAR(32) NOT NULL COMMENT '单据当前业务状态',
  account_set_code VARCHAR(64) NOT NULL COMMENT '所属账套编码',
  applicant_id VARCHAR(128) NOT NULL COMMENT '申请人用户标识',
  applicant_name VARCHAR(160) NOT NULL COMMENT '申请人姓名快照',
  department VARCHAR(160) NULL COMMENT '申请部门名称快照',
  total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '单据汇总金额，单位为人民币元',
  change_request TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否存在待处理的变更申请',
  change_reason VARCHAR(1000) NULL COMMENT '变更申请原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  submitted_at DATETIME(3) NULL COMMENT '最近一次提交时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记，1 表示已删除',
  UNIQUE KEY uk_advance_doc_no (document_no),
  KEY idx_advance_owner_status (applicant_id, status, created_at),
  KEY idx_advance_business (business_type_id, created_at)
) COMMENT='预付款单业务主表';

CREATE TABLE IF NOT EXISTS feikong_loan_doc (
  document_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '单据唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_no VARCHAR(64) NOT NULL COMMENT '单据编号',
  form_id VARCHAR(128) NOT NULL COMMENT '动态表单配置标识',
  business_type_id VARCHAR(128) NOT NULL COMMENT '业务类型配置标识',
  form_version_id BIGINT NOT NULL DEFAULT 1 COMMENT '创建单据时使用的表单版本号',
  document_type_name VARCHAR(160) NOT NULL COMMENT '单据业务类型名称',
  summary VARCHAR(500) NOT NULL COMMENT '单据摘要或标题',
  status VARCHAR(32) NOT NULL COMMENT '单据当前业务状态',
  account_set_code VARCHAR(64) NOT NULL COMMENT '所属账套编码',
  applicant_id VARCHAR(128) NOT NULL COMMENT '申请人用户标识',
  applicant_name VARCHAR(160) NOT NULL COMMENT '申请人姓名快照',
  department VARCHAR(160) NULL COMMENT '申请部门名称快照',
  total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '单据汇总金额，单位为人民币元',
  change_request TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否存在待处理的变更申请',
  change_reason VARCHAR(1000) NULL COMMENT '变更申请原因',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  submitted_at DATETIME(3) NULL COMMENT '最近一次提交时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记，1 表示已删除',
  UNIQUE KEY uk_loan_doc_no (document_no),
  KEY idx_loan_owner_status (applicant_id, status, created_at),
  KEY idx_loan_business (business_type_id, created_at)
) COMMENT='借支单业务主表';

-- 单据业务扩展字段：按单据类型+单据标识 1:1 保存业务字段。
CREATE TABLE IF NOT EXISTS feikong_document_business (
  document_type VARCHAR(32) NOT NULL COMMENT 'REIMBURSEMENT/PREAPPROVAL/ADVANCE/LOAN',
  document_id VARCHAR(64) NOT NULL COMMENT '单据唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  source_preapproval_no VARCHAR(64) NULL COMMENT '关联事前审批单号',
  source_advance_no VARCHAR(64) NULL COMMENT '关联预付款单号',
  offset_amount DECIMAL(18,2) NULL COMMENT '冲销/抵扣金额',
  expected_return_date DATE NULL COMMENT '预计核销/还款/完成日期',
  description VARCHAR(1000) NULL COMMENT '报销说明/备注',
  reason VARCHAR(1000) NULL COMMENT '申请/立项/借支说明',
  project_code VARCHAR(64) NULL,
  project_name VARCHAR(200) NULL,
  project_type VARCHAR(64) NULL,
  business_object VARCHAR(200) NULL COMMENT '广告项目/服务事项/维修对象/软件名称/培训主题等',
  business_content VARCHAR(1000) NULL COMMENT '业务内容/施工范围/用工内容/说明',
  counterparty_name VARCHAR(255) NULL COMMENT '合作方/服务机构/维修单位/供应商/出租方等',
  contract_no VARCHAR(64) NULL,
  fee_type VARCHAR(64) NULL COMMENT '费用类型/费用事项',
  expense_start_date DATE NULL,
  expense_end_date DATE NULL,
  business_start_date DATE NULL,
  business_end_date DATE NULL,
  period_text VARCHAR(100) NULL COMMENT '无法拆成日期的期间原文',
  address VARCHAR(255) NULL,
  channel VARCHAR(64) NULL COMMENT '投放渠道/招聘渠道/运输方式/出行方式/用工形式等',
  quantity DECIMAL(18,4) NULL COMMENT '数量/人数/套数/用量',
  unit VARCHAR(32) NULL,
  unit_price DECIMAL(18,4) NULL,
  area_sqm DECIMAL(18,4) NULL COMMENT '面积（平方米）',
  headcount INT NULL,
  estimated_tax_inclusive_amount DECIMAL(18,2) NULL,
  tax_rate DECIMAL(8,4) NULL COMMENT '0.09 表示 9%',
  tax_rate_text VARCHAR(32) NULL COMMENT '原税率文本，如 9%',
  invoice_type VARCHAR(64) NULL,
  invoice_required TINYINT(1) NULL,
  invoice_count INT NULL,
  origin VARCHAR(200) NULL,
  destination VARCHAR(200) NULL,
  transport_mode VARCHAR(64) NULL,
  travel_reason VARCHAR(1000) NULL,
  vehicle_plate VARCHAR(32) NULL,
  fuel_card_no VARCHAR(64) NULL,
  related_person_name VARCHAR(160) NULL,
  related_person_position VARCHAR(160) NULL,
  expected_payment_date DATE NULL,
  receipt_date DATE NULL,
  recharge_amount DECIMAL(18,2) NULL,
  retention_amount DECIMAL(18,2) NULL,
  invoice_period VARCHAR(64) NULL,
  prepayment_amount DECIMAL(18,2) NULL,
  invoice_difference_reason VARCHAR(1000) NULL,
  monthly_rent DECIMAL(18,2) NULL,
  monthly_property_fee DECIMAL(18,2) NULL,
  deposit_amount DECIMAL(18,2) NULL,
  rent_increase VARCHAR(64) NULL,
  payment_method VARCHAR(64) NULL,
  meter_power VARCHAR(64) NULL,
  rent_nature VARCHAR(32) NULL,
  rent_invoice VARCHAR(32) NULL,
  contract_years VARCHAR(32) NULL,
  negotiator VARCHAR(128) NULL,
  department_manager VARCHAR(128) NULL,
  item_collection_key VARCHAR(16) NULL COMMENT 'formData 中明细数组的 key：expenseItems/invoiceItems',
  payment_collection_key VARCHAR(16) NULL COMMENT 'formData 中付款数组的 key：paymentDetails/paymentRows',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (document_type, document_id),
  KEY idx_document_business_org (organization_id, document_type),
  KEY idx_document_business_project (project_code),
  KEY idx_document_business_counterparty (counterparty_name),
  KEY idx_document_business_contract (contract_no),
  KEY idx_document_business_fee_type (fee_type)
) COMMENT='单据业务扩展字段';

-- 单据明细行：替代 formData 中的 expenseItems / invoiceItems 数组。
CREATE TABLE IF NOT EXISTS feikong_document_item (
  item_id VARCHAR(64) NOT NULL,
  organization_id VARCHAR(64) NOT NULL DEFAULT '1',
  document_type VARCHAR(32) NOT NULL,
  document_id VARCHAR(64) NOT NULL,
  item_kind VARCHAR(16) NOT NULL DEFAULT 'EXPENSE' COMMENT 'EXPENSE/INVOICE',
  line_no INT NOT NULL,
  fee_type VARCHAR(64) NULL,
  item_name VARCHAR(200) NULL,
  occurred_start_date DATE NULL,
  occurred_end_date DATE NULL,
  occurred_period_text VARCHAR(100) NULL,
  invoice_no VARCHAR(64) NULL,
  invoice_code VARCHAR(32) NULL,
  invoice_type VARCHAR(32) NULL,
  invoice_date DATE NULL,
  check_code VARCHAR(64) NULL,
  tax_rate DECIMAL(8,4) NULL,
  tax_rate_text VARCHAR(32) NULL,
  amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  tax_amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  net_amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  quantity DECIMAL(18,4) NULL,
  unit VARCHAR(32) NULL,
  unit_price DECIMAL(18,4) NULL,
  project_name VARCHAR(200) NULL,
  supplier_name VARCHAR(200) NULL,
  memo VARCHAR(500) NULL,
  ocr_status VARCHAR(16) NULL,
  invoice_file_name VARCHAR(255) NULL,
  attachment_id VARCHAR(64) NULL,
  verify_status VARCHAR(16) NULL,
  verify_message VARCHAR(500) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (item_id),
  UNIQUE KEY uk_document_item_line (document_type, document_id, item_kind, line_no),
  KEY idx_document_item_org (organization_id, document_type),
  KEY idx_document_item_invoice (organization_id, invoice_no)
) COMMENT='单据费用及发票明细行';

-- 单据付款明细行：替代 formData 中的 paymentDetails 数组。
CREATE TABLE IF NOT EXISTS feikong_payment_detail (
  payment_id VARCHAR(64) NOT NULL,
  organization_id VARCHAR(64) NOT NULL DEFAULT '1',
  document_type VARCHAR(32) NOT NULL,
  document_id VARCHAR(64) NOT NULL,
  line_no INT NOT NULL,
  payee_name VARCHAR(200) NOT NULL DEFAULT '',
  bank_name VARCHAR(160) NULL,
  bank_account VARCHAR(64) NULL,
  amount DECIMAL(18,2) NOT NULL DEFAULT 0,
  invoice_required TINYINT(1) NOT NULL DEFAULT 0,
  invoice_count INT NULL,
  memo VARCHAR(500) NULL,
  PRIMARY KEY (payment_id),
  UNIQUE KEY uk_document_payment_line (document_type, document_id, line_no),
  KEY idx_document_payment_org (organization_id, document_type)
) COMMENT='单据付款明细行';

-- 单据附件关联：替代 formData 中文件字段的附件对象。
CREATE TABLE IF NOT EXISTS feikong_document_attachment (
  organization_id VARCHAR(64) NOT NULL DEFAULT '1',
  document_type VARCHAR(32) NOT NULL,
  document_id VARCHAR(64) NOT NULL,
  field_code VARCHAR(128) NOT NULL COMMENT '原表单字段 key',
  attachment_id VARCHAR(64) NOT NULL,
  original_name VARCHAR(255) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (document_type, document_id, field_code, attachment_id),
  KEY idx_document_attachment_org (organization_id, document_type)
) COMMENT='单据附件关联';

-- 未映射字段的强类型兜底表：保证旧表单字段可以完整回显，不退回 JSON 主存储。
CREATE TABLE IF NOT EXISTS feikong_document_attribute (
  organization_id VARCHAR(64) NOT NULL DEFAULT '1',
  document_type VARCHAR(32) NOT NULL,
  document_id VARCHAR(64) NOT NULL,
  field_key VARCHAR(128) NOT NULL,
  value_type VARCHAR(16) NOT NULL COMMENT 'TEXT/NUMBER/BOOLEAN/JSON',
  value_text VARCHAR(4000) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (document_type, document_id, field_key),
  KEY idx_document_attribute_org (organization_id, document_type)
) COMMENT='单据未映射字段兜底存储';

-- 统一单据查询视图 v_doc_index：汇总四类单据的公共字段，不存储独立数据
-- 输出字段：document_id 单据ID；document_no 单据编号；document_type 单据类型；organization_id 组织/租户ID；
-- form_id 表单配置ID；business_type_id 业务类型ID；form_version_id 表单版本；document_type_name 单据类型名称；
-- summary 摘要；status 状态；account_set_code 账套编码；applicant_id 申请人ID；applicant_name 申请人姓名；
-- department 部门；total_amount 汇总金额（人民币元）；change_request 是否存在变更申请；change_reason 变更原因；
-- created_at 创建时间；updated_at 更新时间；submitted_at 最近提交时间
CREATE OR REPLACE VIEW v_doc_index AS
  SELECT document_id, document_no, 'REIMBURSEMENT' AS document_type, organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason,
         created_at, updated_at, submitted_at
    FROM feikong_reimbursement_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'PREAPPROVAL', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason,
         created_at, updated_at, submitted_at
    FROM feikong_preapproval_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'ADVANCE', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason,
         created_at, updated_at, submitted_at
    FROM feikong_advance_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'LOAN', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason,
         created_at, updated_at, submitted_at
    FROM feikong_loan_doc WHERE deleted = 0;

CREATE TABLE IF NOT EXISTS feikong_approval_instance (
  instance_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '审批实例唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  flow_key VARCHAR(128) NOT NULL COMMENT '审批流程配置标识',
  flow_version_id BIGINT NULL COMMENT '启动时使用的流程版本号',
  current_step INT NOT NULL DEFAULT 0 COMMENT '当前流程节点序号，从 0 开始',
  status VARCHAR(32) NOT NULL COMMENT '审批实例状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '审批实例启动时间',
  completed_at DATETIME(3) NULL COMMENT '审批实例结束时间',
  UNIQUE KEY uk_approval_doc (document_type, document_id),
  KEY idx_approval_instance_status (status, created_at)
) COMMENT='单据审批实例';

-- 审批实例步骤快照：按实例保存本次实际执行的节点、角色和条件。
CREATE TABLE IF NOT EXISTS feikong_approval_instance_step (
  step_id VARCHAR(64) NOT NULL COMMENT '实例步骤唯一标识',
  instance_id VARCHAR(64) NOT NULL COMMENT '所属审批实例标识',
  step_index INT NOT NULL COMMENT '步骤序号，从 0 开始',
  node_key VARCHAR(128) NOT NULL COMMENT '配置中的节点标识',
  node_name VARCHAR(160) NOT NULL COMMENT '节点名称快照',
  node_type VARCHAR(16) NOT NULL COMMENT 'APPROVER/SIGN/CONDITION',
  sign_rule VARCHAR(8) NULL COMMENT '会签规则 ALL/ANY',
  condition_logic VARCHAR(8) NULL COMMENT '条件关系 AND/OR',
  condition_matched TINYINT(1) NULL COMMENT '条件节点是否命中',
  selected_role_key VARCHAR(128) NULL COMMENT '条件节点选中的角色标识',
  selected_role_name VARCHAR(160) NULL COMMENT '条件节点选中的角色名称快照',
  PRIMARY KEY (step_id),
  UNIQUE KEY uk_instance_step_index (instance_id, step_index),
  CONSTRAINT fk_approval_step_instance FOREIGN KEY (instance_id)
    REFERENCES feikong_approval_instance (instance_id) ON DELETE CASCADE
) COMMENT='审批实例步骤快照';

CREATE TABLE IF NOT EXISTS feikong_approval_instance_step_role (
  id BIGINT NOT NULL AUTO_INCREMENT,
  step_id VARCHAR(64) NOT NULL,
  role_key VARCHAR(128) NOT NULL COMMENT '角色标识',
  role_name_snapshot VARCHAR(160) NOT NULL COMMENT '角色名称快照',
  role_kind VARCHAR(16) NOT NULL COMMENT 'APPROVER/SIGN/YES/NO',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_instance_step_role (step_id, sort_order),
  CONSTRAINT fk_instance_step_role_step FOREIGN KEY (step_id)
    REFERENCES feikong_approval_instance_step (step_id) ON DELETE CASCADE
) COMMENT='审批实例步骤角色快照';

CREATE TABLE IF NOT EXISTS feikong_approval_instance_condition (
  id BIGINT NOT NULL AUTO_INCREMENT,
  step_id VARCHAR(64) NOT NULL,
  field_code VARCHAR(64) NOT NULL COMMENT '条件字段标识或原始字段名',
  field_label_snapshot VARCHAR(160) NOT NULL COMMENT '条件字段显示名',
  operator_code VARCHAR(16) NOT NULL COMMENT 'GT/GTE/LT/LTE/EQ/NE/CONTAINS',
  compare_value VARCHAR(500) NOT NULL COMMENT '条件比较值',
  actual_value VARCHAR(500) NULL COMMENT '单据实际值快照',
  matched TINYINT(1) NOT NULL DEFAULT 0 COMMENT '单个条件是否命中',
  sort_order INT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_instance_step_condition (step_id, sort_order),
  CONSTRAINT fk_instance_condition_step FOREIGN KEY (step_id)
    REFERENCES feikong_approval_instance_step (step_id) ON DELETE CASCADE
) COMMENT='审批实例条件判断快照';

CREATE TABLE IF NOT EXISTS feikong_document_change (
  change_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '变更申请唯一标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  form_id VARCHAR(128) NULL COMMENT '变更使用的表单配置标识',
  business_type_id VARCHAR(128) NULL COMMENT '变更使用的业务类型配置标识',
  form_version_id BIGINT NULL COMMENT '变更使用的表单版本号',
  summary VARCHAR(500) NULL COMMENT '变更后的单据摘要',
  account_set_code VARCHAR(64) NULL COMMENT '变更后的账套编码',
  document_type_name VARCHAR(160) NULL COMMENT '变更后的单据业务类型名称',
  department VARCHAR(160) NULL COMMENT '变更后的申请部门',
  total_amount DECIMAL(18,2) NULL COMMENT '变更后的单据汇总金额',
  change_reason VARCHAR(1000) NOT NULL COMMENT '变更申请原因',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '变更审批状态',
  requested_by VARCHAR(128) NOT NULL COMMENT '变更申请人用户标识',
  requested_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '变更申请提交时间',
  resolved_at DATETIME(3) NULL COMMENT '变更申请处理完成时间',
  KEY idx_doc_change (document_type, document_id, status)
) COMMENT='事前审批单变更申请头';

-- 变更字段明细：按字段保存变更后的值。
CREATE TABLE IF NOT EXISTS feikong_document_change_field (
  change_field_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  change_id VARCHAR(64) NOT NULL COMMENT '所属变更申请',
  field_key VARCHAR(128) NOT NULL COMMENT '表单字段名',
  value_type VARCHAR(16) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT/NUMBER/BOOLEAN/JSON',
  value_text TEXT NULL COMMENT '字段值文本；数字/布尔按类型解析',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '字段顺序',
  UNIQUE KEY uk_change_field (change_id, field_key),
  KEY idx_change_field_order (change_id, sort_order),
  CONSTRAINT fk_change_field_change FOREIGN KEY (change_id)
    REFERENCES feikong_document_change (change_id) ON DELETE CASCADE
) COMMENT='事前审批变更字段明细';

CREATE TABLE IF NOT EXISTS feikong_approval_task (
  task_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '审批任务唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  instance_id VARCHAR(64) NOT NULL COMMENT '所属审批实例标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  step_index INT NOT NULL COMMENT '流程节点序号，从 0 开始',
  node_id VARCHAR(128) NULL COMMENT '流程设计器中的节点标识',
  node_name VARCHAR(160) NOT NULL COMMENT '流程节点名称快照',
  assigned_role VARCHAR(128) NULL COMMENT '任务分配的审批角色',
  assigned_user_id VARCHAR(128) NULL COMMENT '任务处理人用户标识',
  assigned_user_name VARCHAR(160) NULL COMMENT '任务处理人姓名快照',
  task_status VARCHAR(32) NOT NULL COMMENT '任务状态，如待处理、通过或退回',
  arrived_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '任务流转到当前处理人的时间',
  handled_at DATETIME(3) NULL COMMENT '任务处理时间',
  KEY idx_task_user_status (assigned_user_id, task_status, arrived_at),
  KEY idx_task_role_status (assigned_role, task_status, arrived_at),
  KEY idx_task_document (document_type, document_id, step_index)
) COMMENT='审批人待办任务及任务处理状态';

CREATE TABLE IF NOT EXISTS feikong_approval_log (
  log_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '审批操作记录自增主键',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  instance_id VARCHAR(64) NOT NULL COMMENT '所属审批实例标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  task_id VARCHAR(64) NULL COMMENT '关联审批任务；提交类操作可以为空',
  step_index INT NULL COMMENT '操作发生的流程节点序号',
  node_name VARCHAR(160) NULL COMMENT '操作发生的流程节点名称',
  actor_id VARCHAR(128) NOT NULL COMMENT '操作人用户标识',
  actor_name VARCHAR(160) NOT NULL COMMENT '操作人姓名快照',
  action_code VARCHAR(32) NOT NULL COMMENT '操作代码',
  action_label VARCHAR(64) NOT NULL COMMENT '操作展示名称',
  opinion VARCHAR(2000) NULL COMMENT '审批意见或处理备注',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '操作发生时间',
  KEY idx_approval_log_document (document_type, document_id, created_at)
) COMMENT='单据提交、审批、退回等流程操作记录';

CREATE TABLE IF NOT EXISTS feikong_approval_cc (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '抄送记录自增主键',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  instance_id VARCHAR(64) NOT NULL COMMENT '所属审批实例标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  user_id VARCHAR(128) NOT NULL COMMENT '被抄送用户标识',
  user_name VARCHAR(160) NOT NULL COMMENT '被抄送用户姓名快照',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '抄送记录创建时间',
  KEY idx_cc_user (user_id, created_at)
) COMMENT='抄送给用户的审批单据记录';

CREATE TABLE IF NOT EXISTS feikong_attachment (
  attachment_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '附件唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  original_name VARCHAR(255) NOT NULL COMMENT '上传时的原始文件名',
  content_type VARCHAR(160) NULL COMMENT '文件 MIME 类型',
  size_bytes BIGINT NOT NULL COMMENT '文件大小，单位为字节',
  storage_key VARCHAR(500) NOT NULL COMMENT '文件在存储介质中的对象键或路径',
  uploaded_by VARCHAR(128) NOT NULL COMMENT '上传人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '附件记录创建时间',
  KEY idx_attachment_owner (uploaded_by, created_at)
) COMMENT='上传附件的元数据和对象存储定位信息';

CREATE TABLE IF NOT EXISTS feikong_invoice_claim (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '发票占用记录自增主键',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  invoice_no VARCHAR(128) NOT NULL COMMENT '发票号码',
  document_type VARCHAR(32) NOT NULL COMMENT '占用发票的单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '占用发票的单据标识',
  invoice_detail_id VARCHAR(64) NULL COMMENT '关联 feikong_invoice_detail.invoice_detail_id',
  claim_status VARCHAR(32) NOT NULL DEFAULT 'CLAIMED' COMMENT '发票占用状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发票占用记录创建时间',
  UNIQUE KEY uk_invoice_claim (organization_id, invoice_no),
  KEY idx_invoice_document (document_type, document_id),
  KEY idx_invoice_claim_detail (invoice_detail_id)
) COMMENT='单据已占用的发票号码及防重复报销记录';

-- 发票详细信息表：保存发票与申请单的关联及查验结果。
-- 按业务要求仅保留查验结果字段，不保存查验接口返回的完整报文。
CREATE TABLE IF NOT EXISTS feikong_invoice_detail (
  invoice_detail_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '发票明细唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_type VARCHAR(32) NOT NULL COMMENT '关联单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  invoice_type VARCHAR(8) NULL COMMENT '发票类型编码，如 01 增值税专用发票',
  invoice_code VARCHAR(32) NULL COMMENT '发票代码',
  invoice_no VARCHAR(64) NOT NULL COMMENT '发票号码，重复查验判重条件',
  tax_rate VARCHAR(32) NULL COMMENT '税率',
  invoice_date DATE NULL COMMENT '开票日期',
  amount DECIMAL(18,2) NULL COMMENT '金额（含税），单位为人民币元',
  tax_amount DECIMAL(18,2) NULL COMMENT '税额，单位为人民币元',
  net_amount DECIMAL(18,2) NULL COMMENT '不含税金额，单位为人民币元',
  check_code VARCHAR(64) NULL COMMENT '校验码（如有）',
  verify_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '查验结果：PENDING 未查验，PASSED 查验通过，FAILED 查验未通过',
  verify_message VARCHAR(500) NULL COMMENT '查验结果说明',
  verified_at DATETIME(3) NULL COMMENT '最近一次查验时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  UNIQUE KEY uk_invoice_detail_document (organization_id, document_type, document_id, invoice_no),
  KEY idx_invoice_detail_no (organization_id, invoice_no, verify_status),
  KEY idx_invoice_detail_document (document_type, document_id)
) COMMENT='单据发票明细及查验结果';

-- 发票 OCR 识别任务表：上传发票时写入 SUBMITTED，后台定时查询结果后回填。
CREATE TABLE IF NOT EXISTS feikong_invoice_ocr_task (
  ocr_task_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT 'OCR 任务唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  attachment_id VARCHAR(64) NOT NULL COMMENT '发票附件唯一标识',
  status VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED' COMMENT '任务状态：SUBMITTED 已提交待查询，PASSED 识别成功，FAILED 识别失败',
  result_json JSON NULL COMMENT 'OCR 识别结果（发票字段数组）',
  message VARCHAR(500) NULL COMMENT '识别结果说明',
  submitted_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '识别请求提交时间',
  queried_at DATETIME(3) NULL COMMENT '最近一次查询结果时间',
  completed_at DATETIME(3) NULL COMMENT '识别完成时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  UNIQUE KEY uk_invoice_ocr_attachment (organization_id, attachment_id),
  KEY idx_invoice_ocr_status (status, submitted_at)
) COMMENT='发票 OCR 识别任务';

CREATE TABLE IF NOT EXISTS feikong_voucher (
  voucher_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '凭证唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_type VARCHAR(32) NOT NULL COMMENT '来源单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '来源单据唯一标识',
  document_no VARCHAR(64) NOT NULL COMMENT '来源单据编号',
  push_status VARCHAR(32) NOT NULL DEFAULT 'GENERATED' COMMENT '凭证推送状态',
  voucher_json JSON NOT NULL COMMENT '凭证及分录内容 JSON',
  push_response_json JSON NULL COMMENT '外部系统推送响应 JSON',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '凭证记录创建时间',
  pushed_at DATETIME(3) NULL COMMENT '凭证成功推送时间',
  UNIQUE KEY uk_voucher_document (organization_id, document_type, document_id),
  KEY idx_voucher_status (push_status, created_at)
) COMMENT='凭证数据、推送状态和外部推送响应';

CREATE TABLE IF NOT EXISTS feikong_outbox_event (
  event_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '集成事件唯一标识',
  aggregate_type VARCHAR(64) NOT NULL COMMENT '业务聚合类型',
  aggregate_id VARCHAR(128) NOT NULL COMMENT '业务聚合对象标识',
  event_type VARCHAR(128) NOT NULL COMMENT '事件类型编码',
  payload_json JSON NOT NULL COMMENT '待投递的事件内容 JSON',
  delivery_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '事件投递状态',
  retry_count INT NOT NULL DEFAULT 0 COMMENT '已重试次数',
  next_retry_at DATETIME(3) NULL COMMENT '下次允许重试的时间',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '事件记录创建时间',
  KEY idx_outbox_delivery (delivery_status, next_retry_at)
) COMMENT='待异步投递的集成事件及重试状态';

-- 兼容已存在的三列版 feikong_ledger_subject；新库已有这两列时会跳过。
SET @ledger_aux_column_missing = NOT EXISTS (
  SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'feikong_ledger_subject'
    AND COLUMN_NAME = 'available_auxiliary_accounting'
);
SET @ledger_aux_column_ddl = IF(
  @ledger_aux_column_missing,
  CONCAT('ALTER TABLE feikong_ledger_subject ADD COLUMN available_auxiliary_accounting VARCHAR(255) NOT NULL DEFAULT ', QUOTE(''), ' COMMENT ''可用辅助核算'' AFTER subject_name'),
  'SELECT 1'
);
PREPARE ledger_aux_column_stmt FROM @ledger_aux_column_ddl;
EXECUTE ledger_aux_column_stmt;
DEALLOCATE PREPARE ledger_aux_column_stmt;

SET @ledger_attribute_column_missing = NOT EXISTS (
  SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'feikong_ledger_subject'
    AND COLUMN_NAME = 'subject_attribute_name'
);
SET @ledger_attribute_column_ddl = IF(
  @ledger_attribute_column_missing,
  CONCAT('ALTER TABLE feikong_ledger_subject ADD COLUMN subject_attribute_name VARCHAR(255) NOT NULL DEFAULT ', QUOTE(''), ' COMMENT ''标准科目属性名称'' AFTER balance_direction'),
  'SELECT 1'
);
PREPARE ledger_attribute_column_stmt FROM @ledger_attribute_column_ddl;
EXECUTE ledger_attribute_column_stmt;
DEALLOCATE PREPARE ledger_attribute_column_stmt;

-- 基础资料与组织表。原分散脚本中的 DROP TABLE 已移除，避免建表时误删数据。
-- 基础资料建表脚本：账套与部门、员工、角色与角色成员、项目管理、供应商

-- 账套与部门组织架构
CREATE TABLE IF NOT EXISTS feikong_resource_account_set (
  account_set_id VARCHAR(128) NOT NULL COMMENT '账套唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  account_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '账套编码',
  account_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '账套名称',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '启用标记：启用1、停用0',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (account_set_id, organization_id),
  KEY idx_account_set_query (organization_id, enabled),
  KEY idx_account_set_code (organization_id, account_code)
) COMMENT='账套基本信息';

CREATE TABLE IF NOT EXISTS feikong_resource_department (
  department_id VARCHAR(128) NOT NULL COMMENT '部门唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  account_set_id VARCHAR(128) NOT NULL COMMENT '所属账套标识',
  parent_id VARCHAR(128) DEFAULT NULL COMMENT '上级部门标识，NULL 表示账套下的一级部门',
  department_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '部门编码',
  department_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '部门名称',
  category VARCHAR(64) NOT NULL DEFAULT '' COMMENT '费用分类',
  note VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (department_id, organization_id),
  KEY idx_department_account (organization_id, account_set_id, parent_id),
  KEY idx_department_code (organization_id, account_set_id, department_code)
) COMMENT='账套部门组织架构';

-- 员工基础资料
CREATE TABLE IF NOT EXISTS feikong_resource_staff (
  staff_id VARCHAR(128) NOT NULL COMMENT '员工唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  staff_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '姓名',
  department VARCHAR(128) NOT NULL DEFAULT '' COMMENT '部门名称',
  position VARCHAR(128) NOT NULL DEFAULT '' COMMENT '岗位',
  mobile VARCHAR(32) NOT NULL DEFAULT '' COMMENT '手机号码',
  card_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '卡号',
  certificate_type VARCHAR(64) NOT NULL DEFAULT '' COMMENT '证件类型',
  certificate_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '证件号码',
  status VARCHAR(32) NOT NULL DEFAULT '1' COMMENT '状态：在职1、离职0',
  account_set_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '所属账套编码',
  department_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '所属部门标识',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (staff_id, organization_id),
  KEY idx_staff_name (organization_id, staff_name),
  KEY idx_staff_department (organization_id, department_id)
) COMMENT='员工基本信息';

-- 角色与角色成员
CREATE TABLE IF NOT EXISTS feikong_resource_role (
  role_id VARCHAR(128) NOT NULL COMMENT '角色唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  role_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '角色编码',
  role_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '角色名称',
  description VARCHAR(512) NOT NULL DEFAULT '' COMMENT '角色简介',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '生效标记：生效1、停用0',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (role_id, organization_id),
  KEY idx_role_code (organization_id, role_code)
) COMMENT='角色基本信息';

CREATE TABLE IF NOT EXISTS feikong_resource_role_member (
  role_member_id VARCHAR(255) NOT NULL COMMENT '角色成员唯一标识（roleId:memberId）',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  role_id VARCHAR(128) NOT NULL COMMENT '所属角色标识',
  member_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '成员标识',
  user_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '用户标识',
  staff_id VARCHAR(128) NOT NULL DEFAULT '' COMMENT '关联员工标识',
  member_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '成员姓名',
  department VARCHAR(128) NOT NULL DEFAULT '' COMMENT '部门名称',
  position VARCHAR(128) NOT NULL DEFAULT '' COMMENT '岗位',
  mobile VARCHAR(32) NOT NULL DEFAULT '' COMMENT '手机号码',
  card_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '卡号',
  certificate_type VARCHAR(64) NOT NULL DEFAULT '' COMMENT '证件类型',
  certificate_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '证件号码',
  status VARCHAR(32) NOT NULL DEFAULT '1' COMMENT '状态：在职1、离职0',
  scope_type VARCHAR(32) NOT NULL DEFAULT 'department' COMMENT '管理范围类型',
  scope_departments TEXT NOT NULL COMMENT '指定组织标识，逗号分隔',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (role_member_id, organization_id),
  KEY idx_role_member_role (organization_id, role_id),
  KEY idx_role_member_staff (organization_id, staff_id)
) COMMENT='角色成员及管理范围';

-- 项目管理
CREATE TABLE IF NOT EXISTS feikong_resource_managed_project (
  managed_project_id VARCHAR(128) NOT NULL COMMENT '项目唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  project_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '项目编码',
  project_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '项目名称',
  organization_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '组织',
  manager_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '项目经理姓名',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (managed_project_id, organization_id),
  KEY idx_managed_project_code (organization_id, project_code),
  KEY idx_managed_project_name (organization_id, project_name)
) COMMENT='项目管理基本信息';

-- 供应商管理
CREATE TABLE IF NOT EXISTS feikong_resource_supplier (
  supplier_id VARCHAR(128) NOT NULL COMMENT '供应商唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  supplier_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '供应商编码',
  supplier_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '供应商名称',
  short_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '简称',
  category VARCHAR(64) NOT NULL DEFAULT '' COMMENT '分类',
  region VARCHAR(64) NOT NULL DEFAULT '' COMMENT '地区',
  industry VARCHAR(64) NOT NULL DEFAULT '' COMMENT '行业',
  office_address VARCHAR(255) NOT NULL DEFAULT '' COMMENT '办公地址',
  language VARCHAR(64) NOT NULL DEFAULT '' COMMENT '语言',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (supplier_id, organization_id),
  KEY idx_supplier_code (organization_id, supplier_code),
  KEY idx_supplier_name (organization_id, supplier_name)
) COMMENT='供应商管理基本信息';

-- 租赁管理：主表 + 预付款、历史合同、附件三张明细表，替代原 feikong_resource 的 lease JSON。
CREATE TABLE IF NOT EXISTS feikong_resource_lease (
  lease_id VARCHAR(128) NOT NULL COMMENT '租赁唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  store_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '所属门店',
  lessor VARCHAR(255) NOT NULL DEFAULT '' COMMENT '出租方',
  address VARCHAR(255) NOT NULL DEFAULT '' COMMENT '租赁地址',
  contract_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '合同编号',
  start_date DATE NULL COMMENT '租赁开始日期',
  end_date DATE NULL COMMENT '租赁结束日期',
  monthly_rent DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '月租金',
  property_fee DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '月物业费',
  area DECIMAL(18,4) NULL COMMENT '面积（平方米）',
  deposit DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '押金',
  unit_rent DECIMAL(18,4) NULL COMMENT '每平方价格',
  rent_increase VARCHAR(64) NOT NULL DEFAULT '' COMMENT '租金增长率',
  payment_method VARCHAR(32) NOT NULL DEFAULT '' COMMENT '付款方式',
  meter_power VARCHAR(64) NOT NULL DEFAULT '' COMMENT '电表功率',
  rent_nature VARCHAR(32) NOT NULL DEFAULT '' COMMENT '租赁性质',
  rent_invoice VARCHAR(32) NOT NULL DEFAULT '' COMMENT '租金有无发票',
  invoice_method VARCHAR(64) NOT NULL DEFAULT '' COMMENT '开票方式',
  tax_rate VARCHAR(32) NOT NULL DEFAULT '' COMMENT '税率',
  invoice_unit VARCHAR(255) NOT NULL DEFAULT '' COMMENT '开票单位',
  expected_invoice_count INT NOT NULL DEFAULT 0 COMMENT '应开发票张数',
  invoice_return_status VARCHAR(32) NOT NULL DEFAULT '否' COMMENT '是否回票',
  invoice_period VARCHAR(64) NOT NULL DEFAULT '' COMMENT '发票所属月份',
  invoice_issuer VARCHAR(255) NOT NULL DEFAULT '' COMMENT '开票方',
  preapproval_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '关联事前审批单号',
  registration_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '关联立项编号',
  preapproval_summary VARCHAR(255) NOT NULL DEFAULT '' COMMENT '关联立项摘要',
  account_set_code VARCHAR(64) NOT NULL DEFAULT '' COMMENT '账套编码',
  prepayment_document_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '关联预付款单号',
  paid_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '已付款金额',
  contract_status VARCHAR(32) NOT NULL DEFAULT '' COMMENT '合同状态',
  department VARCHAR(160) NOT NULL DEFAULT '' COMMENT '责任部门',
  negotiator VARCHAR(128) NOT NULL DEFAULT '' COMMENT '谈判人/经办人',
  department_manager VARCHAR(128) NOT NULL DEFAULT '' COMMENT '部门经理',
  sign_date DATE NULL COMMENT '合同签订日期',
  remark VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '备注',
  settlement_document_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '关联结算报销单号',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  created_by VARCHAR(128) NOT NULL COMMENT '创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (lease_id, organization_id),
  KEY idx_lease_store (organization_id, store_name),
  KEY idx_lease_contract (organization_id, contract_no),
  KEY idx_lease_end_date (organization_id, end_date)
) COMMENT='租赁管理基本信息';

CREATE TABLE IF NOT EXISTS feikong_resource_lease_prepayment (
  prepayment_id VARCHAR(128) NOT NULL COMMENT '预付款记录唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  lease_id VARCHAR(128) NOT NULL COMMENT '所属租赁标识',
  line_no INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  document_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '预付款单号',
  summary VARCHAR(255) NOT NULL DEFAULT '' COMMENT '预付款摘要',
  amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '预付款金额',
  payment_date DATE NULL COMMENT '付款日期',
  invoice_method VARCHAR(64) NOT NULL DEFAULT '' COMMENT '票种',
  tax_rate VARCHAR(32) NOT NULL DEFAULT '' COMMENT '税率',
  payee_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '收款人',
  bank_account VARCHAR(64) NOT NULL DEFAULT '' COMMENT '收款账号',
  status VARCHAR(32) NOT NULL DEFAULT '' COMMENT '核销状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (prepayment_id, organization_id),
  KEY idx_lease_prepayment_lease (organization_id, lease_id, line_no)
) COMMENT='租赁关联预付款明细';

CREATE TABLE IF NOT EXISTS feikong_resource_lease_history (
  history_id VARCHAR(128) NOT NULL COMMENT '历史合同唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  lease_id VARCHAR(128) NOT NULL COMMENT '所属租赁标识',
  line_no INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  contract_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '历史合同编号',
  start_date DATE NULL COMMENT '历史合同开始日期',
  end_date DATE NULL COMMENT '历史合同结束日期',
  area DECIMAL(18,4) NULL COMMENT '面积（平方米）',
  monthly_rent DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '月租金',
  deposit DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '押金',
  unit_rent DECIMAL(18,4) NULL COMMENT '每平方价格',
  property_fee DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '月物业费',
  payment_method VARCHAR(32) NOT NULL DEFAULT '' COMMENT '付款方式',
  status VARCHAR(32) NOT NULL DEFAULT '' COMMENT '合同状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',
  PRIMARY KEY (history_id, organization_id),
  KEY idx_lease_history_lease (organization_id, lease_id, line_no)
) COMMENT='租赁历史合同明细';

CREATE TABLE IF NOT EXISTS feikong_resource_lease_file (
  file_id VARCHAR(128) NOT NULL COMMENT '租赁附件唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  lease_id VARCHAR(128) NOT NULL COMMENT '所属租赁标识',
  line_no INT NOT NULL DEFAULT 0 COMMENT '显示顺序',
  file_name VARCHAR(255) NOT NULL DEFAULT '' COMMENT '附件名称',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
  PRIMARY KEY (file_id, organization_id),
  KEY idx_lease_file_lease (organization_id, lease_id, line_no)
) COMMENT='租赁合同附件名称';
