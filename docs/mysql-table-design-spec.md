# MySQL 表设计规范

> 来源：飞书云文档（wiki）<https://ywwlaii6ga7.feishu.cn/wiki/JKPsw8lLUi5O9Gk3jwQc0An7nTg>
> document_id：`XxDRdejqfoaYunx3fxhchXEpnBb`，revision_id：4
> 拉取时间：2026-11-25 15:55 CST（`lark-cli docs +fetch --api-version v2`）
> 性质：公司级建表规范，本项目所有 DDL 以此为准。
> 结构：从“基础规范”到“建表案例”都是原文照录，不要私自改写条目；线上文档更新后重新拉取覆盖正文。
> 两个“附”是本地补充：MySQL 9.6 实测结果、本项目 DDL 差异清单。

---

## 基础规范

- 表存储引擎使用 InnoDB。
- 数据库表、字段均需要提供简短中文注释。
- 表必须有主键，主键须单调增，主键命名必须为 `id`，推荐使用 `bigint unsigned` 自增列作为主键。
- 字段要设置为 `not null`，并提供默认值，如字符型的默认值为空字符 `''`；数值型默认值为数值 `0`；逻辑型的默认值为数值 `0`。
- 时间统一格式：`'YYYY-MM-DD HH:MM:SS'`。
- 表中尽可能不使用 TEXT、BLOB 类型（这两种类型不能通过工单审核，需联系 DBA 手工处理）存储大文件、照片、短视频等，可将大对象放到磁盘上，表中存储它的路径。
- 禁止使用外键，禁止使用 MySQL 存储过程、视图、触发器、Event 等。
- 表字符集使用 utf8 或 utf8mb4 字符集。
- 表中字段建议有 记录创建时间和更新时间。

## 命名规范

- 库的命名应与业务应用名称相关联，例如：`dbdj_业务线缩写_项目缩写`。
- 表的命名应与业务功能名称相关联，例如：`t_user_info`。
- 表名、字段名必须使用小写字母或数字，禁止出现数字开头；表名不能以 `recover`、`backup`、`tmp`、`bak` 等关键字为结尾，不能超过 32 个字符。
- 字段名禁用保留字，如 `desc`、`range`、`match`、`delayed` 等，请参考 [MySQL 官方保留字](https://ywwlaii6ga7.feishu.cn/wiki/BPbSw6dLMiDMLOkfcGGc84KZnWf)。
- 主键命名必须为 `id`，主键为 `primary key(id)`；唯一索引命名为 `uniq_字段名`，普通索引命名为 `idx_字段名`。

## 字段类型规范

- 小数类型：使用 `decimal`，禁止使用 `float` 和 `double`。
- 整数类型：使用 `tinyint`、`int`、`bigint`。
- 表示状态字段的使用 `tinyint unsigned`；boolean 类型的都使用 `tinyint(1)`，其余都使用 `tinyint(4)`。
- 时间日期型：日期时间用 `datetime`，日期用 `date`，年用 `year`。
- 字符串型：使用 `varchar(n)`，其中 n 表示字符个数，请尽量减少 n 的大小。参考：`name varchar(32)`；`memo varchar(512)`。

## 索引规范

- 单表的索引数量建议控制在 5 个以内，索引中的字段建议不超过 5 个。
- 常用的查询条件和过滤性高的列建索引。
- 频繁更新的列、取值范围固定的列不建索引。
- 对 `order by`、`group by`、`distinct` 字段加索引，其字段要添加在索引的后面。
- 关联表查询时，JOIN 列的数据类型和长度必须相同，且都要建索引。
- 组合索引，过滤性高的字段放在最前。

## 建表案例

```sql
CREATE TABLE tablename001 (
  id bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  customer_id bigint NOT NULL DEFAULT '0' COMMENT '客户id',
  customer_name varchar(20) NOT NULL DEFAULT '' COMMENT '客户姓名',
  price int NOT NULL DEFAULT '0' COMMENT '价格',
  createtime datetime NOT NULL DEFAULT '2001-01-01 00:00:00' COMMENT '创建时间',
  operatetime datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (id),
  UNIQUE KEY uniq_customerid(customer_id),
  KEY idx_customername(customer_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='表注释';

CREATE TABLE tablename002 (
  id bigint NOT NULL default '0' COMMENT '主键ID',
  customer_id bigint NOT NULL DEFAULT '0' COMMENT '客户id',
  customer_name varchar(20) NOT NULL DEFAULT '' COMMENT '客户姓名',
  price decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '价格',
  createtime datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updatetime datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uniq_customerid(customer_id),
  KEY idx_customername(customer_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COMMENT='表注释';
```

> 两个案例对应两种主键策略：`tablename001` 用数据库自增，`tablename002` 用应用生成的主键（`default '0'`）。

## 自助建表工单常见报错及对应解决方案

原文此节为引用块，指向另一篇飞书文档：

- 《自助建表工单报错解决方案》 wiki token：`ChPswN7QviKxyikkT7icndV5n8b`
- 读取方式：`lark-cli docs +fetch --api-version v2 --doc ChPswN7QviKxyikkT7icndV5n8b`

---

## 附一：本机实测补充（非规范原文）

在 MySQL 9.6.0（brew，本项目路线 B 用的实例）上实测：

| 写法 | 实测结果 |
|---|---|
| `tinyint(4) unsigned` / `tinyint(1) unsigned` | 两种都能创建，但 `SHOW CREATE TABLE` 统一归一化为 `tinyint unsigned`。整数显示宽度从 MySQL 8.0.17 起废弃，规范里 `tinyint(1)` 与 `tinyint(4)` 的区分在新版本上是空操作 |
| `bigint unsigned NOT NULL AUTO_INCREMENT` | 正常 |
| `datetime NOT NULL DEFAULT '2001-01-01 00:00:00'` | 正常（哨兵默认值可用） |
| `datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | 正常 |

结论：DDL 里统一写 `tinyint unsigned`（布尔语义在 COMMENT 里说明），避免依赖已废弃的显示宽度。

---

## 附二：本项目 `V1__init.sql` 与规范的差异清单（M0 现状，待整改）

> 状态列有三种取值：符合、需整改、风格差异。风格差异指规范用的是“例如”“建议”这类措辞，不是硬性要求。

| 规范条目 | 项目现状 | 状态 | 整改动作 |
|---|---|---|---|
| InnoDB 引擎、utf8mb4 字符集 | 13 张表全部满足 | 符合 | 无 |
| 表和字段都要有中文注释 | 150 个字段里有 26 个缺 `COMMENT`，全是审计字段（`create_by` 4 处、`update_by` 4 处、`create_time` 11 处、`update_time` 7 处） | 需整改 | 补齐这 26 个字段的 `COMMENT` |
| 禁外键、存储过程、视图、触发器、Event | 未使用，关联靠 `user_id` 等普通列 | 符合 | 无 |
| 小数用 decimal，禁 float/double | 金额统一 `DECIMAL(12,2)` | 符合 | 无 |
| 普通索引 `idx_字段名` | `idx_user_status_time`、`idx_status_expire` 等 | 符合 | 无 |
| 单表索引 ≤5，单索引字段 ≤5 | 最多 4 个（`orders`），最宽 4 字段 | 符合 | 无 |
| 字段名禁用保留字 | 已核对全部字段名，未使用 `desc`、`range`、`match`、`delayed` 等 | 符合 | 无 |
| 表名 ≤32 字符、不以 recover/backup/tmp/bak 结尾 | 最长是 `product_category`，16 个字符 | 符合 | 无 |
| 唯一索引 `uniq_字段名` | 项目用 `uk_`，共 8 处（7 个不同名字，`uk_order_no` 在 `orders` 和 `payment_record` 各用一次） | 需整改 | 全部改名 `uk_*` → `uniq_*` |
| 主键 `id`、单调增，推荐 `bigint unsigned AUTO_INCREMENT` | 雪花 ID `BIGINT NOT NULL`，非 unsigned、非自增 | 需整改 | 二选一：改自增（配套 `id-type: auto`），或保留雪花并补 `unsigned`。**待拍板** |
| 字段 `NOT NULL` 加默认值 | 42 处 `DEFAULT NULL`，涉及 30 个字段名；其中 `create_by` 和 `update_by` 占 10 处，其余是 `nickname`、`phone`、`avatar_url`、`remark`、`pay_time`、`cancel_time`、`read_time`、`callback_raw` 等 | 需整改 | 字符型改 `''`，数值型改 `0`，时间型改哨兵值 `'2001-01-01 00:00:00'` |
| 尽可能不用 TEXT/BLOB | `product.detail TEXT` 1 处 | 需整改 | 改 `varchar(2000) NOT NULL DEFAULT ''`；真富文本和图片走 `data/upload` 存路径 |
| 时间字段建议有创建时间和更新时间 | `stock_log`、`order_item`、`order_status_log`、`notification`、`idempotent_record` 只有 `create_time`，没有 `update_time` | 风格差异 | 这几张是只追加表，不更新行，保留现状 |
| JOIN 列类型长度必须相同且都建索引 | 关联列均为 `BIGINT`（signed、可空），与主键策略绑定 | 需整改 | 随主键决策统一为 `bigint unsigned NOT NULL DEFAULT 0`，缺失索引补上 |
| 状态字段 `tinyint unsigned`，布尔 `tinyint(1)` | 一律 `TINYINT`（signed）：`status`、`deleted`、`is_default`、`read_flag`、`checked` | 需整改 | 统一 `tinyint unsigned NOT NULL DEFAULT 0`，见“附一”的实测，MySQL 会归一化显示宽度 |
| 时间统一 `YYYY-MM-DD HH:MM:SS` | `DATETIME(3)`，毫秒精度 | 需整改 | 降为 `DATETIME`；时序排序改由自增 id 承担 |
| `varchar(n)` 尽量小 | `password varchar(100)`、`content varchar(500)`，多处 `varchar(255)` | 需整改 | `password` 改 `(60)`，BCrypt 定长 60；`content` 改 `(512)`，与规范里 memo 的参考值一致 |
| 表名 `t_` 前缀（例如 `t_user_info`） | 无前缀，如 `shop_user`、`orders`、`product` | 风格差异 | **待拍板**：加前缀可以顺带把 `orders`（为躲 `ORDER` 保留字）改回 `t_order` |
| 库名 `dbdj_业务线_项目` | `shop_db`、`shop_test` | 风格差异 | 学习项目保留现名 |
| CHECK 约束 | 用了 2 个：`ck_stock_non_negative`、`ck_cart_quantity` | 风格差异 | 规范未禁止，只禁外键、存储过程、视图、触发器和 Event。作为防超卖的最后一道防线保留，若工单审核不认再去掉 |

整改方式：本地库只有种子数据，倾向直接重写 `V1__init.sql` 和 `V2__seed.sql`，再用 `docker compose down -v` 重置本地库。这比堆一个几十条 `ALTER` 的 `V3` 干净。

同步要改的地方：`application.yml`（`id-type`）、`SmokeTest`（表名和索引名断言）、`PingController`（查 `product` 和 `product_stock` 的 SQL）、`docs/architecture.md` 和 `README.md`。

