-- =============================================================================
-- V1__init.sql  ——  shop 全量建表（13 张）
--
-- 约定（全项目统一，改之前先想清楚）：
--   1. 主键 BIGINT，由 MyBatis-Plus 雪花算法生成（id-type: assign_id），不用自增
--      -> 好处：分库分表友好、不泄漏业务量；代价：无序，所以查询必须靠索引而不是主键范围
--   2. 逻辑删除统一字段 deleted TINYINT（0 未删 / 1 已删），由 @TableLogic 自动加条件
--   3. 审计字段 create_time / update_time / create_by / update_by 由 MetaObjectHandler 自动填充
--      DATETIME(3) = 毫秒精度；DEFAULT + ON UPDATE 让数据库兜底，应用漏填也不会是 NULL
--   4. 金额一律 DECIMAL(12,2)，绝不用 FLOAT/DOUBLE（二进制浮点无法精确表示 0.1）
--   5. 每张表、每个字段都写 COMMENT —— 半年后的你会感谢现在的你
-- =============================================================================

-- ---------------------------------------------------------------------------
-- 1. 用户
-- ---------------------------------------------------------------------------
CREATE TABLE shop_user
(
    id          BIGINT       NOT NULL COMMENT '主键(雪花ID)',
    username    VARCHAR(32)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT '密码(BCrypt 密文，永不存明文)',
    nickname    VARCHAR(64)           DEFAULT NULL COMMENT '昵称',
    phone       VARCHAR(20)           DEFAULT NULL COMMENT '手机号',
    avatar_url  VARCHAR(255)          DEFAULT NULL COMMENT '头像访问路径',
    role        VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN(两角色静态映射权限码)',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1正常 0禁用',
    remark      VARCHAR(255)          DEFAULT NULL COMMENT '备注',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    create_by   BIGINT                DEFAULT NULL COMMENT '创建人',
    update_by   BIGINT                DEFAULT NULL COMMENT '更新人',
    create_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    -- 注意：逻辑删除不会释放用户名，这是有意的取舍（避免"删号后被人抢注"）
    UNIQUE KEY uk_username (username),
    KEY idx_phone (phone)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- ---------------------------------------------------------------------------
-- 2. 收货地址
-- ---------------------------------------------------------------------------
CREATE TABLE user_address
(
    id          BIGINT      NOT NULL COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '所属用户',
    receiver    VARCHAR(32) NOT NULL COMMENT '收货人姓名',
    phone       VARCHAR(20) NOT NULL COMMENT '收货人电话',
    province    VARCHAR(32)          DEFAULT NULL COMMENT '省',
    city        VARCHAR(32)          DEFAULT NULL COMMENT '市',
    district    VARCHAR(32)          DEFAULT NULL COMMENT '区/县',
    detail      VARCHAR(255) NOT NULL COMMENT '详细地址',
    zip_code    VARCHAR(10)          DEFAULT NULL COMMENT '邮编',
    is_default  TINYINT     NOT NULL DEFAULT 0 COMMENT '是否默认地址: 1是 0否',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_by   BIGINT               DEFAULT NULL,
    update_by   BIGINT               DEFAULT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    -- 查询模式永远是"某用户的未删地址"，所以联合索引把 user_id 放最左
    KEY idx_user_deleted (user_id, deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='收货地址表';

-- ---------------------------------------------------------------------------
-- 3. 商品分类（两级树，用 parent_id 自关联）
-- ---------------------------------------------------------------------------
CREATE TABLE product_category
(
    id          BIGINT      NOT NULL COMMENT '主键',
    parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '父分类ID，0=一级分类',
    name        VARCHAR(64) NOT NULL COMMENT '分类名',
    level       TINYINT     NOT NULL DEFAULT 1 COMMENT '层级: 1/2',
    sort        INT         NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    icon        VARCHAR(255)         DEFAULT NULL COMMENT '图标',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0停用',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_by   BIGINT               DEFAULT NULL,
    update_by   BIGINT               DEFAULT NULL,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_parent_sort (parent_id, sort)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品分类表';

-- ---------------------------------------------------------------------------
-- 4. 商品（SPU 简化版：一个 product 就是一个可卖单元）
-- ---------------------------------------------------------------------------
CREATE TABLE product
(
    id           BIGINT         NOT NULL COMMENT '主键',
    category_id  BIGINT         NOT NULL COMMENT '分类ID',
    product_code VARCHAR(32)    NOT NULL COMMENT '商品编码(业务唯一键)',
    name         VARCHAR(128)   NOT NULL COMMENT '商品名称',
    subtitle     VARCHAR(255)            DEFAULT NULL COMMENT '副标题/卖点',
    main_image   VARCHAR(255)            DEFAULT NULL COMMENT '主图URL',
    detail       TEXT COMMENT '详情(富文本)',
    price        DECIMAL(12, 2) NOT NULL COMMENT '售价',
    status       TINYINT        NOT NULL DEFAULT 1 COMMENT '状态: 1上架 0下架',
    sales        INT            NOT NULL DEFAULT 0 COMMENT '累计销量(支付成功后累加)',
    deleted      TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_by    BIGINT                  DEFAULT NULL,
    update_by    BIGINT                  DEFAULT NULL,
    create_time  DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time  DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_product_code (product_code),
    -- 列表页主查询：WHERE category_id=? AND status=? AND deleted=0 ORDER BY create_time DESC
    KEY idx_category_status (category_id, status, deleted),
    -- 关键字搜索 LIKE 'xxx%' 可走前缀索引；'%xxx%' 走不了，届时靠缓存/后续引入全文检索
    KEY idx_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品表';

-- ---------------------------------------------------------------------------
-- 5. 库存（与商品拆表：热点行隔离，改库存不会锁住商品详情行）
-- ---------------------------------------------------------------------------
CREATE TABLE product_stock
(
    id            BIGINT      NOT NULL COMMENT '主键',
    product_id    BIGINT      NOT NULL COMMENT '商品ID',
    stock         INT         NOT NULL DEFAULT 0 COMMENT '实物库存总量',
    frozen_stock  INT         NOT NULL DEFAULT 0 COMMENT '已锁定量(下单未支付)。可售 = stock - frozen_stock',
    warn_threshold INT        NOT NULL DEFAULT 10 COMMENT '预警阈值，低于则打 WARN + 指标',
    version       INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号(MyBatis-Plus @Version)',
    create_time   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_product (product_id),
    -- MySQL 8 的 CHECK 是真生效的：任何把库存写成负数的 SQL 都会被数据库直接拒绝（最后一道防线）
    CONSTRAINT ck_stock_non_negative CHECK (stock >= 0 AND frozen_stock >= 0 AND frozen_stock <= stock)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品库存表';

-- ---------------------------------------------------------------------------
-- 6. 库存流水（只追加，永不 UPDATE/DELETE —— 对账与排查的唯一真相来源）
-- ---------------------------------------------------------------------------
CREATE TABLE stock_log
(
    id            BIGINT      NOT NULL COMMENT '主键',
    product_id    BIGINT      NOT NULL COMMENT '商品ID',
    order_no      VARCHAR(32)          DEFAULT NULL COMMENT '关联订单号(手工入库时为空)',
    change_type   VARCHAR(16) NOT NULL COMMENT '变更类型: LOCK锁定/UNLOCK解锁/DEDUCT实扣/IN入库',
    change_num    INT         NOT NULL COMMENT '变更数量(带符号，正=增 负=减)',
    before_stock  INT         NOT NULL COMMENT '变更前实物库存',
    after_stock   INT         NOT NULL COMMENT '变更后实物库存',
    before_frozen INT         NOT NULL COMMENT '变更前锁定量',
    after_frozen  INT         NOT NULL COMMENT '变更后锁定量',
    operator      VARCHAR(64)          DEFAULT NULL COMMENT '操作者: user:123 / system:job / admin:1',
    create_time   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_product_time (product_id, create_time),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='库存变更流水表(只追加)';

-- ---------------------------------------------------------------------------
-- 7. 购物车项
-- ---------------------------------------------------------------------------
CREATE TABLE cart_item
(
    id          BIGINT      NOT NULL COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '用户ID',
    product_id  BIGINT      NOT NULL COMMENT '商品ID',
    quantity    INT         NOT NULL DEFAULT 1 COMMENT '数量',
    checked     TINYINT     NOT NULL DEFAULT 1 COMMENT '是否勾选结算: 1是 0否',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    -- 同一用户同一商品只能有一行（加购走"存在则累加"），靠唯一键而不是先查后插（防并发重复行）
    UNIQUE KEY uk_user_product (user_id, product_id),
    CONSTRAINT ck_cart_quantity CHECK (quantity > 0 AND quantity <= 999)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='购物车项表';

-- ---------------------------------------------------------------------------
-- 8. 订单主表
-- ---------------------------------------------------------------------------
CREATE TABLE orders
(
    id               BIGINT         NOT NULL COMMENT '主键',
    order_no         VARCHAR(32)    NOT NULL COMMENT '订单号(业务唯一键，对外暴露)',
    user_id          BIGINT         NOT NULL COMMENT '下单用户',
    total_amount     DECIMAL(12, 2) NOT NULL COMMENT '商品总额(下单时快照价合计)',
    freight_amount   DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '运费',
    discount_amount  DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠金额(本项目恒为0，为优惠券预留)',
    pay_amount       DECIMAL(12, 2) NOT NULL COMMENT '应付 = 商品总额 + 运费 - 优惠',
    status           TINYINT        NOT NULL DEFAULT 0 COMMENT '状态: 0待付款 10已付款 20已发货 30已完成 40已取消 50已退款',
    receiver         VARCHAR(32)    NOT NULL COMMENT '收货人(快照)',
    receiver_phone   VARCHAR(20)    NOT NULL COMMENT '收货电话(快照)',
    receiver_address VARCHAR(500)   NOT NULL COMMENT '收货地址全文(快照，地址改了也不影响历史订单)',
    remark           VARCHAR(255)            DEFAULT NULL COMMENT '买家留言',
    tracking_no      VARCHAR(64)             DEFAULT NULL COMMENT '物流单号(发货时写入)',
    idempotent_key   VARCHAR(64)             DEFAULT NULL COMMENT '下单幂等键',
    expire_time      DATETIME(3)    NOT NULL COMMENT '支付截止时间，超时由定时任务关单',
    pay_time         DATETIME(3)             DEFAULT NULL COMMENT '支付时间',
    deliver_time     DATETIME(3)             DEFAULT NULL COMMENT '发货时间',
    finish_time      DATETIME(3)             DEFAULT NULL COMMENT '完成时间',
    cancel_time      DATETIME(3)             DEFAULT NULL COMMENT '取消时间',
    version          INT            NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted          TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_by        BIGINT                  DEFAULT NULL,
    update_by        BIGINT                  DEFAULT NULL,
    create_time      DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '下单时间',
    update_time      DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    -- 幂等的数据库兜底：即使 Redis 挂了，同一幂等键也插不进第二条
    UNIQUE KEY uk_order_no (order_no),
    UNIQUE KEY uk_idempotent (idempotent_key),
    -- 我的订单页：WHERE user_id=? AND status=? AND deleted=0 ORDER BY create_time DESC
    KEY idx_user_status_time (user_id, status, deleted, create_time),
    -- 超时关单 job：WHERE status=0 AND expire_time < now() LIMIT 200 —— 这个索引决定 job 会不会拖垮库
    KEY idx_status_expire (status, expire_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单主表';

-- ---------------------------------------------------------------------------
-- 9. 订单明细（商品快照：名称/图/单价必须冗余，商品改价不能改历史订单）
-- ---------------------------------------------------------------------------
CREATE TABLE order_item
(
    id            BIGINT         NOT NULL COMMENT '主键',
    order_id      BIGINT         NOT NULL COMMENT '订单ID',
    order_no      VARCHAR(32)    NOT NULL COMMENT '订单号(冗余，便于按单号直查明细)',
    product_id    BIGINT         NOT NULL COMMENT '商品ID',
    product_name  VARCHAR(128)   NOT NULL COMMENT '商品名称快照',
    product_image VARCHAR(255)            DEFAULT NULL COMMENT '商品主图快照',
    price         DECIMAL(12, 2) NOT NULL COMMENT '成交单价快照',
    quantity      INT            NOT NULL COMMENT '数量',
    total_amount  DECIMAL(12, 2) NOT NULL COMMENT '小计 = price * quantity',
    create_time   DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_order_id (order_id),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单明细表';

-- ---------------------------------------------------------------------------
-- 10. 订单状态流转日志（状态机每次变更留痕，排查纠纷的证据链）
-- ---------------------------------------------------------------------------
CREATE TABLE order_status_log
(
    id          BIGINT      NOT NULL COMMENT '主键',
    order_no    VARCHAR(32) NOT NULL COMMENT '订单号',
    from_status TINYINT              DEFAULT NULL COMMENT '变更前状态(创建时为NULL)',
    to_status   TINYINT     NOT NULL COMMENT '变更后状态',
    operator    VARCHAR(64) NOT NULL COMMENT '操作者: user:123 / admin:1 / system:timeout-job',
    remark      VARCHAR(255)         DEFAULT NULL COMMENT '备注',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_order_no (order_no, create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单状态流转日志表';

-- ---------------------------------------------------------------------------
-- 11. 支付记录（本项目为 MOCK 渠道；表结构按真实支付网关预留）
-- ---------------------------------------------------------------------------
CREATE TABLE payment_record
(
    id             BIGINT         NOT NULL COMMENT '主键',
    order_no       VARCHAR(32)    NOT NULL COMMENT '订单号',
    channel        VARCHAR(16)    NOT NULL DEFAULT 'MOCK' COMMENT '支付渠道: MOCK/ALIPAY/WECHAT',
    trade_no       VARCHAR(64)             DEFAULT NULL COMMENT '渠道流水号',
    amount         DECIMAL(12, 2) NOT NULL COMMENT '支付金额',
    status         TINYINT        NOT NULL DEFAULT 0 COMMENT '状态: 0处理中 1成功 2失败 3已退款',
    idempotent_key VARCHAR(64)             DEFAULT NULL COMMENT '支付幂等键',
    callback_raw   JSON                    DEFAULT NULL COMMENT '回调原文(真实网关排查用)',
    pay_time       DATETIME(3)             DEFAULT NULL COMMENT '支付完成时间',
    create_time    DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time    DATETIME(3)    NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    -- 一单一条支付记录：重复回调靠这个唯一键直接挡在数据库层
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_status_time (status, create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='支付记录表';

-- ---------------------------------------------------------------------------
-- 12. 站内通知（由事务事件在 AFTER_COMMIT 后异步写入）
-- ---------------------------------------------------------------------------
CREATE TABLE notification
(
    id          BIGINT       NOT NULL COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '接收用户',
    type        VARCHAR(32)  NOT NULL COMMENT '类型: ORDER_CREATED/ORDER_PAID/ORDER_CANCELLED/ORDER_TIMEOUT/STOCK_WARN',
    title       VARCHAR(128) NOT NULL COMMENT '标题',
    content     VARCHAR(500)          DEFAULT NULL COMMENT '正文',
    biz_no      VARCHAR(32)           DEFAULT NULL COMMENT '关联业务号(订单号等)',
    read_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '已读: 1是 0否',
    read_time   DATETIME(3)           DEFAULT NULL COMMENT '阅读时间',
    create_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_user_read_time (user_id, read_flag, create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知表';

-- ---------------------------------------------------------------------------
-- 13. 幂等记录（Redis 为主，DB 落一份用于审计与兜底查询）
-- ---------------------------------------------------------------------------
CREATE TABLE idempotent_record
(
    id          BIGINT      NOT NULL COMMENT '主键',
    biz_type    VARCHAR(32) NOT NULL COMMENT '业务类型: CREATE_ORDER/PAY_ORDER',
    biz_key     VARCHAR(64) NOT NULL COMMENT '幂等键(客户端传入)',
    user_id     BIGINT               DEFAULT NULL COMMENT '归属用户',
    result      VARCHAR(255)         DEFAULT NULL COMMENT '首次执行结果(如订单号)，重复请求直接返回它',
    expire_time DATETIME(3) NOT NULL COMMENT '过期时间',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_biz (biz_type, biz_key),
    KEY idx_expire (expire_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='幂等记录表';
