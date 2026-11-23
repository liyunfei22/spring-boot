# shop — 单体电商下单 · 现代 Spring Boot Web 工程实战

> 一个**刻意做成单体**的学习项目：不碰微服务/分布式事务，专注把「一个 Spring Boot Web 工程该有的规范」全部亲手做一遍。
> 微服务那套已在同机的 [`java_admin`](../java_admin) 里练过，本项目与之互补、端口与库全部错开。

## 技术栈

| 领域 | 选型 |
|---|---|
| 语言 / 构建 | JDK 21（mise 管理）· Maven 3.9.16（项目自带 wrapper） |
| 框架 | Spring Boot **3.5.16** · Web MVC · Validation · AOP |
| 数据 | MySQL 8.4 · MyBatis-Plus 3.5.18 · Flyway（版本化建表） |
| 缓存 | Redis 7.4 · Lettuce 连接池 · Spring Cache |
| 安全（M2） | Spring Security 6 · JWT 双 token（HS256）· 角色→权限码静态映射 |
| 文档 | springdoc-openapi 2.10.1（Swagger UI） |
| 可观测 | Actuator · Micrometer + Prometheus · traceId(MDC) · 结构化日志 |
| 测试 | JUnit 5 · Mockito · @WebMvcTest 切片 · Testcontainers（MySQL/Redis） |
| 交付（M6） | 多阶段 Dockerfile · docker compose 一键起 |
| 明确不引入 | Nacos / Gateway / OpenFeign / MQ / Seata / Sentinel / 配置中心 |

## 端口与资源（与本机其它项目错开）

| 资源 | 本项目 | 已被占用 |
|---|---|---|
| 应用（业务） | **8090** | 8080 java-pro、8081~8086/8089 java_admin |
| 应用（管理端点） | **8091** | — |
| MySQL | **3308** | 3306 java-pro、3307 java_admin |
| Redis | **6381** | 6379 java-pro、6380 java_admin |
| 数据库 | `shop_db` / `shop_test` | sys_db、order_db、product_db… |

## 快速开始

基础设施（MySQL 8.4 + Redis 7.4）由 `docker-compose.yml` 提供，应用仍在本机跑（JDK 21 + Maven wrapper）。

```bash
# 0) 前置：Docker Desktop 已启动（必须在 GUI 里点开，命令行 open -a Docker 可能拉不起引擎）
open -a Docker

# 1) 拉起基础设施（首次会拉镜像 + 执行 docker/mysql/init/01-init.sql 建库）
docker compose up -d

# 2) 等到两个服务都是 healthy（mysql 首次初始化约 20~40s）
docker compose ps

# 3) 启动应用（Flyway 会自动建表 + 灌种子数据）
./mvnw spring-boot:run

# 4) 验收
#   Swagger UI : http://localhost:8090/swagger-ui.html
#   冒烟探针   : http://localhost:8090/api/v1/ping   （一次请求验证 MySQL + Flyway + Redis）
#   健康检查   : http://localhost:8091/actuator/health
#   指标       : http://localhost:8091/actuator/prometheus

# 跑测试
./mvnw test

# 其它基础设施操作
docker compose ps                # 查看容器状态与健康度
docker compose logs -f mysql     # 看数据库日志（等 "ready for connections"）
docker compose down              # 停止（保留数据卷）
docker compose down -v           # 停止并删数据卷（下次启动重新 Flyway 建表）
```

端口预检（compose 起不来时先看是不是被本机残留实例占了）：

```bash
lsof -nP -iTCP:3308 -sTCP:LISTEN
lsof -nP -iTCP:6381 -sTCP:LISTEN
```

### 连接信息

数据库：`localhost:3308`，`root / root123456`，库 `shop_db`（测试库 `shop_test`）。
Redis：`localhost:6381`，无密码，db0。

> 建表不归 compose 管：`docker/mysql/init/01-init.sql` 只建库，13 张业务表由应用启动时的 **Flyway** 建。
> 所以「容器起来了但库里没表」是正常的——把应用跑起来即可。

## 目录结构

```
spring-boot/
├── pom.xml                      # 单模块；只放当前里程碑需要的依赖，逐阶段增补
├── docker-compose.yml           # mysql:8.4(3308) + redis:7.4(6381)
├── docker/mysql/init/01-init.sql# 只建库；建表交给 Flyway
├── docs/architecture.md         # 版本矩阵、表设计、并发与一致性方案、坑清单
└── src
    ├── main
    │   ├── java/com/liyf/shop
    │   │   ├── ShopApplication.java
    │   │   ├── common/          # R / 错误码 / 异常 / BaseEntity …（M1 起填充）
    │   │   ├── config/          # MyBatis-Plus / Redis / Security / OpenAPI …
    │   │   ├── security/        # JWT 与鉴权（M2）
    │   │   ├── user|product|cart|order|payment|notification/   # 业务模块，模块内再分层
    │   │   ├── event/           # 事务事件与监听器（M4）
    │   │   ├── job/             # 定时任务（M5）
    │   │   └── infra/storage/   # 文件存储抽象（M2）
    │   └── resources
    │       ├── application.yml           # 公共配置
    │       ├── application-local.yml     # 本机：3308 / 6381
    │       ├── application-docker.yml    # 容器内：mysql / redis
    │       ├── db/migration/V*.sql       # Flyway 迁移脚本（只能往前加，不改历史）
    │       └── mapper/**/*.xml           # 复杂 SQL（联表、对账）
    └── test/java/com/liyf/shop           # 单测 / 切片 / 集成（Testcontainers）
```

## 里程碑

| 阶段 | 内容 | 状态 |
|---|---|---|
| **M0** | 工程骨架 + 基础设施 + Flyway 13 表 + Swagger + 冒烟探针 | ✅ 完成 |
| **M1** | 横切地基：统一响应 R / 错误码 / 全局异常 / BaseEntity + 自动填充 / traceId / 日志 / AppProperties / MapStruct | ⬜ |
| **M2** | 注册登录 / JWT 双 token / Redis 黑名单 + refresh 轮换 / 登录失败锁定 / 权限码 + `@PreAuthorize` / 头像上传 | ⬜ |
| **M3** | 分类树 / 商品分页查询 / 详情缓存（Cache-Aside + 延迟双删 + 空值缓存）/ ADMIN 商品 CRUD / 库存调整 / CSV 导出 | ⬜ |
| **M4** | 购物车 / 结算预览 / 幂等下单（原子锁库存 + 快照 + 状态机 + 事务事件 + 异步通知）/ mock 支付 / 发货收货 | ⬜ |
| **M5** | 超时关单 job / 库存对账 job / 业务指标 / Actuator 独立端口 / 优雅停机 | ⬜ |
| **M6** | 三层测试补全 + JaCoCo / 多阶段 Dockerfile / compose.app 一键起 / 文档收尾 | ⬜ |

每个里程碑的验收标准见 [`docs/architecture.md`](docs/architecture.md)。

## M0 验收清单（已全部通过）

- [x] 基础设施就绪：`docker compose up -d`，两个服务 `healthy`，3308/6381 可连
- [x] 应用启动成功，日志里能看到 Flyway `Migrating schema shop_db to version "1 - init"` / `"2 - seed"` → `Successfully applied 2 migrations`
- [x] `curl localhost:8090/api/v1/ping` 返回 `status: UP`，`tableCount: 14`（13 张业务表 + `flyway_schema_history`）、`productCount: 8`、Redis 读写回环成功
- [x] `http://localhost:8090/swagger-ui.html` → 302 到 `/swagger-ui/index.html`（200），能看到「00-健康探针」分组
- [x] `curl localhost:8091/actuator/health` 返回 `{"status":"UP"}`，components 里含 `db`(MySQL 8.4) 与 `redis`(7.4)
- [x] `curl localhost:8091/actuator/prometheus` 有指标，且包含 `http_server_requests_seconds_count{uri="/api/v1/ping"}`
- [x] `./mvnw test` 全绿（SmokeTest 4 项）
- [x] `SELECT * FROM shop_db.flyway_schema_history` → 2 行，`success=1`

启动耗时参考：**1.8s**（M1 之后会逐步变长，可以留意每个里程碑增加了多少）。

## 常见坑（踩过的都记在这里）

| 现象 | 原因 / 解法 |
|---|---|
| `docker: command not found` | Docker Desktop 的 CLI 没进 PATH；用 `/Applications/Docker.app/Contents/Resources/bin/docker`，或在 Docker Desktop 设置里勾选 "Install CLI tools in system PATH"。 |
| `Cannot connect to the Docker daemon` | Docker Desktop 必须在 GUI 里启动过（首次启动要接受条款）。`open -a Docker`、`open -b com.docker.docker`、`docker desktop start` 在无 GUI 的会话里都拉不起引擎（backend 日志反复 `context done` 自杀）→ 手点图标，等鲸鱼图标停止闪动再执行 compose。 |
| `error getting credentials - err: exec: "docker-credential-osxkeychain": executable file not found in $PATH` | `~/.docker/config.json` 里写了 `"credsStore": "osxkeychain"`，但该 helper 在 PATH 上只有断链（卸了 OrbStack 后 `/usr/local/bin/docker-credential-osxkeychain` 指向不存在的路径）。修法二选一：`sudo ln -sf /Applications/Docker.app/Contents/Resources/bin/docker-credential-osxkeychain /usr/local/bin/docker-credential-osxkeychain`，或把 config.json 里的 `credsStore` 行删掉（拉公共镜像不需要凭证）。 |
| `Bind for 0.0.0.0:3308 failed: port is already allocated` | 3308/6381 被本机残留进程占用（历史上曾用 brew 起过一套实例）。`lsof -nP -iTCP:3308 -sTCP:LISTEN` 拿到 PID 后 `kill <pid>`，再 `docker compose up -d`。 |
| mysql 容器一直 `health: starting` / 连不上 | 首次初始化数据卷需 20~40s，`docker compose logs mysql` 看到 `ready for connections` 才算就绪；`start_period: 30s` 内的失败不计入 retries。 |
| Flyway `Unsupported Database: MySQL` | 少了 `flyway-mysql` 依赖。 |
| 时间差 8 小时 | MySQL 容器没设 `--default-time-zone=+08:00`，或 JDBC URL 缺 `serverTimezone=Asia/Shanghai`。 |
| `mvn` 卡在 `Downloading ...maven-metadata.xml` | 本机 `~/.m2/settings.xml` 的镜像指向公司内网 Nexus，首次解析插件前缀要拉一堆大 metadata，属正常慢；等它跑完或用 `-o` 离线。 |
| 端口被占 `APPLICATION FAILED TO START` | 见上面端口表，本项目固定 8090/8091/3308/6381。 |
