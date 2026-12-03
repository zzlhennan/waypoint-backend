package com.zzl.waypointbackend.along.controller;

import com.zzl.waypointbackend.along.dto.AlongQuery;
import com.zzl.waypointbackend.along.service.AlongService;
import com.zzl.waypointbackend.along.vo.AlongResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 沿途 POI 推荐。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/along")
public class AlongController {

    private final AlongService alongService;

    /** 沿途搜索 POI：GET /along/search?city=...&start=...&end=...&keyword=... */
    @GetMapping("/search")
    public AlongResponse along(@Validated AlongQuery query) {
        return alongService.along(query);
    }

    /** 静态图代理：GET /along/staticmap?token=xxx，返回 PNG 二进制流 */
    @GetMapping("/staticmap")
    public ResponseEntity<byte[]> staticmap(@RequestParam String token) {
        return alongService.staticmap(token);
    }
}