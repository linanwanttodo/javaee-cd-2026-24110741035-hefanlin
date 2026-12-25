# 校园实验室设备借用系统（Lab Equipment Borrowing System）

基于 **JavaEE 8（`javax.*`）+ Tomcat 9 + JSP/JSTL + 原生 JDBC + MySQL 8** 的校园实验室设备借用管理平台，覆盖**设备 / 借用 / 归还 / 逾期提醒**四大核心功能，支持学生与管理员两种角色。

> 课程设计仓库：`javaee-cd-2026-24110741035-hefanlin`（学号 24110741035 / 何凡林）。
> 技术基线纪律：本项目固定使用 JavaEE 8（`javax.servlet.*`）、Tomcat 9、JDK 8/11、Maven 3.8+、MySQL 8；**不引入** Jakarta EE 9+ / Tomcat 10+，仓库中不出现 `jakarta.*` 包名。

---

## 一、功能概览

| 能力 | 说明 |
|---|---|
| 注册 / 登录 | 注册默认学生角色；BCrypt 校验 + 会话固定防护（`changeSessionId`）；注销 `session.invalidate()` |
| 设备管理 | 公开列表（按实验室 / 类别 / 状态 / 关键字搜索）、详情页；管理员增删改与库存维护 |
| 借用 | 校验可用量与库存 → 扣减库存 → 生成借用记录（默认 7 天期限） |
| 归还 | 本人或管理员可归还 → 恢复库存；超期按应还时间动态计入逾期天数 |
| 逾期提醒 | 「借用中且已过应还」由逾期页实时动态判定；管理员可代归还；用户表存联系方式用于提醒 |
| 后台管理 | 总览仪表盘（统计卡片、类别 / 实验室分布、最近借用、逾期 TOP）、实验室管理、用户管理 |
| 零手工初始化 | 首次启动自动建库建表并灌入演示数据（`DataSeedListener` + `createDatabaseIfNotExist`） |

主要页面：登录 / 注册、设备列表与详情、我的借用、逾期提醒、管理总览、实验室管理、用户管理。

---

## 二、技术栈

- **JDK 8 或 11**（`maven.compiler` 按 1.8 编译，Tomcat 9 可直接运行）
- **Apache Tomcat 9.x**（Java EE 8 / `javax.servlet` 4.0，禁止 Tomcat 10/11）
- **原生 Servlet + JSP/JSTL 1.2**（`c:forEach` / `c:if` / `fmt:formatDate` 服务端渲染，无前端框架）
- **原生 JDBC + `PreparedStatement`**（无 ORM / 无连接池）：全部 5 个 DAO 的查询与更新均使用参数绑定（`setString/setLong/setObject`），动态筛选条件仅拼接 SQL 骨架、参数值一律占位符传入，无字符串拼接注入点
- **MySQL 8**（`utf8mb4`，库名 `lab_equipment`）
- **jBCrypt 0.4**（密码哈希存储，不落明文）
- 部署：war 包手动部署 / IDEA / **Docker Compose 一键**（MySQL 8 + Tomcat 9）

---

## 三、快速开始

### 0. 准备

需要 JDK 8 或 11、Maven 3.8+、MySQL 8（本地已启动）、Tomcat 9.x。

### 1. 初始化数据库

方式 A（推荐）：手工执行初始化脚本，可重复执行（建库建表均 `IF NOT EXISTS`，种子数据防重复）：

```bash
mysql -u root -p < db/init.sql
```

方式 B：什么都不执行。应用首次启动由 `DataSeedListener` 自动建表并写入演示数据（建库由 JDBC URL 中 `createDatabaseIfNotExist=true` 完成）。

### 2. 配置数据库连接

编辑 `src/main/resources/jdbc.properties`（默认 root/123456，按本机修改；改完需重新打包）：

```properties
jdbc.url=jdbc:mysql://localhost:3306/lab_equipment?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true&createDatabaseIfNotExist=true
jdbc.user=root
jdbc.password=你的密码
```

### 3. 打包

```bash
mvn package
```

产物：`target/demo.war`。

### 4. 部署

**方式 A：手动部署到 Tomcat 9**

```bash
cp target/demo.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh      # Windows: startup.bat
```

访问 `http://localhost:8080/demo`（上下文路径是 war 包名 `/demo`）。

**方式 B：IDEA**

1. `Run → Edit Configurations → + → Tomcat Server → Local`，选择本机 Tomcat 9；
2. `Deployment` 添加 `Artifact: demo:war exploded`；
3. 启动后访问 `http://localhost:8080/demo`。

**方式 C：Docker 一键**

```bash
docker compose up -d    # 同时启动 MySQL8 与 Tomcat9，首次启动自动建库建表
# 浏览器打开 http://localhost:8080/demo

docker compose down     # 停止并移除容器（数据卷保留，下次 up 数据还在）
```

### 5. 登录账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 学生 | `student` | `123456` |

### 6. 部署验证

| 验证项 | 命令 / URL | 预期结果 |
|---|---|---|
| 设备列表（公开） | `http://localhost:8080/demo/equipment` | 200，出现设备表格 |
| 未登录拦截 | `http://localhost:8080/demo/loans/mine` | 302 → `/demo/login` |
| 管理员登录 | `admin` / `admin123` | 302 → `/demo/equipment` |
| 逾期提醒 | `http://localhost:8080/demo/loans?scope=overdue` | 200，含演示逾期记录 |

故障排查（Tomcat 版本错配、端口冲突、中文乱码、BCrypt 哈希前缀等）见 **[DEPLOY.md](DEPLOY.md)** 第 8 节。

---

## 四、目录结构

```
.
├─ pom.xml                        # war 打包，JavaEE8 基线（javax.* / JDK 1.8）
├─ db/init.sql                    # 建库建表 + 演示数据（可重复执行）
├─ AI_LOG.md                     # AI 协作留痕（工具、逐阶段、未采纳建议、诚信声明）
├─ docs/                        # 需求/架构/接口/测试文档 + 答辩PPT
├─ Dockerfile                     # 应用镜像（Tomcat 9 + war）
├─ docker-compose.yml             # MySQL8 + Tomcat9 一键启动
├─ DEPLOY.md                     # 从零部署文档（含故障排查）
├─ src/main/java/com/barezen/lab/
│  ├─ util/DBUtil.java            # 数据库工具（连接获取 / 资源释放）
│  ├─ entity/                    # User / Lab / Equipment / Loan
│  ├─ dao/                       # JDBC DAO（PreparedStatement）
│  ├─ service/                   # 业务校验（登录 / 设备 / 借用 / 实验室 / 统计）
│  ├─ web/filter/                # EncodingFilter / LoginFilter
│  ├─ web/servlet/               # 登录注册注销 / 设备 / 实验室 / 借用 / 用户 / 统计
│  ├─ config/DataSeedListener.java  # 启动自动建表 + 种子数据
│  └─ exception/ServiceException.java
├─ src/main/resources/
│  └─ jdbc.properties              # 数据库连接配置（本机密码，勿提交真实密钥）
└─ src/main/webapp/
   ├─ WEB-INF/web.xml             # 过滤器链、welcome-file、错误页
   ├─ WEB-INF/views/             # JSP + JSTL 视图（auth / equipment / lab / loan / user / stats / error）
   └─ css/style.css               # 全站样式
```

包结构即分层：`web`（Servlet/Filter）→ `service`（业务校验）→ `dao`（JDBC）→ `entity`（模型），`config` 为启动初始化，`exception` 为统一业务异常。

---

## 五、项目文档

| 文档 | 内容 |
|---|---|
| [需求规格说明书](docs/需求规格说明书.docx) | 系统边界、角色权限、功能需求与验收标准、异常流程、非功能需求 |
| [架构与数据库设计说明书](docs/架构与数据库设计说明书.docx) | 分层与模块、核心链路、技术选型依据（ADR）、E-R 与表结构、安全设计 |
| [接口清单](docs/接口清单.docx) | 全部 Servlet 路径、参数、返回与错误处理 |
| [测试报告](docs/测试报告.docx) | 构建验证、启动冒烟、功能与异常用例、未覆盖路径与风险 |
| [AI_LOG](AI_LOG.md) | AI 工具使用范围、逐阶段留痕、未采纳建议与学术诚信说明 |
| [答辩PPT](docs/答辩PPT.pptx) | 答辩陈述与系统演示走查（10 页，含系统截图） |

---

## 六、AI 工具使用声明

本项目为 AI 友好型课程设计。开发过程中使用 **Claude Code（AI 编程智能体）** 辅助完成需求拆解、架构与文档起草、Java/JSP 代码编写与重构、构建与排查命令整理；所有 AI 产出均经本人逐阶段审阅、确认并手动 `git commit`、运行验证后纳入仓库。

- 使用分级：代码补全、报错解释、文档润色属 L1 自由使用；架构比选、需求拆解、数据库与接口设计草案、核心业务规则生成属 L2，已在 [AI_LOG.md](AI_LOG.md) 逐条留痕。
- 本人能够解释各模块核心实现、调用链与关键取舍（见《架构与数据库设计说明书》与《接口清单》）；未隐瞒 AI 参与范围，未使用他人代做。
- 详细逐阶段记录、未采纳建议及原因、学术诚信声明见 **[AI_LOG.md](AI_LOG.md)**。

---

## 七、安全说明

- 密码以 **BCrypt 哈希**存储，数据库不出现明文；演示账号密码为课程演示用弱口令，不要用于真实系统。
- 所有 SQL 走 `PreparedStatement` 参数绑定，无字符串拼接注入点。
- `LoginFilter` 拦截未登录访问；管理页面按角色校验，越权访问重定向回登录页。
- 会话固定防护：登录成功后更换 `sessionId`；注销时 `session.invalidate()`。
- `jdbc.properties` 含本机数据库密码，提交前确认 `git status` 中没有真实密钥或本地绝对路径。
- 已知不足：无 CSRF Token、无操作审计日志、无自动化单元测试——为课程演示范围的简化取舍。