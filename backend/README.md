# 费控管理后端

## 后端请求链路与分层约定

```text
前端 HTTP 请求
  → HTTP Channel（Spring MVC 路由、请求追踪拦截器）
  → Action（Controller：解析 HTTP 参数、调用用例、封装响应；依赖以 @Autowired 字段注入）
  → Process（跨服务业务流程、事务边界与步骤编排）
  → Service（业务接口 + impl 实现：单一业务域规则）
  → DAO / MyBatis Mapper（持久化接口）
  → src/main/resources/mapper/*Mapper.xml（全部 SQL）
  → MySQL / OceanBase
```

外部 HTTP、消息及文件服务通过独立 Gateway/Adapter 接入，不在 Controller 或 SQL Mapper 中直接调用。请求追踪拦截器在 HTTP 入口生成 `X-Request-Id` 并写入 MDC；身份由 `ActorProvider` 从已认证 Principal 或本地开发身份解析。代码目录按层拆开，业务域作为层目录下的子目录：

```text
src/main/java/com/crown/expense/
├── action/       # HTTP Action：各业务 Controller（@Autowired 字段注入）
├── process/      # 用例流程、跨 Service 编排和事务边界
├── service/      # 业务接口（XxxService）
│   └── */impl/   # 各域实现类（XxxServiceImpl）
├── dao/          # MyBatis Mapper 接口（DAO）
├── integration/  # U9 等外部系统 Gateway/Adapter
├── web/          # HTTP Channel 配置与拦截器
├── security/     # Actor 身份解析
└── common/       # 通用响应、异常与 JSON 工具
```

依赖方向为 Action → Process → Service → DAO。注入规范：Action 层 Controller 统一使用 `@Autowired` 字段注入，不写构造器注入；Service 层必须接口与实现分离——接口位于 `service/{domain}/XxxService.java`，实现位于 `service/{domain}/impl/XxxServiceImpl.java`（`@Service`/`@Repository` 注解在实现类上），实现类通过 Mapper 访问数据，调用方仅依赖接口。`dao` 目录下的 `*Mapper.java` 接口就是 DAO 层，`resources/mapper/*Mapper.xml` 是对应的 SQL 映射文件；两者共同组成 MyBatis 持久化层。Mapper 接口不承载业务规则，XML 不承载流程编排。新增或迁移 SQL 必须写入对应 Mapper XML，Java 中不得拼接或内嵌 SQL。

例如，提交单据的实际调用链为：

```text
POST /api/documents/{type}/{id}/submit
  → RequestTraceInterceptor
  → DocumentController.submit（Action）
  → DocumentProcess.submit（事务流程）
      → DocumentService.submit（接口）→ DocumentServiceImpl → DocumentMapper → DocumentMapper.xml
      → FinanceService.claimInvoices（接口）→ FinanceServiceImpl → FinanceMapper → FinanceMapper.xml
      → ApprovalProcess.start → ApprovalMapper → ApprovalMapper.xml
```

其他 HTTP 路由由对应的 Controller 进入同业务域 Process，再调用 Service；Service 通过 Mapper 访问数据库。`ResourceController` 的部门树/角色成员等多记录操作和 `LeaseController` 的续租/发票处理也由 Process 负责编排。

迁移期间按业务域逐步移动，HTTP 路径、请求/响应结构、事务语义和组织隔离行为保持兼容；每个域完成后执行编译和现有接口行为核对。

按当前 React 前端 `src/services/api.js` 提供接口，目标数据库为 OceanBase MySQL 模式。项目使用 Java 17、Gradle、Spring Boot 3.5 和 MyBatis；没有引入 JumpBase/BBIP 私有依赖，身份认证和外部集成通过适配点接入。

## 本地运行

准备 Java 17、Gradle 8.14.3，以及 OceanBase MySQL 租户。先创建并切换到业务库，再使用 OceanBase/MySQL 客户端执行以下建表和种子 SQL：

```text
../sql/schema-oceanbase-mysql.sql
../sql/insert-all-data.sql（标准表单、审批流、分组模板、菜单、账簿科目 Excel 数据、基础资料及本地演示数据）
```

按顺序执行建表脚本和初始化数据脚本。配置关系化表已经合并到 `../sql/schema-oceanbase-mysql.sql`，默认表单、审批流、分组模板、目录版本指针及标准科目数据由 `../sql/insert-all-data.sql` 直接写入各自关系表，后端不在启动时迁移或回填数据。全新数据库执行这两个脚本即可。已有数据库若报 `Unknown column 'subject_level'`，说明账簿科目表结构落后于代码；在目标库执行一次 `../sql/migration-ledger-subject-expand.sql` 后重启后端。该迁移会补齐 Excel 科目字段并同步科目数据，不需要删除或重建数据库。需要重置时单独执行 `../sql/drop-all-tables.sql`；它会删除业务库中的全部表和数据。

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

前端开发服务器已有 `/api` 代理，默认转发到 `http://localhost:8080`。开发和生产界面均从后端读取数据；标准组织架构、人员、租房和单据演示数据由 `../sql/insert-all-data.sql` 提供。本地通过 `http://localhost:3000` 访问时，前端会发送 `X-User-Id` 开发身份头。

## 数据模型

- 四类单据统一写入 `feikong_document`，通过 `document_type`（`REIMBURSEMENT` / `PREAPPROVAL` / `ADVANCE` / `LOAN`）区分；`v_doc_index` 保留为兼容读视图。业务字段拆到 `feikong_document_business`，明细、付款、附件和未映射字段分别写入 `feikong_document_item`、`feikong_payment_detail`、`feikong_document_attachment`、`feikong_document_attribute`；状态、金额、申请人、账套、表单类型和版本仍保留为单据主表可索引字段。前端接口通过 typed 侧表组装 `formData`，并同时返回 `business` 对象和平铺业务字段。
- `feikong_config_catalog_node` 保存业务管理的菜单/表单树及业务开关，`feikong_config_node_preapproval_form` 保存表单允许关联的事前审批类型；目录节点通过 `form_config_id` / `flow_config_id` 指向当前生效版本，继承节点留空并沿父节点解析。
- `feikong_config_version` 是不可变版本头，`config_kind` 为 `form`、`folder-form` 或 `flow`，记录版本号、发布状态和系统默认标记。表单明细拆到 `feikong_form_group`、`feikong_form_field`、`feikong_form_field_option`、`feikong_form_field_column`、`feikong_form_version_setting`；流程明细拆到 `feikong_flow_node`、`feikong_flow_node_role`、`feikong_flow_condition`。版本头不再保存 JSON 快照，设计器接口按关系表组装嵌套 JSON；历史单据按 `form_version_id` 读取原版本。审批实例的实际节点、角色和条件快照保存在 `feikong_approval_instance_step`、`_step_role`、`_condition`。
- `feikong_ledger_subject` 保存《U9会计科目及辅助核算.xlsx》“账簿科目”工作表的 13 列科目数据；科目映射接口保留原有字段并一并返回层级、上级科目、各级名称、备注和科目全称。标准表单、审批流和分组模板不再保存在 JSON 表中，由 `../sql/insert-all-data.sql` 直接写入关系表。
- `feikong_approval_task` 保存当前待办及处理结果，`feikong_approval_log` 保存按时间排列的操作轨迹。支持角色节点、条件节点和会签节点；流程节点角色和实例步骤角色的 `role_key` 统一保存 `feikong_resource_role.role_id`，角色名称只做快照；审批人实时按角色 ID 从 `feikong_resource_role_member` 读取，角色或成员调整统一在角色管理入口完成。
- 基础资料全部拆到独立关系表：`feikong_resource_account_set`、`feikong_resource_department`、`feikong_resource_staff`、`feikong_resource_role`、`feikong_resource_role_member`、`feikong_resource_supplier`、`feikong_resource_managed_project` 和租赁相关表；遗留 `feikong_resource` 表已删除。
- `feikong_invoice_claim` 在提交时登记发票号码，通过 `invoice_detail_id` 引用 `feikong_invoice_detail`，提供单据内重复检查和跨单据重复拦截。
 - `feikong_config_version` 是不可变版本头，`config_kind` 为 `form`、`folder-form` 或 `flow`，仅保存版本元数据，不存 JSON 快照；表单和流程明细分别存放在关系表中，设计器接口按关系表组装嵌套 JSON，历史单据按 `form_version_id` 读取原版本。审批实例的实际节点、角色和条件快照保存在 `feikong_approval_instance_step`、`_step_role`、`_condition`。
 - 默认菜单、表单、流程、模板和账簿科目由 `../sql/insert-all-data.sql` 直接写入各自关系表；`feikong_config_default` 已废弃，后端不读取它，也不执行旧数据迁移。账簿科目接口直接使用 Excel M 列的科目全称作为名称。
 - `feikong_approval_task` 保存当前待办及处理结果，`feikong_approval_log` 保存按时间排列的操作轨迹。流程节点角色和实例步骤角色的 `role_key` 保存 `feikong_resource_role.role_id`，审批人实时按角色 ID 从 `feikong_resource_role_member` 读取。
 - 基础资料保存在独立关系表：`feikong_resource_account_set`、`feikong_resource_department`、`feikong_resource_staff`、`feikong_resource_role`、`feikong_resource_role_member`、`feikong_resource_supplier`、`feikong_resource_managed_project` 和租赁相关表；遗留 `feikong_resource` 表已删除。
 - `feikong_invoice_claim` 在提交时登记发票号码，通过 `invoice_detail_id` 引用 `feikong_invoice_detail`，提供单据内重复检查和跨单据重复拦截。
- `feikong_invoice_detail` 保存发票与申请单的关联、发票要素和查验结果（`PENDING`/`PASSED`/`FAILED`），仅保留查验结果与简短说明，不保存查验接口完整报文。提交审核前必须存在 `PASSED` 结果；发票号码（大写）用于跨单据重复查验/报销判重。
- `feikong_voucher` 将凭证头信息分别保存在字段中，凭证分录保存在 `entries_json`；`feikong_outbox_event` 为后续 SofaMQ/银行/U9 等异步集成预留事务消息表。

## 已覆盖的前端接口

配置管理：数据库标准默认目录、表单、流程、分组模板、账簿科目编码及层级名称查询，以及配置目录激活、表单/流程版本保存、部门人员、角色与角色成员、账套部门树、供应商和项目。

凭证管理：`GET /api/finance/vouchers` 查询凭证，`GET /api/finance/vouchers/preview` 查看分录，`PUT /api/finance/vouchers/{id}` 保存已确认的电汇手续费分录；未确认电汇手续费的凭证不能推送 U9。

组织和人员同步接口为 `POST /api/settings/organization-tree/sync` 与 `POST /api/settings/staff/sync`。本地开发环境从 `feikong_resource_account_set`、`feikong_resource_department`、`feikong_resource_staff` 返回已初始化的组织树和演示人员；接入正式外部数据源还需要上游地址、认证方式及字段协议。

单据与审批：单据列表/创建/修改/删除/详情/提交、事前审批选项、事前审批变更、我的待办/抄送/已办/历史、通过/退回操作、流程记录，以及项目台账查询。

租房和财务：租赁记录查询、续租和回票草稿创建、凭证列表/预览/推送接口、附件上传下载、发票重复校验。

接口统一返回 `{ "success": true, "data": ... }`，错误返回 `{ "success": false, "message": ... }`，与前端 `request()` 的 envelope 解析兼容。

## 外部集成接入点

- `ActorProvider` 读取 Spring `Principal`。`local` profile 才允许使用开发身份头；生产由 JumpBase/BBIP 认证适配器提供 `ActorIdentity`（已验证的用户、姓名和组织），不要从客户端透传组织头，也不要在生产启用 `local` profile。
- `U9VoucherGateway` 当前是明确返回 501 的未配置适配器。接入 BBIP/U9 权限和客户端 UKey 后替换实现，再由凭证服务调用。
- `AisinoInvoiceVerifyGateway` 按爱信诺开放平台对接流程调用**单张**发票查验接口：先按 `userName+taxpayerId+terminalId+signtype+authorizationCode+timestamp` 规则申请 `access_token`，再把内层业务报文按 `encryptCode/zipCode` 加密为 `datagram`，最后按 `interfaceCode+zipCode+encryptCode+access_token+datagram+signtype` 计算 HMacSHA256 外层签名并调用网关；响应 `datagram` 解密后再解析查验结果。批量场景由前端并发调用 `POST /api/finance/invoices/verify-one`，不再提供批量查验接口。
- 发票查验配置：`INVOICE_VERIFY_USER_NAME`、`INVOICE_VERIFY_TAXPAYER_ID`、`INVOICE_VERIFY_AUTHORIZATION_CODE`、`INVOICE_VERIFY_REGISTRATION_CODE` 为令牌和签名必填项；`INVOICE_VERIFY_ENCRYPT_CODE` 支持 `2`（CA 标准加密，需要 CA 动态库）、`3`（CA 通用加密）、`5`（SM2 加密，默认）；`INVOICE_VERIFY_ZIP_CODE` 默认 `2`（GZip）。SM2 通过 `INVOICE_VERIFY_SM2_PUBLIC_KEY`、`INVOICE_VERIFY_SM2_PRIVATE_KEY` 配置十六进制密钥；CA 通过 `INVOICE_VERIFY_CA_SERVER_CERT_PATH`、`INVOICE_VERIFY_CA_CLIENT_PFX_PATH`、`INVOICE_VERIFY_CA_CLIENT_PFX_PASSWORD`、`INVOICE_VERIFY_CA_DLL_PATH` 配置证书、私钥和动态库。网关和令牌地址默认 `https://digi.51fapiao.cn` 下对应路径，可用 `INVOICE_VERIFY_GATEWAY_URL`、`INVOICE_VERIFY_TOKEN_URL` 覆盖。
- CA 加解密厂商 JAR（`aisinoEnc`/`ca.api`）不随项目分发，放入 `backend/libs/` 后由 Gradle 自动加载；未引入时选择加密类型 2/3 会返回明确的 503 配置提示。`local` profile 默认 `INVOICE_VERIFY_MOCK=true`，使用本地模拟查验结果，不调用税局接口；其他环境默认 `false`，未配置凭证时查验接口返回 503。
- 发票 OCR 当前为本地 mock：上传时写入 `feikong_invoice_ocr_task`，由前端轮询 `POST /finance/invoices/ocr-tasks/refresh` 触发查询。后端通过 `next_poll_at` 做任务级节流，并发轮询只有一个请求会真正调用外部识别服务；没有后端定时任务兜底。OCR 识别成功后前端自动逐张调用 `POST /finance/invoices/verify-one` 并回填查验状态；批量上传使用固定并发度并发查验，提交时再次校验并持久化结果。手动填写的发票无需 OCR，可直接查验。
- 凭证预览从 `feikong_voucher` 读取已保存的头字段和 `entries_json`；审批通过后由财务凭证生成器调用 `FinanceService.saveGeneratedVoucher(...)` 保存凭证。
- 附件当前采用本地文件系统，生产应替换为对象存储适配器。银行直联、回调验签、支付查询和降级导出需要银行/BBIP 的具体协议后再实现；当前前端没有这些接口契约。
- SQL 已建事务 outbox 表，SofaMQ/Redis 尚未启用。部署时按 BBIP/SofaMQ 版本、消息主题和重试策略补充 publisher/consumer。

## 当前边界

这是可运行的后端项目骨架，完整覆盖当前前端 HTTP 契约与核心单据/审批持久化。外部身份认证、OCR、U9、银行、对象存储和消息队列没有臆造第三方协议；这些模块以适配器为边界，接入环境参数和接口文档后才能在目标环境中启用。
