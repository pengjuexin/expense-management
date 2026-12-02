---
name: finance-module-bank-style-refactor
overview: 按银行开发规范改造 finance 示范模块：新增 Action 基类，FinanceController 改为继承基类并使用 @Autowired 字段注入，FinanceService 与 AttachmentService 拆分为接口+实现类，保持 process 层与 dao 层不动，编译验证通过。
todos:
  - id: create-base-action
    content: 新建 action/BaseAction 基类，含 @Autowired ActorProvider 与 current(request) 辅助方法
    status: completed
  - id: refactor-finance-controller
    content: 改造 FinanceController：继承 BaseAction，改用 @Autowired 字段注入
    status: completed
    dependencies:
      - create-base-action
  - id: extract-finance-service-interface
    content: 拆分 FinanceService 为接口 + FinanceServiceImpl，@Service 移至实现类
    status: completed
  - id: extract-attachment-service-interface
    content: 拆分 AttachmentService 为接口 + AttachmentServiceImpl，Download record 随接口保留
    status: completed
  - id: verify-compile-references
    content: 使用 [SubAgent:code-explorer] 核查全部引用无遗漏，执行 gradlew.bat compileJava 验证编译通过
    status: completed
    dependencies:
      - refactor-finance-controller
      - extract-finance-service-interface
      - extract-attachment-service-interface
---

## 用户需求
按银行级开发规范对后端进行结构改造，用户明确列出三个改造点：
1. action 层继承统一的 action 基类——**行内提供的是抽象 action 类，业务 action 应实现/继承它；但行内抽象类暂不可得，本次示范不加继承关系**，等拿到行内抽象类后再补
2. action 类通过 `@Autowired` 字段注入依赖（替换现有构造器注入）
3. service 层拆分为接口类 + 实现类（XxxService + XxxServiceImpl），service 实现类调用 dao 层 Mapper 对象

## 澄清确认的边界
- **本次不加继承**：`FinanceController` 不继承任何本地基类，也不新建占位抽象类；仅做 @Autowired 字段注入改造。后续拿到行内抽象 action 类后，只需将类声明改为 `extends 行内抽象类` 并按其 API 调整身份获取方式
- **保留 process 层**：不做三层合并，process 层逻辑与构造器注入保持现状
- **保留 dao 包名**：不重命名为 mapper
- **示范范围**：finance 模块（lease 无自有 Service、system 无业务 Service，无法完整示范第 3 点），确认后再推广到其他模块
- 保持 HTTP 路径、请求/响应结构（ApiEnvelope）、事务语义、组织隔离行为完全兼容

## 功能内容
finance 模块改造后呈现银行规范风格：`FinanceController` 依赖以 `@Autowired` 字段注入；`FinanceService`、`AttachmentService` 拆分为接口与实现类；编译通过且对外行为不变。

## 技术栈
- Java 17 + Spring Boot 3.5.16 + MyBatis 3.0.4 + Gradle（现有栈，不引入新依赖）

## 实施方案
### 总体思路
采用"最小侵入示范"策略：仅动 finance 模块的 action 层与 service 层结构，不新建基类、不加继承，process 层与 dao 层零改动。`FinanceService`/`AttachmentService` 拆接口后，process 层（FinanceProcess、ApprovalProcess、DocumentProcess）注入的字段类型名仍为 `FinanceService`/`AttachmentService`（接口），调用方代码无需修改即可按类型注入到 Impl。

### 关键设计决策
1. **不加继承**：本次 `FinanceController` 仅将构造器注入改为 `@Autowired` 字段注入（`FinanceProcess`、`ActorProvider` 两个字段均保留）。迁移行内抽象 action 类时，仅需改类声明与身份获取调用，无本地抽象需要清理。
2. **接口拆分规则**：`FinanceService` 现有公开方法全部上提为接口方法签名；原类更名为 `FinanceServiceImpl` 并 `implements FinanceService`，`@Service` 注解移至 Impl。`AttachmentService` 同理，其中嵌套 record `Download` 被 FinanceController 引用（`AttachmentService.Download`），随接口保留在接口内定义。
3. **不改动的部分**：`FinanceProcess`、`FinanceMapper`（dao 包）、XML、`application.yml`、`ApiEnvelope` 全部不动。
4. **性能与兼容**：纯结构调整，无运行时行为变化；接口注入由 Spring 单实现自动绑定，无循环依赖风险（依赖方向不变）。

## 目录结构
```
backend/src/main/java/com/crown/expense/
├── action/
│   └── finance/
│       └── FinanceController.java           # [MODIFY] 删除构造器，改用 @Autowired 字段注入 FinanceProcess 与 ActorProvider；不加继承
└── service/finance/
    ├── FinanceService.java                  # [MODIFY] 由具体类改为接口：方法签名 + Javadoc
    ├── FinanceServiceImpl.java              # [NEW] 原实现整体迁入，@Service 注解，implements FinanceService
    ├── AttachmentService.java               # [MODIFY] 由具体类改为接口：方法签名 + Download record
    └── AttachmentServiceImpl.java           # [NEW] 原实现整体迁入，@Service 注解，implements AttachmentService
```

## 实施要点
- Controller 改造后逐字段核对：`process` 与 `actors` 字段加 `@Autowired`，删除构造器，全部 7 个端点保持路径与参数不变，`actors.current(request)` 调用方式不变
- 接口方法加与原实现一致的中文 Javadoc，实现类保留原逻辑零修改
- 验证：Windows 下执行 `gradlew.bat compileJava` 编译通过；grep 确认无残留对旧构造器的引用