package com.zzl.waypointbackend.along.service;

import com.zzl.waypointbackend.along.dto.AlongQuery;
import com.zzl.waypointbackend.along.vo.AlongResponse;
import org.springframework.http.ResponseEntity;

/**
 * 沿途 POI 推荐：编排 定位 → 路线 → 采样 → 周边搜 → 去重 → 算距离 → 硬过滤 → 排序 TopN。
 */
public interface AlongService {

    AlongResponse along(AlongQuery query);

    /**
     * 静态图代理：取缓存坐标 → 拼高德 URL（带 key）→ 请求高德图片 → 返回 PNG 二进制。
     */
    ResponseEntity<byte[]> staticmap(String token);
}