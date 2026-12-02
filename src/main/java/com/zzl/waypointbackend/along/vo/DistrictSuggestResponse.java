package com.zzl.waypointbackend.along.vo;

import lombok.Data;

import java.util.List;

/**
 * GET /suggest/district 城市联想响应（城市输入框用）。
 */
@Data
public class DistrictSuggestResponse {

    private List<DistrictItem> suggestions;

    @Data
    public static class DistrictItem {
        /** 城市名（填入输入框用，如"北京市"） */
        private String name;
        /** 层级中文（辅助展示，如"城市"） */
        private String level;
        /** 城市电话区号（如 010），公交接口必填，前端选中后带回 */
        private String citycode;
        /** 所属地级市名（仅 district/street 级附带，用于同名歧义消歧，如"北山乡 · 长沙市"） */
        private String city;

        public DistrictItem(String name, String level, String citycode, String city) {
            this.name = name;
            this.level = level;
            this.citycode = citycode;
            this.city = city;
        }
    }
}