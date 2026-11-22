-- =============================================================================
-- 容器首次启动时执行（数据卷为空时才会跑一次）
-- 只负责"建库 + 授权"，建表交给应用启动时的 Flyway —— 这是关键分工：
--   库 = 基础设施（compose 管）    表 = 应用版本化资产（Flyway 管）
-- =============================================================================

CREATE DATABASE IF NOT EXISTS shop_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

-- 独立的测试库：跑 @SpringBootTest 时不会污染开发数据
CREATE DATABASE IF NOT EXISTS shop_test
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;
