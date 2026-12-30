package com.lonestack.keylime.service;

import java.time.LocalDate;

public interface CnHolidayService {

    /**
     * 查询某天在中国法定节假日调休安排中的覆盖状态：
     * - Boolean.TRUE：法定节假日/放假（非工作日）
     * - Boolean.FALSE：调休补班（工作日，即使为周六/周日）
     * - null：无特殊调休安排，按常规周一至周五判断
     */
    Boolean getOffDayOverride(LocalDate date);

    /**
     * 判断某天是否为中国法定工作日（跳过法定节假日，包含调休补班周末）。
     */
    boolean isChinaWorkday(LocalDate date);

    /**
     * 从远程数据源同步指定年份的中国法定节假日安排并写入 Redis 缓存。
     *
     * @return 同步写入的日期条目数，未获取到或失败返回 0
     */
    int syncYear(int year);

    /**
     * 启动或定时检查时同步当前年份与下一年份的节假日数据到 Redis。
     */
    void syncUpcomingYears();
}
