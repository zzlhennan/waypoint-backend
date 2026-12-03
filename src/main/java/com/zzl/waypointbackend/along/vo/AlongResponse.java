package com.zzl.waypointbackend.along.vo;

import lombok.Data;

import java.util.List;

/**
 * GET /along/search 成功响应。
 */
@Data
public class AlongResponse {

    /** 回显本次查询条件（让调用方确认搜的是什么） */
    private Query query;

    /** 按 distanceToRouteMeters 升序的 Top N POI（受 topN 限制） */
    private List<PoiItem> result;

    /**
     * 当前结果的二级分类统计（按 count 降序）。
     *
     * <p>返回规则：本次请求<b>不带 category</b>（keyword 主搜 / 点「全部」tab）时返回数组；
     * 本次请求<b>带 category</b>（点了具体分类 tab）时返回 null，前端据此不刷新 tab 缓存，
     * 避免 tab 被"过滤后的小集合"冲掉。
     */
    private List<CategoryCount> categories;

    /**
     * 公交运营警告（仅 transit 模式可能有）。
     * 线路在所选出发时间下停运/太早/可能错过末班车时收集；无警告时为空列表。
     */
    private List<WarningItem> warnings;

    /**
     * 静态图地址（后端代理接口）。前端 &lt;img src&gt; 直接渲染。
     * key 不暴露（高德 URL 在后端拼）。
     */
    private String staticMapImageUrl;

    @Data
    public static class Query {
        private String city;
        private String start;
        private String end;
        private String keyword;
        private String mode;
    }

    /**
     * 二级分类统计项：label=分类名（如「咖啡厅」），count=硬过滤后该分类的 POI 数量。
     */
    @Data
    public static class CategoryCount {
        private String label;
        private int count;

        public CategoryCount(String label, int count) {
            this.label = label;
            this.count = count;
        }
    }

    /**
     * 公交运营警告项：线路名 + 运营状态中文 + 高德给的精确提示文案。
     */
    @Data
    public static class WarningItem {
        /** 线路全名（如"地铁2号线(光达--长沙火车西站)"） */
        private String name;
        /** 运营状态中文（如"停运"，由 bustimetag 翻译） */
        private String bustimetaglabel;
        /** 高德给的精确提示（如"不在运营时间内，芙蓉广场06:36发车"） */
        private String bus_time_tips;

        public WarningItem(String name, String bustimetaglabel, String bus_time_tips) {
            this.name = name;
            this.bustimetaglabel = bustimetaglabel;
            this.bus_time_tips = bus_time_tips;
        }
    }
}