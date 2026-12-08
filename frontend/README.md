# 费控管理前端

React 18、Dva 2、Ant Design 4、Webpack 5。页面由 React 组件渲染，生产和开发环境都通过同源 `/api` 调用后端。

## 开发与构建

首次运行前，在 OceanBase MySQL 模式数据库中依次执行：

```text
../sql/schema-oceanbase-mysql.sql
../sql/seed-config-defaults.sql
../sql/seed-ledger-subjects.sql
../sql/seed-local.sql
```

其中 `seed-config-defaults.sql` 写入标准默认目录、单据和文件夹表单、审批流程、分组模板，以及原型 v09_2 中的组织架构（4 个账套及完整部门编码层级）；`seed-ledger-subjects.sql` 从费用科目辅助核算规则表的第二个工作表导入五个科目字段；`seed-local.sql` 写入本地演示人员、角色、租房和单据等数据。前端不内置科目目录 mock 数据。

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
- `GET /api/config/ledger-subjects`（读取账簿科目表，并返回按编码逐级拼接的科目名称）

标准默认目录、表单、流程和模板保存在 `feikong_config_default`；账簿科目单独保存在 `feikong_ledger_subject`。目录及用户保存的表单、流程、模板修改分别保存在配置业务表中。文件夹默认表单按业务类别提供申请内容组件；新增单据会读取当前生效版本，历史单据按保存的版本展示。

## 项目位置

- `src/services/api.js` 集中处理 HTTP 请求
- `src/pages/Rules.jsx` 配置管理页面
- 后端 Gradle 项目位于同级 `../backend/`
- 数据库 DDL 和种子脚本位于同级 `../sql/`
