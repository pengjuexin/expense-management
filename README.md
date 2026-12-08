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
sql/seed-config-defaults.sql
sql/seed-ledger-subjects.sql
sql/seed-local.sql
```

标准组织、表单和流程默认值由 `seed-config-defaults.sql` 写入数据库；`seed-ledger-subjects.sql` 根据费用科目辅助核算规则表第二个工作表写入科目编码、名称、可用辅助核算、余额方向和科目属性；人员、角色、租房和单据演示数据由 `seed-local.sql` 写入数据库。已有三列版科目表的数据库需先执行一次 `sql/upgrade-ledger-subjects-five-fields.sql`。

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
