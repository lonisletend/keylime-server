-- 1. task 表增加提醒防重标记与复合索引
ALTER TABLE `task`
  ADD COLUMN `reminded` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已推送日程提醒：0-未提醒 1-已提醒' AFTER `schedule_time`,
  ADD INDEX `idx_task_reminder` (`status`, `is_deleted`, `reminded`, `schedule_time`);

-- 2. 新建用户 Web Push 设备订阅表
CREATE TABLE `user_push_subscription` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `endpoint` VARCHAR(1024) NOT NULL COMMENT 'Push Service 订阅地址',
  `endpoint_hash` CHAR(64) NOT NULL COMMENT 'endpoint 的 SHA-256 十六进制摘要',
  `p256dh` VARCHAR(255) NOT NULL COMMENT '客户端公钥（Base64URL）',
  `auth` VARCHAR(255) NOT NULL COMMENT '认证密钥（Base64URL）',
  `device_name` VARCHAR(128) NOT NULL DEFAULT '' COMMENT '设备标识（如 iPhone Safari PWA / Linux Chrome）',
  `c_t` BIGINT NOT NULL COMMENT '创建时间戳（毫秒）',
  `u_t` BIGINT NOT NULL COMMENT '更新时间戳（毫秒）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_endpoint_hash` (`endpoint_hash`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户 Web Push 设备订阅表';
