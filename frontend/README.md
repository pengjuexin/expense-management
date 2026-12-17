# 费控管理前端

React 18、Dva 2、Ant Design 4、Webpack 5。页面由 React 组件渲染，生产和开发环境都通过同源 `/api` 调用后端。

## 开发与构建

首次运行前，在 OceanBase MySQL 模式数据库中依次执行：

```text
../sql/schema-oceanbase-mysql.sql
../sql/insert-all-data.sql
```

先执行 `schema-oceanbase-mysql.sql` 建表，再执行 `insert-all-data.sql` 导入标准配置、账簿科目 Excel 全字段、基础资料和本地演示数据。需要重置时单独执行 `drop-all-tables.sql`，它会删除 `my_app` 中全部表结构及数据。后续所有库表变更均须按类型整合到 `schema-oceanbase-mysql.sql`、`insert-all-data.sql`、`drop-all-tables.sql` 三个脚本中，不再新增独立 migration 脚本（详见项目根目录 README）。前端不内置科目目录 mock 数据。

```bash
npm ci
npm start
npm run build
```

开发服务器默认使用 3000 端口，并将 `/api` 转发到 `http://localhost:8080`。请在 `backend/` 启动本地后端；开发环境通过页面顶部的本地身份选择器切换申请人、审批人和财务身份。可用环境变量 `FEIKONG_BACKEND` 修改 API 代理目标。

生产部署时将 `dist/` 发布到站点根路径。静态服务应将前端路由回落到 `index.html`，并将 `/api/` 转发给后端。生产身份和数据权限由认证网关及后端判断。

## 配置数据读取

配置管理通过后端接口读取和保存目录、表单、流程、模板及科目目录：

- `GET/PUT /api/config/catalog` 与 `GET /api/config/catalog/active`
- `GET /api/config/forms/{formId}/active`、`GET /api/config/forms/{formId}/versions/{versionId}`
- `GET /api/config/flows/{formId}/active`
- `GET/PUT /api/config/templates`
- `GET /api/config/ledger-subjects`（读取账簿科目表，科目名称直接使用 Excel M 列的科目全称）

默认菜单树保存在 `feikong_config_catalog_node`，表单和流程基线保存在 `feikong_config_version` 及对应关系明细表，模板保存在 `feikong_form_template` / `feikong_form_template_field`，账簿科目保存在 `feikong_ledger_subject`。`feikong_config_default` 已废弃；默认配置由 `insert-all-data.sql` 直接写入对应关系表。目录及用户保存的表单、流程、模板修改分别保存在各自配置业务表中。文件夹默认表单按业务类别提供申请内容组件；新增单据读取当前生效版本，历史单据按保存的版本展示。

## 项目位置

- `src/services/api.js` 集中处理 HTTP 请求
- `src/pages/Rules.jsx` 配置管理页面
- 后端 Gradle 项目位于同级 `../backend/`
- 数据库 DDL 和种子脚本位于同级 `../sql/`
