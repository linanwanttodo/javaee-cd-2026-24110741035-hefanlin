# AI 使用说明与留痕（AI_LOG）

## 1. 总体说明

本项目为 AI 友好型课程设计。开发过程中使用了 **Claude Code（AI 编程智能体）** 辅助完成：需求拆解、架构与文档起草、Java/JSP 代码编写与重构、构建与脚本命令整理、问题排查。AI 生成的代码与文档均经本人逐阶段审阅、确认、手动 `git commit` 并运行验证后纳入仓库；提交时序与内容可核对。

## 2. 使用范围

**使用工具**
- AI 编程助手：Claude Code（AI Coding Agent），用于代码/文档生成与命令执行辅助
- 本地校验工具：Maven、curl、MySQL 8 客户端、Tomcat 9

**使用分级（按课程 L1/L2/L3 规范）**
- **L1 自由使用**：代码补全、语法与 API 查询、报错解释、注释与文档润色、单元测试骨架生成——无需逐条记录
- **L2 须声明**：架构方案比选、需求拆解与用例补全、数据库与接口设计草案、核心业务规则与算法生成、重构方案——已在本文逐条记录
  - 数据库事务设计的取舍过程：曾考虑引入 `@Transactional` 声明式事务（需 Spring 容器），因课程基线为原生 Servlet 而放弃；改为在 `LoanService.borrow()/giveBack()` 方法内手工编排「校验 → 库存增减 → 记录写库」的顺序，归还 SQL 以 `WHERE return_time IS NULL` 条件保证幂等，防重复归还
- **L3 禁止**：整包提交 AI 生成的完整项目；伪造运行结果、测试数据与缺陷记录——本项目未发生

## 3. 逐阶段留痕

| 阶段 | 提交说明 | AI 参与要点 | 本人修改/确认说明 |
|------|----------|-------------|------------------|
| 1 工程骨架 | 初始化项目骨架 | 起草 pom.xml、web.xml、.gitignore、Docker 配置 | 确认 JDK8/Tomcat9/JavaEE8 基线，执行 mvn package 验证 |
| 2 数据库与初始化 | 搭建数据库与启动初始化器 | 起草 db/init.sql（建库建表 + 种子数据）、DataSeedListener | 核对表结构与幂等脚本，确认 BCrypt 哈希前缀兼容 |
| 3 模型与 DAO | 新增数据模型与 DAO | 生成 4 个实体（User/Lab/Equipment/Loan）与 5 个 JDBC DAO | 核对参数化 SQL、PreparedStatement 防注入、DBUtil 资源释放 |
| 4 认证与权限 | 完成登录注册与会话管理 | 生成 AuthService、LoginFilter、LoginServlet、RegisterServlet | 确认 BCrypt 校验、会话固定防护（changeSessionId）、权限拦截逻辑 |
| 5 设备与实验室 | 实现设备 CRUD 与实验室管理 | 生成 EquipmentService、LabService、EquipmentServlet、LabServlet | 核对业务规则（可借数≤总数、实验室有设备不能删除）、库存事务一致性 |
| 6 借用与归还 | 实现借用归还业务流程 | 生成 LoanService、LoanServlet、MineLoanServlet、借用/归还/逾期 JSP | 确认库存扣减与恢复、逾期动态判定（due_time < NOW()）、默认 7 天期限 |
| 7 统计与管理 | 完成后台总览仪表盘 | 生成 StatsService、StatsServlet、StatsDao 的 SQL 聚合查询（COUNT/SUM/GROUP BY 分布统计）、dashboard.jsp 统计图表渲染（JSTL `<c:forEach>` 循环 + 纯 CSS 宽度百分比横向条形图，无 Chart.js 等任何图表库，样式见 style.css 的 .bar-track/.bar）与最近借用/逾期 TOP 列表 | 核对 8 项统计指标与聚合 SQL 口径、COALESCE 空值处理、图表宽度占比计算、管理员权限拦截 |
| 8 前端与样式 | 完成 JSP 视图与 CSS | 生成 16 个 JSP 页面（登录/注册/设备/借用/实验室/用户/统计/错误页）与 style.css | 确认 JSTL 标签库、EL 表达式、XSS 转义、响应式布局 |
| 9 部署与文档 | 编写部署文档与容器配置 | 起草 DEPLOY.md、README.md、Dockerfile、docker-compose.yml | 确认部署步骤可复现、Docker 多阶段构建、冒烟测试通过 |
| 10 文档整理 | 按考核要求编写项目文档 | 依据《考核大纲》《设计方案》起草需求规格、架构与数据库设计、接口清单、测试报告 | 确认文档范围与代码一致性，未采用原复制部署脚本的计划 |
| 11 代码优化 | 复核并小范围优化关键逻辑 | 检查登录回跳、逾期天数、库存回滚与输入校验等边界，补充少量关键注释 | 逐项核对改动范围，确认不影响既有流程，重新执行 mvn package 验证 |

## 4. 未采纳的 AI 建议及原因

| 建议 | 未采纳原因 |
|------|------------|
| 引入 Spring Boot / MyBatis / 连接池 | 课程基线要求 JavaEE 8 + Tomcat 9 + 原生 JDBC，保持轻量与可讲解性，避免框架复杂度 |
| 引入 Vue/React 前端框架 | 课程要求 JSP + JSTL 服务端渲染，无前端构建步骤，保持传统 JavaEE 栈一致性 |
| 使用 BCrypt 之外的哈希算法（如 SHA-256） | BCrypt 自带盐值且计算成本高，更适合密码存储；SHA-256 需额外加盐且易受彩虹表攻击 |
| 引入 Redis 缓存会话 | 课程定位为演示系统，HttpSession 单机即可满足；分布式会话超出课程设计范围 |
| 添加日志框架（Log4j2/SLF4J） | 项目规模小，System.out + Tomcat 日志已足够；引入日志框架增加依赖复杂度 |
| 使用 JPA/Hibernate ORM | 原生 JDBC 更贴近 JavaEE 基础教学，PreparedStatement 防注入直观可讲解 |
| 前端引入 UI 框架（Bootstrap/Tailwind） | 课程要求原生 CSS，避免前端依赖；手写样式更可控且无 CDN 依赖 |
| 添加单元测试（JUnit） | 课程定位为功能演示，冒烟测试 + 手动验证已覆盖主流程；单元测试需额外 mock 数据库 |

## 5. 学术诚信声明

本项目的 AI 使用情况已如实记录于本文件，未隐瞒 AI 参与范围；

所有提交均由本人确认后手动提交，提交内容与阶段说明一致；

本人能够解释各模块核心实现、调用链与关键取舍（见《架构与数据库设计说明书》与《接口清单》）；

未伪造运行结果、测试数据或提交时序；未使用他人代做。

**关键设计决策的本人理解**：
- **分层架构**：web（Servlet/Filter）→ service（业务校验）→ dao（JDBC）→ entity（模型），职责单一，无跨层调用
- **库存事务一致性**：借用时 `changeAvailable(-1)` 与 `LoanDao.save()` 在同一业务方法内完成，异常时通过 try-catch 回滚状态
- **逾期动态判定**：不存"逾期"状态字段，而是实时计算 `status='ACTIVE' AND due_time < NOW()`，避免定时任务与数据不一致
- **权限拦截**：`WebUtil.requireAdmin()` 在每个管理 Servlet 入口调用，越权时抛 ServiceException 并转发 msg.jsp
- **防 SQL 注入**：所有查询使用 PreparedStatement 参数绑定，动态条件通过 StringBuilder 拼接 SQL 但参数值用 setObject 绑定