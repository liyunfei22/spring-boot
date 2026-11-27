# shop 架构与实施说明

> 本文档随里程碑增量更新。当前进度：**M0~M6 全部完成并验收通过**。

## 1. 设计定位

| 维度 | 决策 | 理由 |
|---|---|---|
| 部署形态 | 单体（单 Maven 模块） | 学习目标是"把 Web 工程做规范"，不是分布式；单进程内事务、缓存、并发都能真实复现 |
| 分层 | 按业务模块分包，模块内再分 controller/service/mapper/entity/dto/vo | 单模块但边界清晰，后续要拆服务时按包切即可 |
| 持久层 | MyBatis-Plus（Wrapper）+ 手写 XML（联表/对账） | 两种范式都练到：简单 CRUD 用 Wrapper 省代码，复杂查询用 XML 保持可控 |
| 数据库演进 | Flyway 版本化脚本 | 表结构即代码；脚本只增不改，团队协作与回滚都有据可查 |
| 认证 | JWT 双 token（access 30min / refresh 7d），HS256 | 单体无需 RS256 的非对称验签；双 token 才能练到"刷新轮换 + 登出黑名单" |
| 授权 | USER / ADMIN 两角色 → 权限码静态映射 + `@PreAuthorize` | 不做 RBAC 五表（已在 java_admin 练过），但保留权限码这一层，方法级鉴权写法一致 |
| 支付 | 内置 MOCK 渠道 | 表结构按真实网关预留（trade_no/callback_raw/幂等键），后续可无缝替换成回调闭环 |
| 异步 | Spring 事件 + `@TransactionalEventListener(AFTER_COMMIT)` + `@Async` + 虚拟线程 | 不引 MQ 也能把"事务提交后才做副作用"这件事做对 |
| 文件 | `FileStorage` 接口 + 本地磁盘实现 | 先抽象再实现，后续换 MinIO/OSS 只改一个 Bean |

## 2. 版本矩阵（2026-11-22 复核）

| 依赖 | 版本 | 来源 | 备注 |
|---|---|---|---|
| Spring Boot | 3.5.16 | parent | 3.5 线最新补丁；**不要**跳 4.x（生态线不同） |
| JDK | 21（Temurin 21.0.11） | mise | `maven.compiler.release=21`；本机另有 openjdk 27，勿混用 |
| Maven | 3.9.16 | mise / wrapper | wrapper 已随项目提供 |
| MyBatis-Plus | 3.5.18 | 显式定版 | 必须用 `mybatis-plus-spring-boot3-starter` |
| springdoc-openapi | 2.10.1 | 显式定版 | 2.x → Boot 3；3.x 是 Boot 4 的 |
| Flyway / flyway-mysql | Boot BOM 管理 | 继承 | 连 MySQL 必须显式加 `flyway-mysql` |
| mysql-connector-j | Boot BOM 管理 | 继承 | `runtime` scope |
| Lombok | Boot BOM 管理 | 继承 | `optional=true`，且要在 `annotationProcessorPaths` 里再列一次 |
| Testcontainers | Boot BOM 管理（1.21.x） | 继承 | M6 使用；**不要**自行升到 2.x |
| jjwt / mapstruct | 0.13.0 / 1.6.3 | 均已引入：mapstruct 1.6.3（M1）+ jjwt 0.13.0（M2） | — |

## 3. 资源分配

| 资源 | 值 | 说明 |
|---|---|---|
| 业务端口 | 8090 | `server.port` |
| 管理端口 | 8091 | `management.server.port`，Actuator/Prometheus 走这里，不与业务鉴权纠缠 |
| MySQL | localhost:3308 → 容器 3306 | root/root123456，库 `shop_db`（开发）/ `shop_test`（测试） |
| Redis | localhost:6381 → 容器 6379 | 无密码，db0，AOF 开启，maxmemory 512MB + allkeys-lru |
| 上传目录 | `./data/upload` | 通过 `/uploads/**` 静态映射对外 |
| 日志 | `./logs/` | Tomcat access log + 应用日志 |

### 3.1 基础设施的两条等价路线

| | 路线 A：`./up.sh`（Docker） | 路线 B：`./up-local.sh`（本机实例） |
|---|---|---|
| MySQL | 容器 mysql:**8.4** | brew mysqld **9.6**，`--no-defaults` 独立实例 |
| Redis | 容器 redis:**7.4** | brew redis-server **8.10** |
| 数据位置 | docker volume `shop-mysql-data` | 项目内 `./data/mysql`、`./data/redis`（gitignore） |
| 隔离方式 | 容器天然隔离 | 独立 datadir + 独立 socket + 错开端口，不碰本机 3306/6379 的 java-pro 服务 |
| 对外表现 | **完全一致**：3308 / 6381、root/root123456、shop_db + shop_test | 同左，故 `application-local.yml` 无需改动 |
| 副作用 | 无 | Flyway 对 MySQL 9.6 打一条 "upgrade recommended" WARN（仅告警） |

当前状态：**Docker Desktop 引擎在本机无法从命令行拉起**（backend 反复 `context done`，需 GUI 交互），
M0 验收是走路线 B 完成的。M6 的 Testcontainers 与 Dockerfile 必须有可用的 Docker 引擎，届时需先修好 Docker Desktop。

## 4. 数据模型（13 张表，V1__init.sql）

> ⚠️ 所有 DDL 必须遵守公司《Mysql 表设计规范》，本地副本见
> [`mysql-table-design-spec.md`](./mysql-table-design-spec.md)（原文照录 + 本机 MySQL 9.6 实测补充）。
> 与本节现有约定冲突时，**以规范为准**，差异逐条记录在该文件末尾。

```
shop_user ─┬─ user_address（收货地址，下单时快照进 orders）
           ├─ cart_item ── product ── product_category（两级树）
           │                  └─ product_stock（stock / frozen_stock / version）
           │                        └─ stock_log（只追加流水：LOCK/UNLOCK/DEDUCT/IN）
           ├─ orders ─┬─ order_item（商品快照）
           │          ├─ order_status_log（状态机留痕）
           │          └─ payment_record（一单一条，uk_order_no 挡重复回调）
           ├─ notification（事务事件 AFTER_COMMIT 异步写入）
           └─ idempotent_record（Redis 为主，DB 审计兜底）
```

**统一约定**

1. 主键 `BIGINT` + 雪花 ID（`id-type: assign_id`）；种子数据用小整数 ID 以便区分。
2. 逻辑删除字段 `deleted TINYINT`，`@TableLogic` 自动加条件；用户名不随逻辑删除释放。
3. 审计字段 `create_time / update_time / create_by / update_by`，数据库层有 `DEFAULT`/`ON UPDATE` 兜底，应用层由 `MetaObjectHandler` 填充（M1）。
4. 金额 `DECIMAL(12,2)`，Java 侧 `BigDecimal`，比较用 `compareTo`。
5. 每表每字段必须有 `COMMENT`。

**关键索引与其服务的查询**

| 索引 | 服务的查询 |
|---|---|
| `orders.idx_user_status_time (user_id, status, deleted, create_time)` | 我的订单分页 |
| `orders.idx_status_expire (status, expire_time)` | 超时关单 job 扫描（决定 job 会不会拖垮库） |
| `orders.uk_order_no` / `uk_idempotent` | 订单号唯一 + 下单幂等的数据库兜底 |
| `product_stock.uk_product` | 一商品一行库存；扣减是单行原子 UPDATE |
| `stock_log.idx_product_time` | 库存对账 job 按商品汇总流水 |
| `payment_record.uk_order_no` | 重复支付回调直接撞唯一键 |
| `cart_item.uk_user_product` | 加购"存在则累加"，避免先查后插的并发重复行 |
| `notification.idx_user_read_time` | 未读列表 + 未读数 |

**数据库层最后一道防线**：`product_stock` 上有
`CHECK (stock >= 0 AND frozen_stock >= 0 AND frozen_stock <= stock)`，
即使应用层逻辑写错，数据库也会拒绝把库存变成负数。

## 5. 并发与一致性方案（M4/M5 实现，此处先定方案）

### 5.1 防超卖：不查后改，直接条件更新

```sql
UPDATE product_stock
   SET frozen_stock = frozen_stock + #{n}, version = version + 1
 WHERE product_id = #{productId}
   AND stock - frozen_stock >= #{n};
```

受影响行数为 0 → 抛"库存不足"并回滚事务。把「判断 + 修改」压进一条 SQL，由 InnoDB 行锁保证原子性；
`version` 字段同时用于演示 MyBatis-Plus 的 `@Version` 乐观锁。
**库存绝不进 Redis 缓存**——缓存与真实库存不一致是超卖的头号来源。

流转：下单 `LOCK`（frozen+n）→ 支付成功 `DEDUCT`（stock−n, frozen−n）→ 取消/超时 `UNLOCK`（frozen−n）。
每次变更写一条 `stock_log`（含变更前后值），这是 M5 对账 job 的真相来源。

### 5.2 幂等

- 下单：`GET /orders/idempotency-token` 领 token（Redis `idem:order:{userId}:{token}`，TTL 5min）→ 下单请求带 `Idempotency-Key` 头 → SETNX/Lua 原子占用，首个请求执行业务并把 `orderNo` 回写，重复请求直接返回首次结果。
- 数据库兜底：`orders.uk_idempotent`、`payment_record.uk_order_no`。
- 支付：按 `order_no + status` 判断，已支付直接返回成功（幂等语义）。

### 5.3 事务与副作用

`@Transactional(rollbackFor = Exception.class, timeout = 5)`；事务内**禁止**发通知、清缓存、调远程。
副作用通过 `ApplicationEventPublisher` 发事件，监听器用 `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async`：
事务回滚则通知不发，事务提交后通知失败也不影响订单。

### 5.4 缓存一致性

Cache-Aside：读时未命中查库并回填；写时「先更新 DB → 删缓存 → 延迟 500ms 二次删除」。
TTL 30min + 随机抖动（防雪崩），空值缓存 60s（防穿透），key 统一 `shop:` 前缀。

### 5.5 超时关单

`expire_time = 下单时间 + app.order.expire-minutes`（默认 15）；
`@Scheduled(fixedDelay = 30s)` 按 `idx_status_expire` 分批（LIMIT 200）取消 + UNLOCK + 发通知；
用 Redis `SETNX lock:job:orderTimeout`（带 TTL）演示多实例互斥。

## 6. 里程碑验收标准

| 阶段 | 验收 |
|---|---|
| **M0** ✅ | 已通过：3308/6381 可连；Flyway 应用 V1/V2（`flyway_schema_history` 2 行 success=1）；`/api/v1/ping` 返回 `UP` 且 `tableCount=14`、`productCount=8`、Redis 读写回环成功；Swagger UI 200；`8091/actuator/health` UP（db + redis 组件）；`/actuator/prometheus` 有 `http_server_requests_seconds_count{uri="/api/v1/ping"}`；`./mvnw test` 4/4 绿；启动耗时 1.8s |
| **M1** ✅ | 已通过：三类异常（参数非法 400 / 业务异常 1000 / 未捕获 500）都返回统一 `R` 且带 traceId；`X-Trace-Id` + MDC 让同一请求多条日志可串起；`create_time/update_time/create_by/update_by` 由 `MyMetaObjectHandler` 自动填充；Long→String；`./mvnw test` 14/14 绿 |
| **M2** ✅ | 已通过：USER→`/admin/**` 403 JSON；无 token 401 JSON；logout 后旧 access 立即失效；refresh 轮换后旧 refresh 失效；连续 5 次错密锁 10 分钟；头像上传后 `/uploads/...` 200 |
| **M3** ✅ | 已通过：改商品后首次 GET miss、二次 hit（写后失效生效，Redis 可见）；分页/排序/关键字正确；下架商品不出现在 C 端列表；CSV 导出中文不乱码（UTF-8 BOM）；无权限写操作 403 |
| **M4** ✅ | 已通过：同幂等键重复下单只 1 单；重复支付只成功 1 次；非法状态流转被拒并留痕；订单详情含商品快照与状态日志；并发 20 抢 10 库存恰好成功 10 单 |
| **M5** ✅ | 已通过：`expire-minutes` 设为 1，下单不付 → ~70s 自动取消 + 库存回滚 + 收到站内通知；`8091/actuator/prometheus` 可见 `shop_order_total` |
| **M6** ✅ | 已通过：`./mvnw verify` 全绿（27 单测/切片 + Testcontainers 集成）；`docker compose -f docker-compose.yml -f compose.app.yml up -d --build` 一键起；从 Swagger 走完「注册→登录→加购→下单→支付→发货→收货→通知」；容器 restart 后数据仍在 |

## 7. 坑清单（持续补充）

| 坑 | 规避 |
|---|---|
| `@Transactional` 自调用失效 | 状态流转、库存扣减等方法不要在同一个类里直接 `this.xxx()` 调用，走注入的代理对象或拆类 |
| 事务内发通知/清缓存 | 一律 `AFTER_COMMIT` 事件 |
| Flyway 改历史脚本 | 启动即校验失败；只能新增 `V{n}__xxx.sql` |
| MyBatis-Plus 二级缓存 | 已关闭（`cache-enabled: false`），缓存统一 Redis，否则两层缓存互相骗 |
| Lettuce 连接池不生效 | 必须有 `commons-pool2` 依赖 |
| Lombok 与 MapStruct 共存 | `annotationProcessorPaths` 里 lombok 在前，并加 `lombok-mapstruct-binding` |
| Long 精度丢失 | Jackson 层把 Long 序列化为 String（M1 配） |
| 雪花 ID 时钟回拨 | 生产需关注；学习项目记录在案 |
| 优雅停机丢任务 | `@Async`/`@Scheduled` 线程池需 `waitForTasksToCompleteOnShutdown=true` |
| devtools 与测试 | devtools 在 test scope 下自动失效，属正常 |
| `MetaObjectHandler` 用 `strictInsertFill` 单测 NPE（`tableInfo` 为 null） | `strict*Fill` 会经 `findTableInfo` 反查实体，要求实体注册过 `@TableName` 且被 Mapper 扫描；脱离 Spring/DB 的单测拿不到 TableInfo。改用 `setFieldValByName` + 判空即可脱离 TableInfo 依赖 |
| JWT 解析抛 `JwtException` 未捕获 → 落全局兜底 500 | 用户传过期/篡改的 token 时 `parseClaims` 抛 JwtException，务必在业务层 catch 转 BizException（如 refresh 接口），否则过期 refresh 会被当成系统错误返回 500 |
| MyBatis-Plus 用 `PaginationInnerInterceptor` 编译报找不到类 | MP 3.5.9+ 把分页等 JSqlParser 插件拆到独立模块，要显式加 `mybatis-plus-jsqlparser` 依赖（starter 不带）|
| 独立管理端口(8091) 访问 actuator 401 | 管理端口的子上下文能看见主上下文的 `SecurityFilterChain`，`anyRequest().authenticated()` 会拦 `/actuator/**`；要在主链里 `.requestMatchers("/actuator/**").permitAll()` 放行（`Request` 体是 JsonAuthEntryPoint 的 401） |
| Micrometer 计数器名里的 `_created` 被剥离 | Prometheus 命名约定会剥离 `_created`/`_total` 等后缀，`Counter.builder("shop_order_created_total")` 实际暴露成 `shop_order_total`；指标名以 `/actuator/prometheus` 实际输出为准 |
| `@TransactionalEventListener(AFTER_COMMIT)` 对定时任务事件不生效 | job 无事务，事件发布后无事务可等 → 监听器不触发；监听器加 `fallbackExecution = true`（有事务则等 AFTER_COMMIT，无事务则立即执行） |
| `@MapperScan` 放启动类 → 切片测试报 Mapper 缺 SqlSessionFactory | `@WebMvcTest` 会加载启动类从而注册 @MapperScan 的 Mapper，但切片没有 MyBatis 自动装配；把 `@MapperScan` 挪到普通 `@Configuration`（切片不加载），启动类只留 `@SpringBootApplication` |
| `@WebMvcTest` 切片上下文缺 `AppProperties` / 扫进 `JwtAuthenticationFilter` | `@ConfigurationPropertiesScan` 在切片不生效，且 @Component Filter 会被扫进切片；切片测试里 `@EnableConfigurationProperties(AppProperties.class)` + `@MockitoBean JwtAuthenticationFilter` |
| Docker Desktop 拉镜像报 `docker-credential-osxkeychain not found` | CLI 不在 PATH 也不带 credential helper 目录；把 `/Applications/Docker.app/Contents/Resources/bin` 加进 `$PATH` |
| Docker 起 app 时宿主 8091 被占（`port is already allocated`） | java_admin 的 seata 容器暴露了 8091，Docker Desktop 端口转发把宿主 8091 占了；`compose.app.yml` 改映射 `8092:8091`（容器内仍 8091） |
