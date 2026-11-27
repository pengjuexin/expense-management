# 费控管理后端

按当前 React 前端 `src/services/api.js` 提供接口，目标数据库为 OceanBase MySQL 模式。项目使用 Java 17、Gradle、Spring Boot 3.5 和 Spring JDBC；没有引入 JumpBase/BBIP 私有依赖，身份认证和外部集成通过适配点接入。

## 本地运行

准备 Java 17、Gradle 8.14.3，以及 OceanBase MySQL 租户。先创建并切换到业务库，再使用 OceanBase/MySQL 客户端执行以下建表和种子 SQL：

```text
../sql/schema-oceanbase-mysql.sql
../sql/seed-config-defaults.sql（必需：配置目录、表单、流程、模板、U9 科目和原型组织架构标准默认值）
../sql/seed-local.sql（本地演示人员、角色、租房、单据、审批和凭证测试数据）
```

已初始化过标准默认数据的数据库，如果需要更新文件夹表单默认组件，另执行 `../sql/upgrade-folder-form-default.sql`。

在 `backend/` 目录启动服务：

```bash
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

或构建容器镜像：

```bash
docker build -t feikong-api:local .
```

默认监听 `8080`。未设置环境变量时，数据库默认连接 `jdbc:mysql://127.0.0.1:3306/my_app`，用户名和密码均为 `root`。连接 OceanBase 或其他数据库时，通过环境变量覆盖：

```bash
DB_URL='jdbc:mysql://<OceanBase地址>:2881/<数据库>?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai' \
DB_USERNAME='<用户名>@<租户>#<集群>' \
DB_PASSWORD='<密码>' \
SPRING_PROFILES_ACTIVE=local ./gradlew bootRun
```

服务端不会自动执行 DDL。全新数据库执行更新后的 schema 即可。附件默认写入 `./data/attachments`；可用 `ATTACHMENT_DIR` 指向持久化卷。探活地址为 `GET /api/health`。

前端开发服务器已有 `/api` 代理，默认转发到 `http://localhost:8080`。开发和生产界面均从后端读取数据；标准组织架构由 `../sql/seed-config-defaults.sql` 提供；人员、租房和单据演示数据由 `../sql/seed-local.sql` 提供。本地通过 `http://localhost:3000` 访问时，前端会发送 `X-User-Id` 开发身份头。

## 数据模型

- 四类单据分别写入 `feikong_reimbursement_doc`、`feikong_preapproval_doc`、`feikong_advance_doc`、`feikong_loan_doc`；`v_doc_index` 提供跨类型查询视图。动态字段以 `form_data` JSON 保存，常用的状态、金额、申请人、账套、表单类型和版本另列为可索引字段。
- `feikong_config_catalog` 保存菜单树的草稿与生效版本；`feikong_config_version` 保存不可变的表单/流程版本。表单和流程各自继承或独立生效。每张单据记录表单版本号，历史单据按原版本读取；审批实例保存流程快照，流程后续变更不改写已启动的审批。
- `feikong_config_default` 保存标准默认目录、38 组具体单据表单/流程、4 组单据类型通用表单/流程、5 组文件夹表单、15 个分组模板和 U9 科目目录；基线由 `../sql/seed-config-defaults.sql` 初始化，配置读取接口从数据库返回。配置管理中的用户变更保存到 `feikong_config_catalog`、`feikong_config_version` 和模板业务表，不覆盖标准默认值。
- `feikong_approval_task` 保存当前待办及处理结果，`feikong_approval_log` 保存按时间排列的操作轨迹。支持角色节点、条件节点和会签节点；审批节点按角色成员分配，条件节点使用前端流程设计器的字段/关系/值 JSON。
- `feikong_resource` 承载组织、账套及部门树、人员、角色成员、供应商、项目和租赁记录。结构化核心交易使用单独主表，变化频繁的配置资料使用 JSON。
- `feikong_invoice_claim` 在提交时登记发票号码，提供单据内重复检查和跨单据重复拦截。
- `feikong_voucher` 保存由财务凭证规则服务生成的凭证载荷；`feikong_outbox_event` 为后续 SofaMQ/银行/U9 等异步集成预留事务消息表。

## 已覆盖的前端接口

配置管理：数据库标准默认目录、表单、流程、分组模板、U9 科目目录，以及配置目录激活、表单/流程版本保存、部门人员、角色与角色成员、账套部门树、供应商和项目。

组织和人员同步接口为 `POST /api/settings/organization-tree/sync` 与 `POST /api/settings/staff/sync`。本地开发环境从 `feikong_resource` 返回已初始化的组织树和演示人员；接入正式外部数据源还需要上游地址、认证方式及字段协议。

单据与审批：单据列表/创建/修改/删除/详情/提交、事前审批选项、事前审批变更、我的待办/抄送/已办/历史、通过/退回操作、流程记录，以及项目台账查询。

租房和财务：租赁记录查询、续租和回票草稿创建、凭证列表/预览/推送接口、附件上传下载、发票重复校验。

接口统一返回 `{ "success": true, "data": ... }`，错误返回 `{ "success": false, "message": ... }`，与前端 `request()` 的 envelope 解析兼容。

## 外部集成接入点

- `ActorProvider` 读取 Spring `Principal`。`local` profile 才允许使用开发身份头；生产由 JumpBase/BBIP 认证适配器提供 `ActorIdentity`（已验证的用户、姓名和组织），不要从客户端透传组织头，也不要在生产启用 `local` profile。
- `U9VoucherGateway` 当前是明确返回 501 的未配置适配器。接入 BBIP/U9 权限和客户端 UKey 后替换实现，再由凭证服务调用。
- 发票 OCR 当前返回 501；需要提供 OCR 服务地址、签名及字段映射后接入。
- 凭证预览只读取 `feikong_voucher` 已保存的数据。凭证分录规则暂未实现或臆造；规则确认后接入财务生成器并调用 `FinanceService.saveGeneratedVoucher(...)` 保存结果。
- 附件当前采用本地文件系统，生产应替换为对象存储适配器。银行直联、回调验签、支付查询和降级导出需要银行/BBIP 的具体协议后再实现；当前前端没有这些接口契约。
- SQL 已建事务 outbox 表，SofaMQ/Redis 尚未启用。部署时按 BBIP/SofaMQ 版本、消息主题和重试策略补充 publisher/consumer。

## 当前边界

这是可运行的后端项目骨架，完整覆盖当前前端 HTTP 契约与核心单据/审批持久化。外部身份认证、OCR、U9、银行、对象存储和消息队列没有臆造第三方协议；这些模块以适配器为边界，接入环境参数和接口文档后才能在目标环境中启用。
