package com.zzl.waypointbackend.along.service.impl;

import com.zzl.waypointbackend.along.dto.AlongQuery;
import com.zzl.waypointbackend.along.dto.PoiCandidate;
import com.zzl.waypointbackend.common.dto.Point;
import com.zzl.waypointbackend.along.service.AlongService;
import com.zzl.waypointbackend.along.service.StaticMapCache;
import com.zzl.waypointbackend.along.service.StaticMapCache.StaticMapData;
import com.zzl.waypointbackend.along.service.StaticMapCache.StaticMapData.PoiOnMap;
import com.zzl.waypointbackend.along.vo.AlongResponse;
import com.zzl.waypointbackend.along.vo.PoiItem;
import com.zzl.waypointbackend.common.exception.BizException;
import com.zzl.waypointbackend.config.AlongProperties;
import com.zzl.waypointbackend.config.AmapProperties;
import com.zzl.waypointbackend.feignclient.AmapClient;
import com.zzl.waypointbackend.feignclient.dto.AmapV5PoiResponse;
import com.zzl.waypointbackend.feignclient.dto.AmapV5RouteResponse;
import com.zzl.waypointbackend.feignclient.dto.AmapV5TransitResponse;
import com.zzl.waypointbackend.utils.DetourCalculator;
import com.zzl.waypointbackend.utils.dict.DictUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * AlongService 实现：并发采集（3 线程池打满免费版 3 QPS），去重前置 + 距离附着计算。
 */
@Service
@RequiredArgsConstructor
public class AlongServiceImpl implements AlongService {

    private static final String SHOW_FIELDS_POLYLINE = "polyline";
    private static final String SHOW_FIELDS_BUSINESS = "business";

    /** 每个采集线程发 around 前的节流（ms）：把单 key 压到 ~2.8 QPS，避免触发 10021 */
    private static final long COLLECT_THROTTLE_MS = 150;

    private final AmapClient amapClient;
    private final AlongProperties alongProperties;
    private final ExecutorService collectExecutor;
    private final StaticMapCache staticMapCache;
    private final AmapProperties amapProperties;

    @Override
    public AlongResponse along(AlongQuery query) {
        // 入参覆盖配置：mode/topN/radius 不传时用默认值
        // topN=0 表示「全部」（不截取）；不传用配置 along.top-n（默认 0）
        String mode = query.getMode() != null ? query.getMode() : "driving";
        int topN = query.getTopN() != null ? query.getTopN() : alongProperties.topN();
        int radius = query.getRadius() != null ? query.getRadius() : alongProperties.searchRadiusMeters();

        // ① 定位起点、终点
        Point start = locate(query.getStart(), query.getCity(), "起点");
        Point end = locate(query.getEnd(), query.getCity(), "终点");

        // ②③ 路线规划 + 采样：transit 用公交站点当采样点，其他方式沿折线等距采样
        List<Point> samples;
        List<Point> route = null;
        // 从一开始就是可变 ArrayList，后面直接 add（避免 List.of() 不可变导致 add 抛异常）
        List<AlongResponse.WarningItem> warnings = new ArrayList<>();
        if ("transit".equals(mode)) {
            TransitExtract extract = extractTransitStops(start, end, query);
            samples = extract.stops();
            warnings.addAll(extract.warnings());
        } else {
            route = routeByMode(mode, start, end, query.getStrategy());
            if (route.size() < 2) {
                throw BizException.upstream("路线规划返回为空，请稍后重试");
            }
            samples = DetourCalculator.sampleRoute(route, alongProperties.sampleIntervalMeters());
        }

        // ④ 并发采集：3 线程池打满 3 QPS。每个 POI 过 ConcurrentHashMap.putIfAbsent 去重闸门，
        //   抢到的线程立刻用已有折线算距离（距离附着计算，transit 模式用 around 返回的站点距离）。
        // category（分类名）经 DictUtils 翻译成 types 编码；查不到为 null → 纯 keyword 模糊搜
        boolean isTransit = "transit".equals(mode);
        String types = DictUtils.getValue(DictUtils.TYPE_POI_CATEGORY, query.getCategory());
        Map<String, PoiCandidate> candidates = new ConcurrentHashMap<>();
        // 采集失败的采样点（重试后仍失败），最后合并到 warnings 提示用户
        List<String> collectFailures = new ArrayList<>();
        collectFailures.addAll(collectAll(samples, query.getKeyword(), types, radius, route, isTransit, candidates));

        // ④.2 仅当全程没搜到任何候选时，用 retry 半径整体补搜一轮
        if (candidates.isEmpty()) {
            collectFailures.addAll(collectAll(samples, query.getKeyword(), types,
                    alongProperties.searchRadiusRetryMeters(), route, isTransit, candidates));
        }

        // ⑥ 硬过滤：transit 不过滤（around 已按 radius 限定范围），其他按"到折线距离"过滤
        List<PoiCandidate> filtered = candidates.values().stream()
                .filter(c -> isTransit
                        || c.getDistanceToRouteMeters() <= alongProperties.maxDetourMeters())
                .toList();

        if (filtered.isEmpty()) {
            throw BizException.notFound("沿途 " + alongProperties.maxDetourMeters() + " 米内没找到 " + query.getKeyword());
        }

        // ⑥.1 给每个候选截 secondaryType（无论是否带 category，前端本地 tab 过滤都要用）
        for (PoiCandidate c : filtered) {
            String[] parts = c.getType() != null ? c.getType().split(";") : null;
            c.setSecondaryType((parts != null && parts.length >= 2) ? parts[1].trim() : null);
        }

        // ⑦ 统计二级分类 + 动态学习（硬过滤后、topN 截取前，统计基于全集不受 topN 影响）
        // 仅在本次请求不带 category 过滤时才返回 categories（避免 tab 被过滤后的小集合冲掉）
        List<AlongResponse.CategoryCount> categoryCounts = null;
        if (query.getCategory() == null || query.getCategory().isBlank()) {
            categoryCounts = countAndLearnCategories(filtered);
        }

        // ⑧ 按距离升序；topN 为 null（前端选"全部"）时不截取
        // 排序：transit 按"到站点距离"升序，其他按"到折线距离"升序
        List<PoiCandidate> sorted = filtered.stream()
                .sorted((a, b) -> isTransit
                        ? Double.compare(a.getDistanceToStopMeters(), b.getDistanceToStopMeters())
                        : Double.compare(a.getDistanceToRouteMeters(), b.getDistanceToRouteMeters()))
                .toList();
        List<PoiCandidate> topList = topN > 0 ? sorted.stream().limit(topN).toList() : sorted;

        // 把采集失败的采样点（限流重试后仍失败）转成 warning，追加到 warnings
        if (!collectFailures.isEmpty()) {
            warnings.add(new AlongResponse.WarningItem(
                    "部分采样点搜索受限", "提示",
                    collectFailures.size() + " 个采样点搜索失败，结果可能不全"));
        }

        // 收集静态图数据（polyline 抽稀 + 起终点 + Top 8 POI），缓存并生成 URL
        // 公交模式 route=null，用站点列表 samples 连折线
        String staticMapUrl = buildStaticMapUrl(route != null ? route : samples,
                start, end, topList, isTransit);

        return buildResponse(query, mode, topList, categoryCounts, warnings, staticMapUrl);
    }

    /**
     * 收集静态图所需坐标，存缓存，返回代理接口 URL。
     * 非 transit：route 是真实折线，点多需抽稀（最多约 50 点）防 URL 超长；
     * transit：传进来的是公交站点（本来就稀），全量拼接不抽稀。
     */
    private String buildStaticMapUrl(List<Point> route, Point start, Point end,
                                     List<PoiCandidate> topList, boolean isTransit) {
        String polyline = "";
        if (route != null && route.size() >= 2) {
            // 公交站点全量；其他模式每 N 个取 1 个（最多约 50 点）
            int step = isTransit ? 1 : Math.max(1, route.size() / 50);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < route.size(); i += step) {
                if (sb.length() > 0) sb.append(';');
                Point p = route.get(i);
                sb.append(p.longitude()).append(',').append(p.latitude());
            }
            polyline = sb.toString();
        }
        // Top 8 POI
        List<PoiOnMap> pois = topList.stream()
                .limit(8)
                .map(c -> new PoiOnMap(c.getName(), c.getLocation()))
                .toList();

        StaticMapData data = new StaticMapData(
                polyline,
                toAmapLocation(start),
                toAmapLocation(end),
                pois);
        String token = staticMapCache.put(data);
        return "/along/staticmap?token=" + token;
    }

    /**
     * 静态图代理实现：取缓存 → 拼高德 URL（带 key）→ 请求高德 PNG → 返回二进制。
     */
    @Override
    public ResponseEntity<byte[]> staticmap(String token) {
        StaticMapData data = staticMapCache.take(token);
        if (data == null) {
            throw BizException.notFound("静态图已过期，请重新搜索");
        }

        // markers：起终点 A 蓝、B 红 + Top POI 橙色数字标（1-8，对号入座旁边列表）
        StringBuilder markers = new StringBuilder("mid,0x0000FF,A:" + data.startPoint())
                .append("|mid,0xFF0000,B:").append(data.endPoint());
        List<PoiOnMap> pois = data.pois();
        if (pois != null && !pois.isEmpty()) {
            for (int i = 0; i < pois.size(); i++) {
                markers.append("|mid,0xFF8800,").append(i + 1).append(':')
                       .append(pois.get(i).location());
            }
        }
        // 主路线 paths（蓝色 5px）
        String paths = (data.polyline() != null && !data.polyline().isBlank())
                ? "5,0x0000FF,1,,:" + data.polyline() : null;

        byte[] png = amapClient.staticmap("750*300", "1", markers.toString(), paths, null,
                amapProperties.staticMapKey());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE)
                .cacheControl(CacheControl.noStore())
                .body(png);
    }

    /**
     * 统计硬过滤后候选的二级分类 count，同时把新分类 learn 进 DictUtils。
     *
     * <p>二级分类 = typecode 前 4 位（如 "050501" → "0505"）+ type 第二级中文（如 "餐饮服务;咖啡厅" → "咖啡厅"）。
     * 同时把截取好的 secondaryType 设回 candidate，供 buildResponse 透传给前端本地过滤。
     * typecode/type 缺失的候选跳过统计（不影响 result 本身）。
     *
     * @return 按 count 降序的分类统计列表
     */
    private List<AlongResponse.CategoryCount> countAndLearnCategories(List<PoiCandidate> filtered) {
        // label → count（LinkedHashMap 保持首次出现顺序，最后按 count 排序）
        Map<String, Integer> countMap = new LinkedHashMap<>();
        for (PoiCandidate c : filtered) {
            // secondaryType 已在 ⑥.1 统一截取，这里直接用 c.getSecondaryType()
            String label = c.getSecondaryType();
            String value = (c.getTypecode() != null && c.getTypecode().length() >= 4)
                    ? c.getTypecode().substring(0, 4) : null;
            if (label == null || label.isEmpty() || value == null) {
                continue;
            }
            // 把新分类 learn 进 DictUtils（已存在跳过）
            DictUtils.learn(DictUtils.TYPE_POI_CATEGORY, label, value);
            countMap.merge(label, 1, Integer::sum);
        }
        return countMap.entrySet().stream()
                .map(e -> new AlongResponse.CategoryCount(e.getKey(), e.getValue()))
                .sorted((a, b) -> Integer.compare(b.getCount(), a.getCount()))
                .toList();
    }

    /**
     * ① 定位：地名 → 坐标，取 pois[0].location。
     * 区分两类失败：高德调用本身失败(502) vs 高德成功但查不到地名(400)。
     */
    private Point locate(String name, String city, String label) {
        AmapV5PoiResponse resp = amapClient.searchText(name, city, Boolean.TRUE);
        if (isFailure(resp)) {
            // status != "1"：key 错/限流/高德内部错 → 外部服务故障，不是用户地名的问题
            throw BizException.upstream("地图服务暂时不可用");
        }
        if (resp.getPois() == null || resp.getPois().isEmpty()) {
            // status=1 但 pois 空：地名查不到 → 入参问题
            throw BizException.badRequest("找不到" + label + "：" + name);
        }
        return parsePoint(resp.getPois().get(0).getLocation());
    }

    /** ② 按 mode 调对应路径接口；strategy 仅 driving 透传，walking/bicycling 无此参数 */
    private List<Point> routeByMode(String mode, Point start, Point end, Integer strategy) {
        String origin = toAmapLocation(start);
        String destination = toAmapLocation(end);
        AmapV5RouteResponse resp = switch (mode) {
            case "walking" -> amapClient.walking(origin, destination, SHOW_FIELDS_POLYLINE);
            case "bicycling" -> amapClient.bicycling(origin, destination, SHOW_FIELDS_POLYLINE);
            default -> amapClient.driving(origin, destination, strategy, SHOW_FIELDS_POLYLINE);
        };
        if (isFailure(resp)) {
            throw BizException.upstream("路线规划失败，请稍后重试");
        }
        return resp.getRoutePoints();
    }

    /**
     * 公交模式：从高德公交方案提取站点坐标作为采样点，顺带收集运营警告。
     *
     * <p>只取 transits[0]（第一个推荐方案），遍历 segments[].bus.buslines[]，
     * 收集 departure_stop / arrival_stop / via_stops 的坐标，按站点名去重（换乘站只搜一次）。
     * 同时收集 bustimetag≠0 且 bus_time_tips 非空的线路警告，按线路 id 去重。
     *
     * @param query 含 citycode（必填）、date/time（可选）
     */
    private TransitExtract extractTransitStops(Point start, Point end, AlongQuery query) {
        if (query.getCitycode() == null || query.getCitycode().isBlank()) {
            throw BizException.badRequest("公交方式需要 citycode，请先在城市联想弹窗中选中城市");
        }
        // time 格式转换：前端 "08:30" → 高德 "8-30"
        String timeAmap = convertTime(query.getTime());
        AmapV5TransitResponse resp = amapClient.transit(
                toAmapLocation(start), toAmapLocation(end),
                query.getCitycode(), query.getCitycode(),   // 同城：city1=city2
                query.getDate(), timeAmap);
        if (isFailure(resp)) {
            throw BizException.upstream("公交路线规划失败，请稍后重试");
        }
        if (resp.getRoute() == null
                || resp.getRoute().getTransits() == null
                || resp.getRoute().getTransits().isEmpty()) {
            throw BizException.notFound("未找到公交路线，请换个起点/终点");
        }

        // 按站点名去重收集坐标；按线路 id 去重收集警告
        Map<String, Point> stopMap = new LinkedHashMap<>();
        Map<String, AlongResponse.WarningItem> warningMap = new LinkedHashMap<>();
        AmapV5TransitResponse.Transit transit = resp.getRoute().getTransits().get(0);
        if (transit.getSegments() != null) {
            for (AmapV5TransitResponse.Segment seg : transit.getSegments()) {
                if (seg.getBus() == null || seg.getBus().getBuslines() == null) continue;
                for (AmapV5TransitResponse.BusLine line : seg.getBus().getBuslines()) {
                    // 按乘车顺序：上车站 → 途经站 → 下车站（否则地图折线会来回穿插）
                    addStop(stopMap, line.getDeparture_stop());
                    if (line.getVia_stops() != null) {
                        for (AmapV5TransitResponse.Stop via : line.getVia_stops()) {
                            addStop(stopMap, via);
                        }
                    }
                    addStop(stopMap, line.getArrival_stop());
                    collectWarning(warningMap, line);
                }
            }
        }
        return new TransitExtract(new ArrayList<>(stopMap.values()),
                new ArrayList<>(warningMap.values()));
    }

    /**
     * 收集线路运营警告：仅 bustimetag≠0 且 bus_time_tips 非空才收，按线路 id 去重。
     */
    private void collectWarning(Map<String, AlongResponse.WarningItem> map,
                                AmapV5TransitResponse.BusLine line) {
        String tag = line.getBustimetag();
        String tips = line.getBus_time_tips();
        if (tag == null || "0".equals(tag)) return;          // 正常不收
        if (tips == null || tips.isBlank()) return;          // 没 tips 不收（避免空提示）
        String lineId = line.getId() != null ? line.getId() : line.getName();
        if (map.containsKey(lineId)) return;                 // 按 id 去重
        // tag 是 value（"2"），要查 label（"停运"）→ 用 getLabel
        String label = DictUtils.getLabel(DictUtils.TYPE_BUSTIMETAG_LABEL, tag);
        map.put(lineId, new AlongResponse.WarningItem(line.getName(), label, tips));
    }

    /** extractTransitStops 的返回载体：采样站点 + 运营警告 */
    private record TransitExtract(List<Point> stops, List<AlongResponse.WarningItem> warnings) {
    }

    /** 把公交站点加入采样点 map（按站名去重） */
    private void addStop(Map<String, Point> map, AmapV5TransitResponse.Stop stop) {
        if (stop == null || stop.getName() == null || stop.getLocation() == null) return;
        String[] xy = stop.getLocation().split(",");
        if (xy.length != 2) return;
        map.putIfAbsent(stop.getName(),
                new Point(Double.parseDouble(xy[0].trim()), Double.parseDouble(xy[1].trim())));
    }

    /** 前端时间格式 "08:30" → 高德 "8-30"；空或格式不符返回 null */
    private String convertTime(String time) {
        if (time == null || time.isBlank()) return null;
        String[] parts = time.split(":");
        if (parts.length != 2) return null;
        try {
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim());
            return h + "-" + m;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 并发采集所有采样点：提交到共享的 collectExecutor（3 线程），打满免费版 3 QPS。
     * 每个任务执行前 sleep 节流（COLLECT_THROTTLE_MS），把单 key 压到 ~2.8 QPS。
     * 等所有任务完成后才返回（用 CountDownLatch 同步，不 shutdown 共享池）。
     */
    /**
     * 并发采集所有采样点：提交到共享的 collectExecutor（3 线程），打满免费版 3 QPS。
     * 每个任务执行前 sleep 节流（COLLECT_THROTTLE_MS），把单 key 压到 ~2.8 QPS。
     * 等所有任务完成后才返回（用 CountDownLatch 同步，不 shutdown 共享池）。
     *
     * <p>失败兜底：某个采样点抛异常（如限流 10021）→ sleep 300ms 重试一次 →
     * 还失败就记到 failures（不拖累其他采样点，也不静默丢失）。
     *
     * @return 失败采样点的错误信息列表（空 = 全部成功）
     */
    private List<String> collectAll(List<Point> samples, String keyword, String types, int radius,
                                    List<Point> route, boolean isTransit,
                                    Map<String, PoiCandidate> candidates) {
        // 线程安全的失败记录队列
        java.util.Queue<String> failures = new java.util.concurrent.ConcurrentLinkedQueue<>();
        CountDownLatch latch = new CountDownLatch(samples.size());
        for (Point sample : samples) {
            collectExecutor.submit(() -> {
                try {
                    try {
                        collectAround(sample, keyword, types, radius, route, isTransit, candidates);
                    } catch (Exception e) {
                        // 第一次失败：sleep 300ms 让限流恢复，重试一次
                        try {
                            Thread.sleep(300);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            failures.add("采样点采集被中断");
                            return;
                        }
                        try {
                            collectAround(sample, keyword, types, radius, route, isTransit, candidates);
                        } catch (Exception e2) {
                            // 重试还失败：记下来，不抛出（避免静默丢失，也不拖累整体）
                            failures.add("采样点" + sample.longitude() + "," + sample.latitude()
                                    + " 采集失败：" + e2.getMessage());
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        try {
            // 等所有采集任务完成；超时兜底 60s
            if (!latch.await(60, TimeUnit.SECONDS)) {
                throw BizException.upstream("采集超时，请稍后重试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw BizException.upstream("采集被中断，请稍后重试");
        }
        return new ArrayList<>(failures);
    }

    /**
     * ④ 单个采样点周边搜。
     *
     * <p>去重前置：每个 POI 过 {@code candidates.putIfAbsent} 闸门——
     * 只有第一个搜到该 POI 的线程才"抢到"（返回 null），并立刻附着计算距离；
     * 重复 POI（别的采样点已处理）直接丢弃，绝不重复算距离。
     *
     * @param route    折线（驾车/骑行/步行用，transit 为 null）
     * @param isTransit 是否公交模式（true 时距离用 around 返回的站点距离，不算折线）
     */
    private void collectAround(Point sample, String keyword, String types, int radius,
                               List<Point> route, boolean isTransit,
                               Map<String, PoiCandidate> candidates) {
        // 每线程发请求前节流，避免单 key 超过 3 QPS
        try {
            Thread.sleep(COLLECT_THROTTLE_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        String location = toAmapLocation(sample);
        AmapV5PoiResponse resp = amapClient.around(
                location, keyword, radius, types, SHOW_FIELDS_BUSINESS);
        if (isFailure(resp)) {
            // 高德调用失败（key 错/限流）→ 外部故障
            throw BizException.upstream("地图服务暂时不可用");
        }
        if (resp.getPois() == null) {
            return;
        }
        for (AmapV5PoiResponse.Poi p : resp.getPois()) {
            if (p.getId() == null || p.getLocation() == null) {
                continue;
            }
            PoiCandidate c = new PoiCandidate();
            c.setId(p.getId());
            c.setName(p.getName());
            c.setAddress(p.getAddress());
            c.setLocation(p.getLocation());
            c.setType(p.getType());
            c.setTypecode(p.getTypecode());
            c.setAdname(p.getAdname());
            c.setTel(p.getBusiness() != null ? p.getBusiness().getTel() : null);
            // around 返回的 POI 到采样点的直线距离（米），公交模式当"到站点距离"用
            if (p.getDistance() != null && !p.getDistance().isBlank()) {
                try {
                    c.setDistanceToStopMeters(Double.parseDouble(p.getDistance()));
                } catch (NumberFormatException ignored) {
                }
            }
            // 去重闸门：抢到（putIfAbsent 返回 null）才算距离、入 map；
            // 没抢到（已存在）直接丢弃，不重复算距离
            if (candidates.putIfAbsent(p.getId(), c) == null) {
                if (!isTransit) {
                    c.setDistanceToRouteMeters(
                            DetourCalculator.minDistanceMeters(parsePoint(c.getLocation()), route));
                }
            }
        }
    }

    private AlongResponse buildResponse(AlongQuery query, String mode, List<PoiCandidate> candidates,
                                        List<AlongResponse.CategoryCount> categoryCounts,
                                        List<AlongResponse.WarningItem> warnings,
                                        String staticMapImageUrl) {
        AlongResponse resp = new AlongResponse();
        AlongResponse.Query q = new AlongResponse.Query();
        q.setCity(query.getCity());
        q.setStart(query.getStart());
        q.setEnd(query.getEnd());
        q.setKeyword(query.getKeyword());
        q.setMode(mode);
        resp.setQuery(q);

        List<PoiItem> items = new ArrayList<>();
        for (PoiCandidate c : candidates) {
            PoiItem item = new PoiItem();
            item.setName(c.getName());
            item.setAddress(c.getAddress());
            // 算法内部用 double 保证排序精度，对外取整成"米"，避免 12.273972520623792 这种长尾
            // transit 模式下用"到站点距离"，其他用"到折线距离"
            double dist = "transit".equals(mode) ? c.getDistanceToStopMeters() : c.getDistanceToRouteMeters();
            item.setDistanceToRouteMeters(Math.round(dist));
            item.setLocation(c.getLocation());
            item.setTel(c.getTel());
            item.setType(c.getType());
            item.setSecondaryType(c.getSecondaryType());
            item.setAdname(c.getAdname());
            items.add(item);
        }
        resp.setResult(items);
        resp.setCategories(categoryCounts);
        resp.setWarnings(warnings);
        resp.setStaticMapImageUrl(staticMapImageUrl);
        return resp;
    }

    /** "经度,纬度" 字符串 → Point */
    private static Point parsePoint(String location) {
        String[] xy = location.split(",");
        return new Point(Double.parseDouble(xy[0].trim()), Double.parseDouble(xy[1].trim()));
    }

    /** Point → "经度,纬度"（高德入参格式） */
    private static String toAmapLocation(Point p) {
        return p.longitude() + "," + p.latitude();
    }

    /** 高德调用是否失败：响应为空或 status != "1" */
    private static boolean isFailure(AmapV5PoiResponse resp) {
        return resp == null || !"1".equals(resp.getStatus());
    }

    private static boolean isFailure(AmapV5RouteResponse resp) {
        return resp == null || !"1".equals(resp.getStatus());
    }

    private static boolean isFailure(AmapV5TransitResponse resp) {
        return resp == null || !"1".equals(resp.getStatus());
    }
}
