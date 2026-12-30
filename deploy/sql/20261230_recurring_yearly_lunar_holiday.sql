-- 循环任务规则表：支持按年重复、按年生成、公历/农历历法及中国法定工作日调休模式
ALTER TABLE `recurring_task`
  MODIFY COLUMN `repeat_type` TINYINT NOT NULL COMMENT '任务周期：1-每天 2-工作日 3-每周指定日 4-每月指定日 5-每年指定日',
  MODIFY COLUMN `repeat_days` VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'WEEKLY存1~7(1=周一)，MONTHLY存1~31或L(月末)，YEARLY存MM-DD或MM-L，逗号分隔',
  MODIFY COLUMN `generate_cycle` TINYINT NOT NULL DEFAULT 2 COMMENT '创建周期：1-按天 2-按周 3-按月 4-按年',
  ADD COLUMN `calendar_type` TINYINT NOT NULL DEFAULT 0 COMMENT '历法类型：0-公历 1-农历（仅每月/每年有效）' AFTER `repeat_days`,
  ADD COLUMN `workday_mode` TINYINT NOT NULL DEFAULT 1 COMMENT '工作日模式（仅repeat_type=2有效）：0-仅周一至周五 1-中国法定工作日（含节假日调休）' AFTER `calendar_type`;
