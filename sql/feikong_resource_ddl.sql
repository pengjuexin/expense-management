-- 基础资料建表脚本：账套与部门、员工、角色与角色成员、项目管理、供应商
SET NAMES utf8mb4;

-- 账套与部门组织架构
DROP TABLE IF EXISTS feikong_resource_account_set;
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

DROP TABLE IF EXISTS feikong_resource_department;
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
DROP TABLE IF EXISTS feikong_resource_staff;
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
DROP TABLE IF EXISTS feikong_resource_role;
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

DROP TABLE IF EXISTS feikong_resource_role_member;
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
DROP TABLE IF EXISTS feikong_resource_managed_project;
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
DROP TABLE IF EXISTS feikong_resource_supplier;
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
