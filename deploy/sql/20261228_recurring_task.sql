-- 1. 新建循环任务规则表
CREATE TABLE `recurring_task` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `plan_id` BIGINT NOT NULL COMMENT '关联计划ID',
  `title` VARCHAR(128) NOT NULL COMMENT '任务标题模板',
  `content` TEXT COMMENT '默认任务内容模板（Markdown）',
  `repeat_type` TINYINT NOT NULL COMMENT '任务周期：1-每天 2-工作日 3-每周指定日 4-每月指定日',
  `repeat_interval` INT NOT NULL DEFAULT 1 COMMENT '周期步长（如每2天/每2周/每2月）',
  `repeat_days` VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'WEEKLY存1~7(1=周一)，MONTHLY存1~31或L(月末)，逗号分隔',
  `schedule_time_of_day` VARCHAR(5) NOT NULL DEFAULT '' COMMENT '日程时间HH:mm，留空则仅生成待办不排日程',
  `remind_enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否开启日程提醒：1-开启(reminded=0) 0-关闭(reminded=1)',
  `generate_cycle` TINYINT NOT NULL DEFAULT 2 COMMENT '创建周期：1-按天 2-按周 3-按月',
  `timezone` VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai' COMMENT '用户时区',
  `start_date` INT NOT NULL COMMENT '生效开始日期 YYYYMMDD',
  `end_date` INT NOT NULL DEFAULT 0 COMMENT '生效结束日期 YYYYMMDD，0表示永久',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '规则状态：1-启用 0-暂停',
  `last_generated_date` INT NOT NULL DEFAULT 0 COMMENT '已生成覆盖到的最远日期 YYYYMMDD',
  `c_t` BIGINT NOT NULL COMMENT '创建时间戳（毫秒）',
  `u_t` BIGINT NOT NULL COMMENT '更新时间戳（毫秒）',
  `d_t` BIGINT NOT NULL DEFAULT 0 COMMENT '删除时间戳（毫秒）',
  `is_deleted` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '软删除标记',
  PRIMARY KEY (`id`),
  KEY `idx_user_plan` (`user_id`, `plan_id`, `is_deleted`),
  KEY `idx_scan` (`status`, `is_deleted`, `last_generated_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='循环任务规则表';

-- 2. task 表增加循环来源与发生日期唯一约束
ALTER TABLE `task`
  ADD COLUMN `recurring_id` BIGINT NULL DEFAULT NULL COMMENT '来源循环任务规则ID' AFTER `plan_id`,
  ADD COLUMN `occurrence_date` INT NULL DEFAULT NULL COMMENT '循环实例发生日期 YYYYMMDD' AFTER `recurring_id`,
  ADD UNIQUE KEY `uk_recurring_occurrence` (`recurring_id`, `occurrence_date`),
  ADD KEY `idx_recurring_id` (`recurring_id`);
