-- =============================================================================
-- V3__seed_users.sql  ——  种子用户（admin / user，密码均为 123456）
--
-- 说明：
--   * BCrypt 密文由 spring-security-crypto 的 BCryptPasswordEncoder(cost=10) 生成，不可逆、可公开存库；
--   * 两个账号用同一密码 123456，故共用同一段密文；
--   * id 用小整数（1/2），与运行期雪花 ID（19 位）区分，和 V2__seed.sql 的约定一致。
-- =============================================================================
INSERT INTO shop_user (id, username, password, nickname, phone, role, status, deleted, create_by, update_by, create_time, update_time)
VALUES (1, 'admin', '$2a$10$P/d8xOUIB5g5lpK41r0aIOW.v5BEAK4C1mJi/D8DFjLnpGDRyaocG', '管理员', '13800000001', 'ADMIN', 1, 0, 0, 0, NOW(3), NOW(3)),
       (2, 'user',  '$2a$10$P/d8xOUIB5g5lpK41r0aIOW.v5BEAK4C1mJi/D8DFjLnpGDRyaocG', '普通用户', '13800000002', 'USER', 1, 0, 0, 0, NOW(3), NOW(3));