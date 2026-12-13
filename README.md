# Expense Management（费控管理系统）

React 前端、Spring Boot 后端和 OceanBase/MySQL 数据库脚本放在同一项目目录，开发环境从数据库读取配置标准数据和演示数据。

## 项目结构

```text
expense-management/
├── frontend/   React 18、Dva 2、Ant Design 4、Webpack 5
├── backend/    Java 17、Spring Boot 3、Gradle
├── sql/        数据库建表、标准配置和本地演示数据脚本
├── .gitignore  前后端通用忽略规则
└── README.md
```

## 环境准备

- Node.js 和 npm
- Java 17
- Gradle 8.14.3（后端已提供 Gradle Wrapper）
- OceanBase MySQL 模式或兼容 MySQL 8 的数据库

默认数据库配置为 `127.0.0.1:3306/my_app`，用户名和密码均为 `root`。可通过后端环境变量覆盖连接信息。

## 初始化数据库

在业务库 `my_app` 中按顺序执行：

```text
sql/schema-oceanbase-mysql.sql
sql/insert-all-data.sql
```

`schema-oceanbase-mysql.sql` 创建业务表；`insert-all-data.sql` 导入标准表单、审批流、分组模板、菜单、账簿科目 Excel 数据、基础资料和本地演示数据。旧数据库如果已有 `feikong_ledger_subject` 表、但缺少账簿科目扩展字段，应先执行 `sql/migration-ledger-subject-expand.sql`，再重启后端；不要为此重建或删除整库。需要重置数据库时才执行 `sql/drop-all-tables.sql`，该脚本会删除 `my_app` 中全部表结构和数据。

如果只需要清除演示单据、审批、凭证、发票、附件和租赁数据，保留表单/流程配置与账套、部门、员工、角色、供应商、项目等基础资料，执行 `sql/clear-demo-data.sql`；同时清空 `backend/data/attachments` 下的演示附件文件。

当前 schema 为最终结构：四类单据已合并到 `feikong_document`，通过 `document_type` 区分；审批实例使用 `feikong_approval_instance_step` / `_step_role` / `_condition`，单据业务字段使用 typed 侧表，变更申请使用 `feikong_document_change_field`，发票占用通过 `feikong_invoice_detail` 引用。流程节点角色和实例步骤角色的 `role_key` 统一保存 `feikong_resource_role.role_id`，角色名称仅作为展示快照；审批人成员实时读取 `feikong_resource_role_member`。四类单据主表、审批实例、变更申请和发票占用均不再包含旧 JSON 列，遗留 `feikong_resource` 表已删除。旧库升级需要先执行上一版本的迁移流程；本版本不再包含启动期 JSON 迁移代码。

`feikong_business_field` 是表单字段与 typed 业务列的字典：表单字段通过 `feikong_form_field.business_field_key` 选择目标业务字段。配置中心发布表单时会校验映射必须存在且同一表单内不重复；`FormBusinessFieldMigration` 启动时按内置别名表为存量表单回填映射。字典可通过 `GET /api/config/business-fields` 获取。

单据列表接口 `GET /api/documents` 支持 `type`、`documentNo`、`businessType`、`summary`、`status` 服务端筛选；单据 DTO 同时返回 `business` typed 对象和平铺业务字段，动态表单值仍通过 `formData` 返回。业务类型筛选项由 `GET /api/documents/business-types` 提供。

## 本地启动

在项目根目录分别开两个终端。

启动后端：

```bash
cd backend
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

后端默认监听 `http://localhost:8080`。

启动前端：

```bash
cd frontend
npm ci
npm start
```

前端默认运行于 `http://localhost:3000`，开发服务器会把 `/api` 请求代理到后端。开发环境可用页面顶部的本地身份选择器切换用户身份。

## 构建

```bash
cd frontend && npm run build
cd ../backend && ./gradlew build
```

详细说明见 [前端 README](frontend/README.md) 和 [后端 README](backend/README.md)。

## 回归测试

后端启动后可在项目根目录执行：

```bash
node scripts/resource-typed-regression-test.mjs
node scripts/approval-flow-test.mjs
node scripts/config-version-approval-test.mjs
node scripts/e2e-all-forms-test.mjs
```

`config-version-approval-test.mjs` 会为每个表单发布修改前后版本并创建审批单据，`e2e-all-forms-test.mjs` 会创建全类型申请单；建议在独立测试库执行，或测试后清理 `VER-*` / `E2E-*` / `审批链路测试-*` 单据。
