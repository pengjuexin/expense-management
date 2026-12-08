-- 全量建表脚本。按需先执行 drop-all-tables.sql 清理旧表。
USE my_app;
SET NAMES utf8mb4;

-- 数据库表结构定义。
-- Consolidated schema for the my_app business database.
-- Application JSON payloads are retained alongside indexed business columns so form schemas can evolve independently.

-- 旧版 JSON 目录表暂时保留，仅用于升级时首次读取并迁移旧数据。
CREATE TABLE IF NOT EXISTS feikong_config_catalog (
  catalog_id TINYINT NOT NULL PRIMARY KEY COMMENT '目录记录主键，当前为单条配置',
  draft_json JSON NOT NULL COMMENT '配置目录草稿 JSON',
  active_json JSON NOT NULL COMMENT '当前生效的配置目录 JSON',
  revision BIGINT NOT NULL DEFAULT 1 COMMENT '目录配置修订号',
  updated_by VARCHAR(100) NOT NULL COMMENT '最后修改人用户标识',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后修改时间'
) COMMENT='旧版配置管理目录 JSON 迁移来源';

-- 新版菜单与表单树：每个目录或表单单独一行，菜单层级通过 parent_node_id 表示。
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
  preapproval_form_ids_json JSON NULL COMMENT '允许关联的事前审批表单标识列表',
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

CREATE TABLE IF NOT EXISTS feikong_config_default (
  config_kind VARCHAR(32) NOT NULL COMMENT '标准配置类别，如 catalog、form、folder-form、flow、template 或 subjects',
  config_key VARCHAR(128) NOT NULL COMMENT '标准配置唯一键',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '标准配置默认排序值',
  config_json JSON NOT NULL COMMENT '标准配置内容 JSON',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '标准配置记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '标准配置记录更新时间',
  PRIMARY KEY (config_kind, config_key),
  KEY idx_config_default_order (config_kind, sort_order)
) COMMENT='系统标准配置默认值，只读供业务接口读取';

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
  config_kind VARCHAR(16) NOT NULL COMMENT '配置类型，例如 form 或 flow',
  config_key VARCHAR(128) NOT NULL COMMENT '表单或流程配置标识',
  version_no INT NOT NULL COMMENT '同一配置下的递增版本序号',
  config_json JSON NOT NULL COMMENT '该版本的完整配置 JSON 快照',
  created_by VARCHAR(100) NOT NULL COMMENT '版本创建人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '版本创建时间',
  UNIQUE KEY uk_config_version (config_kind, config_key, version_no),
  KEY idx_config_active_lookup (config_kind, config_key, version_no)
) COMMENT='表单和审批流程的不可变版本快照';
ALTER TABLE feikong_config_version AUTO_INCREMENT = 2;

CREATE TABLE IF NOT EXISTS feikong_config_template (
  template_id VARCHAR(128) NOT NULL PRIMARY KEY COMMENT '分组模板标识',
  template_json JSON NOT NULL COMMENT '分组模板内容 JSON',
  updated_by VARCHAR(100) NOT NULL COMMENT '最后修改人用户标识',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后修改时间'
) COMMENT='动态表单分组模板库';

CREATE TABLE IF NOT EXISTS feikong_config_template_state (
  state_id TINYINT NOT NULL PRIMARY KEY COMMENT '模板状态记录主键',
  updated_by VARCHAR(100) NOT NULL COMMENT '最后修改人用户标识',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后修改时间'
) COMMENT='分组模板库的保存状态标记';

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
  form_data JSON NOT NULL COMMENT '动态表单业务字段 JSON',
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
  form_data JSON NOT NULL COMMENT '动态表单业务字段 JSON',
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
  form_data JSON NOT NULL COMMENT '动态表单业务字段 JSON',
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
  form_data JSON NOT NULL COMMENT '动态表单业务字段 JSON',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '记录创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '记录最后更新时间',
  submitted_at DATETIME(3) NULL COMMENT '最近一次提交时间',
  deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记，1 表示已删除',
  UNIQUE KEY uk_loan_doc_no (document_no),
  KEY idx_loan_owner_status (applicant_id, status, created_at),
  KEY idx_loan_business (business_type_id, created_at)
) COMMENT='借支单业务主表';

-- 统一单据查询视图 v_doc_index：汇总四类单据的公共字段，不存储独立数据
-- 输出字段：document_id 单据ID；document_no 单据编号；document_type 单据类型；organization_id 组织/租户ID；
-- form_id 表单配置ID；business_type_id 业务类型ID；form_version_id 表单版本；document_type_name 单据类型名称；
-- summary 摘要；status 状态；account_set_code 账套编码；applicant_id 申请人ID；applicant_name 申请人姓名；
-- department 部门；total_amount 汇总金额（人民币元）；change_request 是否存在变更申请；change_reason 变更原因；
-- form_data 动态表单 JSON；created_at 创建时间；updated_at 更新时间；submitted_at 最近提交时间
CREATE OR REPLACE VIEW v_doc_index AS
  SELECT document_id, document_no, 'REIMBURSEMENT' AS document_type, organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason, form_data,
         created_at, updated_at, submitted_at
    FROM feikong_reimbursement_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'PREAPPROVAL', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason, form_data,
         created_at, updated_at, submitted_at
    FROM feikong_preapproval_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'ADVANCE', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason, form_data,
         created_at, updated_at, submitted_at
    FROM feikong_advance_doc WHERE deleted = 0
  UNION ALL
  SELECT document_id, document_no, 'LOAN', organization_id, form_id, business_type_id,
         form_version_id, document_type_name, summary, status, account_set_code, applicant_id,
         applicant_name, department, total_amount, change_request, change_reason, form_data,
         created_at, updated_at, submitted_at
    FROM feikong_loan_doc WHERE deleted = 0;

CREATE TABLE IF NOT EXISTS feikong_approval_instance (
  instance_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '审批实例唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  flow_key VARCHAR(128) NOT NULL COMMENT '审批流程配置标识',
  flow_version_id BIGINT NULL COMMENT '启动时使用的流程版本号',
  flow_snapshot JSON NOT NULL COMMENT '启动时的流程和节点快照 JSON',
  current_step INT NOT NULL DEFAULT 0 COMMENT '当前流程节点序号，从 0 开始',
  status VARCHAR(32) NOT NULL COMMENT '审批实例状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '审批实例启动时间',
  completed_at DATETIME(3) NULL COMMENT '审批实例结束时间',
  UNIQUE KEY uk_approval_doc (document_type, document_id),
  KEY idx_approval_instance_status (status, created_at)
) COMMENT='单据审批实例及启动时的流程快照';

CREATE TABLE IF NOT EXISTS feikong_document_change (
  change_id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT '变更申请唯一标识',
  document_type VARCHAR(32) NOT NULL COMMENT '单据类型编码',
  document_id VARCHAR(64) NOT NULL COMMENT '关联单据唯一标识',
  proposed_json JSON NOT NULL COMMENT '申请变更后的单据内容 JSON',
  change_reason VARCHAR(1000) NOT NULL COMMENT '变更申请原因',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '变更审批状态',
  requested_by VARCHAR(128) NOT NULL COMMENT '变更申请人用户标识',
  requested_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '变更申请提交时间',
  resolved_at DATETIME(3) NULL COMMENT '变更申请处理完成时间',
  KEY idx_doc_change (document_type, document_id, status)
) COMMENT='事前审批单变更申请及待审批内容';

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

CREATE TABLE IF NOT EXISTS feikong_resource (
  resource_type VARCHAR(64) NOT NULL COMMENT '资源类别，如 account-set、staff、role、supplier、managed-project 或 lease',
  resource_id VARCHAR(128) NOT NULL COMMENT '资源唯一标识',
  organization_id VARCHAR(64) NOT NULL DEFAULT '1' COMMENT '组织/租户隔离标识',
  parent_id VARCHAR(128) NULL COMMENT '父资源标识，用于层级资源关系',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '同级资源的显示排序值',
  payload_json JSON NOT NULL COMMENT '资源业务字段 JSON',
  created_by VARCHAR(128) NOT NULL COMMENT '资源创建人用户标识',
  updated_by VARCHAR(128) NOT NULL COMMENT '资源最后修改人用户标识',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '资源创建时间',
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '资源最后更新时间',
  PRIMARY KEY (resource_type, resource_id, organization_id),
  KEY idx_resource_parent (resource_type, parent_id, sort_order)
) COMMENT='组织、账套、部门、人员、角色、供应商、项目和租赁等配置资源';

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
  invoice_json JSON NOT NULL COMMENT '发票明细 JSON 快照',
  claim_status VARCHAR(32) NOT NULL DEFAULT 'CLAIMED' COMMENT '发票占用状态',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发票占用记录创建时间',
  UNIQUE KEY uk_invoice_claim (organization_id, invoice_no),
  KEY idx_invoice_document (document_type, document_id)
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
