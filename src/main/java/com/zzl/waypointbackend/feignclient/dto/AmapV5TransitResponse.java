package com.zzl.waypointbackend.feignclient.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 高德公交路线规划 v5 响应（/v5/direction/transit/integrated）。
 *
 * <p>结构与 driving/walking/bicycling 完全不同：
 * route.transits[].segments[].bus.buslines[] 里才是站点坐标。
 * 站点坐标（departure_stop/arrival_stop/via_stops）是基础返回字段，不需要 show_fields。
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AmapV5TransitResponse {

    private String status;
    private String info;
    private String infocode;

    private Route route;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Route {
        /** 公交方案列表（默认返回 5 个，取 transits[0]） */
        private List<Transit> transits;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Transit {
        /** 乘车腿列表：walking(走路上车) + bus(乘车)；最后一腿只有 walking */
        private List<Segment> segments;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Segment {
        /** 步行接驳段（最后一腿走到终点时没有 bus） */
        private Walking walking;
        /** 乘车段（最后一腿/纯 taxi 段为 null） */
        private Bus bus;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Walking {
        private String origin;
        private String destination;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Bus {
        /** 公交线路列表（一条乘车腿可能含多条线，如地铁+公交） */
        private List<BusLine> buslines;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BusLine {
        /** 线路名（如"地铁2号线(光达--长沙火车西站)"） */
        private String name;
        /** 线路 id（用于 warnings 去重） */
        private String id;
        /** 上车站 */
        private Stop departure_stop;
        /** 下车站 */
        private Stop arrival_stop;
        /** 途经站（via_num=0 时为空数组） */
        private List<Stop> via_stops;
        /** 运营状态：0正常/1风险/2停运/3太早/4可能错过末班车（字符串数字） */
        private String bustimetag;
        /** 运营提示文案（如"不在运营时间内，芙蓉广场06:36发车"），可能为空串 */
        private String bus_time_tips;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Stop {
        private String name;
        /** "经度,纬度"（基础返回字段，不需要 show_fields） */
        private String location;
    }
}