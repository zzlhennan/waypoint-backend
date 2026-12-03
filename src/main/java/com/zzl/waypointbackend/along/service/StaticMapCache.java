package com.zzl.waypointbackend.along.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 静态图临时缓存：search 跑完把 polyline/起终点/POI 坐标存这里，
 * /along/staticmap?token=xxx 再取出来拼高德静态图 URL。
 *
 * <p>MVP 自用：ConcurrentHashMap + 5 分钟过期，不引 Caffeine。
 * 取完即删（一次性），减少内存占用。
 */
@Component
public class StaticMapCache {

    /** 过期时间：5 分钟 */
    private static final long EXPIRE_MILLIS = 5 * 60 * 1000;

    /** token → 缓存项 */
    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    /**
     * 存入一份静态图数据，返回 token。
     */
    public String put(StaticMapData data) {
        String token = UUID.randomUUID().toString().replace("-", "");
        store.put(token, new Entry(System.currentTimeMillis() + EXPIRE_MILLIS, data));
        return token;
    }

    /**
     * 取缓存并删除（一次性）。过期或不存在返回 null。
     */
    public StaticMapData take(String token) {
        if (token == null) return null;
        Entry entry = store.remove(token);
        if (entry == null) return null;
        if (System.currentTimeMillis() > entry.expireAt) return null;
        return entry.data;
    }

    private record Entry(long expireAt, StaticMapData data) {
    }

    /**
     * 静态图所需的全部坐标数据。
     *
     * @param polyline  主路线坐标串（"经度,纬度;经度,纬度;..."，已抽稀）
     * @param startPoint 起点坐标 "经度,纬度"
     * @param endPoint   终点坐标 "经度,纬度"
     * @param pois      Top POI 列表（name + "经度,纬度"），最多 8 个
     */
    public record StaticMapData(String polyline,
                                String startPoint,
                                String endPoint,
                                List<PoiOnMap> pois) {

        public record PoiOnMap(String name, String location) {
        }
    }
}