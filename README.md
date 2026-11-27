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
| 安全 | Spring Security 6 · JWT 双 token（HS256）· 角色→权限码静态映射 |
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

基础设施有**两条等价路线**，二选一即可。两者的端口(3308/6381)、账号(root/root123456)、库名(shop_db/shop_test) 完全一致，
所以 `application-local.yml` 不需要任何改动，可以随时互换。

### 路线 A：Docker（首选，与生产一致）

```bash
# 0) 前置：Docker Desktop 已启动（必须在 GUI 里点开，命令行 open -a Docker 可能拉不起引擎）
open -a Docker

# 1) 拉起基础设施并等待健康检查通过
./up.sh

# 2) 启动应用（Flyway 会自动建表 + 灌种子数据）
./mvnw spring-boot:run

# 3) 验收
#   Swagger UI : http://localhost:8090/swagger-ui.html
#   冒烟探针   : http://localhost:8090/api/v1/ping   （一次请求验证 MySQL + Flyway + Redis）
#   健康检查   : http://localhost:8091/actuator/health
#   指标       : http://localhost:8091/actuator/prometheus

# 跑测试
./mvnw test

# 其它基础设施操作
./up.sh status   # 查看容器状态
./up.sh down     # 停止（保留数据）
./up.sh clean    # 停止并删数据卷（下次启动重新 Flyway 建表）
```

### 路线 B：本机原生实例（Docker 不可用时的等价替代）

用 brew 已装的 MySQL/Redis 在 **3308 / 6381** 上各起一套**独立实例**（`--no-defaults` + 独立 datadir，
与本机 java-pro 在用的 3306/6379 服务完全隔离），数据落在项目内 `./data/`（已 gitignore）。

```bash
./up-local.sh          # 起 MySQL(3308) + Redis(6381)，首次会自动 initialize + 建库
./mvnw spring-boot:run # 或直接在 IDEA 里 Run ShopApplication

./up-local.sh status   # 查看状态
./up-local.sh down     # 停止（保留数据）
./up-local.sh clean    # 停止并删除 ./data（下次重新初始化 + Flyway 重建表）
```

与路线 A 的唯一差异：MySQL 是本机 brew 的 **9.6**（compose 里是 8.4），启动时 Flyway 会打一条
`Flyway upgrade recommended: MySQL 9.6 is newer than this version of Flyway` 的 **WARN**——不影响使用，
只是说明该版本组合未被官方测试过。M6 做 Testcontainers 时仍会用 8.4 镜像，与生产对齐。

### 连接信息（两条路线相同）

数据库：`localhost:3308`，`root / root123456`，库 `shop_db`（测试库 `shop_test`）。
Redis：`localhost:6381`，无密码，db0。

## 目录结构

```
spring-boot/
├── pom.xml                      # 单模块；只放当前里程碑需要的依赖，逐阶段增补
├── docker-compose.yml           # mysql:8.4(3308) + redis:7.4(6381)
├── up.sh                        # 一键起中间件 + 健康等待 + 端口预检
├── docker/mysql/init/01-init.sql# 只建库；建表交给 Flyway
├── docs/architecture.md         # 版本矩阵、表设计、并发与一致性方案、坑清单
├── docs/mysql-table-design-spec.md # 公司《Mysql 表设计规范》本地副本（DDL 唯一准绳）
└── src
    ├── main
    │   ├── java/com/liyf/shop
    │   │   ├── ShopApplication.java
    │   │   ├── common/          # R / 错误码 / 异常 / BaseEntity / context / web …（M1 已实现）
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
| **M1** | 横切地基：统一响应 R / 错误码 / 全局异常 / BaseEntity + 自动填充 / traceId / 日志 / AppProperties / MapStruct | ✅ 完成 |
| **M2** | 注册登录 / JWT 双 token / Redis 黑名单 + refresh 轮换 / 登录失败锁定 / 权限码 + `@PreAuthorize` / 头像上传 | ✅ 完成 |
| **M3** | 分类树 / 商品分页查询 / 详情缓存（Cache-Aside + 延迟双删 + 空值缓存）/ ADMIN 商品 CRUD / 库存调整 / CSV 导出 | ✅ 完成 |
| **M4** | 购物车 / 结算预览 / 幂等下单（原子锁库存 + 快照 + 状态机 + 事务事件 + 异步通知）/ mock 支付 / 发货收货 | ✅ 完成 |
| **M5** | 超时关单 job / 库存对账 job / 业务指标 / Actuator 独立端口 / 优雅停机 | ✅ 完成 |
| **M6** | 三层测试补全 + JaCoCo / 多阶段 Dockerfile / compose.app 一键起 / 文档收尾 | ✅ 完成 |

每个里程碑的验收标准见 [`docs/architecture.md`](docs/architecture.md)。

## M0 验收清单（已全部通过）

- [x] 基础设施就绪：`./up.sh`（Docker）或 `./up-local.sh`（本机实例），3308/6381 可连
- [x] 应用启动成功，日志里能看到 Flyway `Migrating schema shop_db to version "1 - init"` / `"2 - seed"` → `Successfully applied 2 migrations`
- [x] `curl localhost:8090/api/v1/ping` 返回 `status: UP`，`tableCount: 14`（13 张业务表 + `flyway_schema_history`）、`productCount: 8`、Redis 读写回环成功
- [x] `http://localhost:8090/swagger-ui.html` → 302 到 `/swagger-ui/index.html`（200），能看到「00-健康探针」分组
- [x] `curl localhost:8091/actuator/health` 返回 `{"status":"UP"}`，components 里含 `db`(MySQL) 与 `redis`(8.10.0)
- [x] `curl localhost:8091/actuator/prometheus` 有指标，且包含 `http_server_requests_seconds_count{uri="/api/v1/ping"}`
- [x] `./mvnw test` 全绿（SmokeTest 4 项）
- [x] `SELECT * FROM shop_db.flyway_schema_history` → 2 行，`success=1`

启动耗时参考：**1.8s**（M1 之后会逐步变长，可以留意每个里程碑增加了多少）。

## M1 验收清单（已全部通过）

- [x] 三类异常统一返回 `R` 结构（`code/message/data/traceId`）：
  - 参数非法（`@Valid` 校验失败）→ HTTP 400 + `code=400`
  - 业务异常（`BizException`）→ HTTP 200 + `code=1000`
  - 未捕获异常 → HTTP 500 + `code=500`
- [x] 每个请求唯一 traceId 写入 MDC、回写 `X-Trace-Id` 响应头；日志 `%X{traceId}` 能把同一请求的多条日志串起
- [x] `create_time/update_time/create_by/update_by` 由 `MyMetaObjectHandler` 自动填充（未登录操作人填 `0`）
- [x] Long（雪花 ID）在 JSON 里序列化为字符串，避免前端 `2^53` 精度丢失
- [x] `./mvnw test` 全绿：**14 项**（Smoke 4 + 异常 3 + traceId 2 + 填充 4 + AppProperties 1）

新增测试：`GlobalExceptionHandlerTest`、`TraceIdFilterTest`、`MyMetaObjectHandlerTest`、`AppPropertiesTest`。

## M2 验收清单（已全部通过）

> 本阶段必须端到端验证，走 `./up-local.sh` + 真实 MySQL/Redis，单测覆盖不了「logout 后旧 token 失效」这类跨请求行为。

- [x] USER 访问 `/api/v1/admin/**` → 403 JSON（`code=403 / 无访问权限`）；ADMIN → 200
- [x] 无 token 访问受保护接口 → 401 JSON（`code=401`）
- [x] logout 后旧 access 立即失效（再访问 `/users/me` 返回 401）
- [x] refresh 轮换：首次换新成功，旧 refresh 重放 → `code=1000 / refresh token 无效或已过期`
- [x] 连续 5 次错密 → 第 6 次返回「账号已锁定 10 分钟」
- [x] 头像上传成功，返回 `/uploads/...` 且该路径可访问（200，`WebConfig` 静态映射 + 权限放行）
- [x] `./mvnw test` 全绿：**22 项**（M1 的 14 + M2 新增 8）

种子账号：`admin/123456`（ADMIN）、`user/123456`（USER），见 `V3__seed_users.sql`。
新增测试：`JwtTokenProviderTest`、`RoleTypeTest`、`UserConverterTest`、`LocalFileStorageTest`。

## M3 验收清单（已全部通过）

- [x] 分类树（两级，公开）：3 个一级分类各挂对应二级子分类
- [x] 商品分页：`total=7`，下架商品 `1008` 不出现在 C 端列表
- [x] 关键字 `iPhone` → 1 条；`sort=price_asc` 价格严格递增
- [x] 详情缓存：首次 GET miss 回填 → 二次 hit；更新商品后 evict，再 GET 立即返回新名称（写后失效生效）
- [x] 无权限写操作 403：USER `POST /admin/products` → `code=403`
- [x] CSV 导出：UTF-8 BOM（`efbbbf`）+ 中文表头正常，Excel 打开不乱码
- [x] `./mvnw test` 全绿：**24 项**（M2 的 22 + M3 新增 2）

新增：`ProductCacheService`（Cache-Aside/延迟双删/空值缓存）、`MybatisPlusConfig`（分页插件）、admin 商品 CRUD + 库存调整（写 `stock_log`）。
新增测试：`ProductConverterTest`、`CategoryServiceImplTest`。

## M4 验收清单（已全部通过，含并发压测）

- [x] 同幂等键重复下单只 1 单（返回同一 orderNo，`orders` 库表 1 条）
- [x] 重复支付只成功 1 次（`payment_record` 1 条、status=1）
- [x] 非法状态流转被拒（已付款 → 取消 → `code=1000 / 非法状态流转`）
- [x] 订单详情含商品快照（名称/单价/数量）+ 完整状态日志（None→0→10→20→30）
- [x] 并发 20 抢 10 库存：**恰好 10 单成功、10 单「库存不足」**（条件更新原子锁库存生效）
- [x] 购物车 → 结算预览（免运费）→ 下单 → 支付 → 发货 → 收货 → 异步站内通知，全链路通
- [x] `./mvnw test` 全绿：**26 项**（M3 的 24 + M4 新增 2）

核心：`OrderServiceImpl`（原子锁库存 + 快照 + 状态机 + `@TransactionalEventListener(AFTER_COMMIT)` + `@Async` 异步通知）、`IdempotencyService`（SETNX + DB `uk_idempotent` 兜底）、`ProductStockMapper` 三条条件 UPDATE（LOCK/DEDUCT/UNLOCK）。
新增测试：`OrderStatusTest`。

## M5 验收清单（已全部通过）

- [x] 超时关单：`expire-minutes=1` 下，下单不付 → ~70s 订单自动「已取消」
- [x] 库存回滚：取消后 `product_stock.frozen_stock` 从 1 回到 0（UNLOCK 流水）
- [x] 收到站内通知：`ORDER_CANCELLED`（`system:timeout-job` 操作者留痕）
- [x] 业务指标：`8091/actuator/prometheus` 可见 `shop_order_total`（订单创建计数器）
- [x] 管理端点恢复可访问：`8091/actuator/health` / `prometheus` 均 200
- [x] `./mvnw test` 全绿：**26 项**

核心：`TimeoutOrderJob`（Redis SETNX 锁多实例互斥 + 条件更新关单 + UNLOCK）、`StockReconcileJob`（Σchange_num 对账）、`MetricsService`（Micrometer Counter）。

## M6 验收清单（已全部通过）

- [x] `./mvnw verify` 全绿：27 单测/切片 + `OrderFlowIntegrationIT`（Testcontainers 拉真实 MySQL 8.4 / Redis 7.4，走完整用户旅程）
- [x] `docker compose -f docker-compose.yml -f compose.app.yml up -d --build` 成功起全套（app 8090 + mysql 3308 + redis 6381）
- [x] 容器内走完「注册→登录→加购→下单→支付→发货→收货→通知」全链路
- [x] 容器 `restart` 后数据仍在（订单/商品/种子数据持久化于数据卷）
- [x] JaCoCo 覆盖率报告生成于 `target/site/jacoco/index.html`

新增：多阶段 `Dockerfile`、`compose.app.yml`、`.dockerignore`、`ProductControllerSliceTest`（切片）、`OrderFlowIntegrationIT`（Testcontainers 集成）。
> Docker 路线下管理端点宿主端口改为 **8092**（容器内仍是 8091）：宿主 8091 被 java_admin 的 seata 占用。

## 常见坑（踩过的都记在这里）

| 现象 | 原因 / 解法 |
|---|---|
| `docker: command not found` | Docker Desktop 的 CLI 没进 PATH；用 `/Applications/Docker.app/Contents/Resources/bin/docker`，或在 Docker Desktop 设置里勾选 "Install CLI tools in system PATH"。`up.sh` 已自动探测多个路径。 |
| `./up.sh` 报守护进程未运行 | Docker Desktop 必须在 GUI 里启动过（首次启动要接受条款）。`open -a Docker`、`open -b com.docker.docker`、`docker desktop start` 在无 GUI 的会话里都拉不起引擎（backend 日志反复 `context done` 自杀）→ 手点图标，或直接用 `./up-local.sh` 走路线 B。 |
| Flyway WARN: `MySQL 9.6 is newer than this version of Flyway` | 路线 B 用本机 brew MySQL 9.6，而 Flyway 11.7.2 官方测到 8.1。仅告警，功能正常；介意就切路线 A（mysql:8.4）。 |
| 第二个 mysqld 起不来 / 端口串台 | 本机已有 brew 服务在 3306+33060，`up-local.sh` 用 `--no-defaults --mysqlx=OFF --port=3308 --socket=./data/mysql.sock` 与它隔离；不要去掉 `--no-defaults`，否则会读到 `/opt/homebrew/etc/my.cnf` 里的 datadir。 |
| Flyway `Unsupported Database: MySQL` | 少了 `flyway-mysql` 依赖。 |
| 时间差 8 小时 | MySQL 容器没设 `--default-time-zone=+08:00`，或 JDBC URL 缺 `serverTimezone=Asia/Shanghai`。 |
| `mvn` 卡在 `Downloading ...maven-metadata.xml` | 本机 `~/.m2/settings.xml` 的镜像指向公司内网 Nexus，首次解析插件前缀要拉一堆大 metadata，属正常慢；等它跑完或用 `-o` 离线。 |
| 端口被占 `APPLICATION FAILED TO START` | 见上面端口表，本项目固定 8090/8091/3308/6381。 |
