package com.lonestack.keylime.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lonestack.keylime.service.CnHolidayService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class CnHolidayServiceImpl implements CnHolidayService {

    static final String REDIS_KEY_PREFIX = "keylime:holiday:cn:";
    private static final long LOCAL_CACHE_TTL_MS = TimeUnit.HOURS.toMillis(6);
    private static final long EMPTY_RETRY_TTL_MS = TimeUnit.HOURS.toMillis(1);

    private static final ObjectMapper SHARED_MAPPER = new ObjectMapper();
    private static final ConcurrentHashMap<Integer, Map<LocalDate, Boolean>> BUILTIN_CACHE = new ConcurrentHashMap<>();

    private static final List<String> DEFAULT_SYNC_URLS = List.of(
            "https://cdn.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
            "https://fastly.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
            "https://raw.githubusercontent.com/NateScarlet/holiday-cn/master/%d.json"
    );

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ConcurrentHashMap<Integer, CachedYear> localCache = new ConcurrentHashMap<>();

    @Value("${keylime.holiday.sync-enabled:true}")
    private boolean syncEnabled = true;

    @Value("${keylime.holiday.cache-ttl-days:30}")
    private long cacheTtlDays = 30;

    @Value("${keylime.holiday.sync-urls:}")
    private String configuredSyncUrls = "";

    @Autowired
    public CnHolidayServiceImpl(@Autowired(required = false) StringRedisTemplate stringRedisTemplate,
                                @Autowired(required = false) ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper != null ? objectMapper : SHARED_MAPPER;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * 供纯计算器或离线单元测试使用的内置节假日静态查表（classpath:holidays/{year}.json）。
     */
    public static Boolean lookupBuiltinOffDay(LocalDate date) {
        if (date == null) return null;
        Map<LocalDate, Boolean> map = BUILTIN_CACHE.computeIfAbsent(date.getYear(), CnHolidayServiceImpl::loadBuiltinYearMap);
        return map.get(date);
    }

    @Override
    public Boolean getOffDayOverride(LocalDate date) {
        if (date == null) {
            return null;
        }
        Map<LocalDate, Boolean> yearMap = getYearMap(date.getYear());
        return yearMap.get(date);
    }

    @Override
    public boolean isChinaWorkday(LocalDate date) {
        if (date == null) {
            return false;
        }
        Boolean offDay = getOffDayOverride(date);
        if (offDay != null) {
            return !offDay;
        }
        DayOfWeek dow = date.getDayOfWeek();
        return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    @Override
    public int syncYear(int year) {
        if (!syncEnabled) {
            return 0;
        }
        Map<LocalDate, Boolean> remoteMap = fetchRemoteYearMap(year);
        if (remoteMap != null && !remoteMap.isEmpty()) {
            writeRedis(year, remoteMap, Math.max(1L, cacheTtlDays));
            putLocalCache(year, remoteMap, LOCAL_CACHE_TTL_MS);
            return remoteMap.size();
        }
        return 0;
    }

    @Override
    public void syncUpcomingYears() {
        int currentYear = LocalDate.now(ZoneId.of(RecurringTaskDateCalculator.DEFAULT_TIMEZONE)).getYear();
        syncOrSeedYear(currentYear);
        syncOrSeedYear(currentYear + 1);
    }

    void setSyncEnabled(boolean syncEnabled) {
        this.syncEnabled = syncEnabled;
    }

    private void syncOrSeedYear(int year) {
        int synced = syncYear(year);
        if (synced > 0) {
            return;
        }
        // 远程不可用时，若 Redis 尚无该年数据，则用内置底稿预热缓存
        Map<LocalDate, Boolean> redisMap = readRedis(year);
        if (redisMap != null && !redisMap.isEmpty()) {
            putLocalCache(year, redisMap, LOCAL_CACHE_TTL_MS);
            return;
        }
        Map<LocalDate, Boolean> builtin = loadBuiltinYearMap(year);
        if (!builtin.isEmpty()) {
            writeRedis(year, builtin, Math.min(Math.max(1L, cacheTtlDays), 7L));
            putLocalCache(year, builtin, LOCAL_CACHE_TTL_MS);
        }
    }

    private Map<LocalDate, Boolean> getYearMap(int year) {
        long now = System.currentTimeMillis();
        CachedYear cached = localCache.get(year);
        if (cached != null && now < cached.expireAtMs) {
            return cached.data;
        }

        // 1. 优先读 Redis
        Map<LocalDate, Boolean> redisMap = readRedis(year);
        if (redisMap != null && !redisMap.isEmpty()) {
            putLocalCache(year, redisMap, LOCAL_CACHE_TTL_MS);
            return redisMap;
        }

        // 2. Redis 未命中时实时同步远程数据源并回写 Redis（长 TTL）
        if (syncEnabled) {
            Map<LocalDate, Boolean> remoteMap = fetchRemoteYearMap(year);
            if (remoteMap != null && !remoteMap.isEmpty()) {
                writeRedis(year, remoteMap, Math.max(1L, cacheTtlDays));
                putLocalCache(year, remoteMap, LOCAL_CACHE_TTL_MS);
                return remoteMap;
            }
        }

        // 3. 远程未发布或网络异常时，回退至内置离线 JSON
        Map<LocalDate, Boolean> builtin = loadBuiltinYearMap(year);
        if (!builtin.isEmpty()) {
            writeRedis(year, builtin, Math.min(Math.max(1L, cacheTtlDays), 7L));
            putLocalCache(year, builtin, LOCAL_CACHE_TTL_MS);
            return builtin;
        }

        // 4. 尚无该年数据时短暂缓存空表，避免同批计算反复请求远端
        putLocalCache(year, Collections.emptyMap(), EMPTY_RETRY_TTL_MS);
        return Collections.emptyMap();
    }

    private void putLocalCache(int year, Map<LocalDate, Boolean> map, long ttlMs) {
        localCache.put(year, new CachedYear(Collections.unmodifiableMap(map), System.currentTimeMillis() + ttlMs));
    }

    private Map<LocalDate, Boolean> readRedis(int year) {
        if (stringRedisTemplate == null) {
            return null;
        }
        try {
            String raw = stringRedisTemplate.opsForValue().get(REDIS_KEY_PREFIX + year);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return deserializeCompactMap(raw, objectMapper);
        } catch (Exception e) {
            log.warn("Failed to read China holiday cache from Redis for year {}: {}", year, e.getMessage());
            return null;
        }
    }

    private void writeRedis(int year, Map<LocalDate, Boolean> map, long ttlDays) {
        if (stringRedisTemplate == null || map == null || map.isEmpty()) {
            return;
        }
        try {
            String json = serializeCompactMap(map, objectMapper);
            stringRedisTemplate.opsForValue().set(REDIS_KEY_PREFIX + year, json, ttlDays, TimeUnit.DAYS);
        } catch (Exception e) {
            log.warn("Failed to write China holiday cache to Redis for year {}: {}", year, e.getMessage());
        }
    }

    private Map<LocalDate, Boolean> fetchRemoteYearMap(int year) {
        List<String> templates = resolveSyncUrlTemplates();
        for (String template : templates) {
            String url = template.contains("%d")
                    ? String.format(template, year)
                    : template.replace("{year}", String.valueOf(year));
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(8))
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200 || response.body() == null || response.body().isBlank()) {
                    continue;
                }
                Map<LocalDate, Boolean> parsed = parseHolidayCnJson(response.body(), year, objectMapper);
                if (!parsed.isEmpty()) {
                    log.info("Synced {} China holiday entries for year {} from {}", parsed.size(), year, url);
                    return parsed;
                }
            } catch (Exception e) {
                log.debug("Failed to fetch China holiday data for year {} from {}: {}", year, url, e.getMessage());
            }
        }
        return null;
    }

    private List<String> resolveSyncUrlTemplates() {
        if (configuredSyncUrls == null || configuredSyncUrls.trim().isEmpty()) {
            return DEFAULT_SYNC_URLS;
        }
        List<String> list = new ArrayList<>();
        for (String part : configuredSyncUrls.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list.isEmpty() ? DEFAULT_SYNC_URLS : list;
    }

    private static Map<LocalDate, Boolean> loadBuiltinYearMap(int year) {
        String resourcePath = "holidays/" + year + ".json";
        try (InputStream is = CnHolidayServiceImpl.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                return Collections.emptyMap();
            }
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseHolidayCnJson(json, year, SHARED_MAPPER);
        } catch (Exception e) {
            log.warn("Failed to load built-in holiday resource {}: {}", resourcePath, e.getMessage());
            return Collections.emptyMap();
        }
    }

    static Map<LocalDate, Boolean> parseHolidayCnJson(String json, int expectedYear, ObjectMapper mapper) {
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode days = root.path("days");
            if (!days.isArray() || days.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<LocalDate, Boolean> result = new HashMap<>(days.size() * 2);
            for (JsonNode item : days) {
                String dateStr = item.path("date").asText("");
                if (dateStr.isEmpty()) continue;
                LocalDate date = LocalDate.parse(dateStr);
                if (expectedYear > 0 && date.getYear() != expectedYear) {
                    continue;
                }
                boolean isOffDay = item.path("isOffDay").asBoolean(true);
                result.put(date, isOffDay);
            }
            return Collections.unmodifiableMap(result);
        } catch (Exception e) {
            log.warn("Failed to parse China holiday JSON: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    static String serializeCompactMap(Map<LocalDate, Boolean> map, ObjectMapper mapper) throws Exception {
        Map<String, Boolean> sorted = new TreeMap<>();
        for (Map.Entry<LocalDate, Boolean> entry : map.entrySet()) {
            sorted.put(entry.getKey().toString(), entry.getValue());
        }
        return mapper.writeValueAsString(sorted);
    }

    static Map<LocalDate, Boolean> deserializeCompactMap(String json, ObjectMapper mapper) throws Exception {
        Map<String, Boolean> raw = mapper.readValue(json, new TypeReference<>() {});
        if (raw == null || raw.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<LocalDate, Boolean> result = new HashMap<>(raw.size() * 2);
        for (Map.Entry<String, Boolean> entry : raw.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                result.put(LocalDate.parse(entry.getKey()), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(result);
    }

    private record CachedYear(Map<LocalDate, Boolean> data, long expireAtMs) {
    }
}
