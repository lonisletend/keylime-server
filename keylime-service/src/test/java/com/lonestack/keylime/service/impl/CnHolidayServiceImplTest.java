package com.lonestack.keylime.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDate;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CnHolidayServiceImplTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Test
    void isChinaWorkday_readsOverrideFromRedisCache() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(CnHolidayServiceImpl.REDIS_KEY_PREFIX + "2028"))
                .thenReturn("{\"2028-01-03\":true,\"2028-01-29\":false}");

        CnHolidayServiceImpl service = new CnHolidayServiceImpl(stringRedisTemplate, new ObjectMapper());
        service.setSyncEnabled(false);

        // 2028-01-03 (周一) 缓存标记为放假 -> 非工作日
        assertFalse(service.isChinaWorkday(LocalDate.of(2028, 1, 3)));
        // 2028-01-29 (周六) 缓存标记为调休补班 -> 工作日
        assertTrue(service.isChinaWorkday(LocalDate.of(2028, 1, 29)));
        // 未在缓存中的常规周一 -> 工作日；常规周日 -> 非工作日
        assertTrue(service.isChinaWorkday(LocalDate.of(2028, 1, 10)));
        assertFalse(service.isChinaWorkday(LocalDate.of(2028, 1, 9)));
    }

    @Test
    void isChinaWorkday_fallsBackToBuiltinAndSeedsRedisWhenCacheMiss() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(CnHolidayServiceImpl.REDIS_KEY_PREFIX + "2027")).thenReturn(null);

        CnHolidayServiceImpl service = new CnHolidayServiceImpl(stringRedisTemplate, new ObjectMapper());
        service.setSyncEnabled(false);

        // 2027-01-01 元旦放假，2027-01-31 周日春节调休补班
        assertFalse(service.isChinaWorkday(LocalDate.of(2027, 1, 1)));
        assertTrue(service.isChinaWorkday(LocalDate.of(2027, 1, 31)));

        verify(valueOperations).set(
                eq(CnHolidayServiceImpl.REDIS_KEY_PREFIX + "2027"),
                anyString(),
                anyLong(),
                eq(TimeUnit.DAYS)
        );
    }
}
