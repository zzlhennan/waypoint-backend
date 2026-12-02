package com.zzl.waypointbackend.along.controller;

import com.zzl.waypointbackend.along.vo.DistrictSuggestResponse;
import com.zzl.waypointbackend.along.vo.PoiSuggestResponse;
import com.zzl.waypointbackend.common.exception.BizException;
import com.zzl.waypointbackend.feignclient.AmapClient;
import com.zzl.waypointbackend.feignclient.dto.AmapDistrictResponse;
import com.zzl.waypointbackend.feignclient.dto.AmapInputtipsResponse;
import com.zzl.waypointbackend.utils.dict.DictUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 地名/城市联想：后端代理高德接口，key 不下发前端。
 *
 * <p>两个端点各自返回自己的 VO，不共用：
 * <ul>
 *   <li>{@code GET /suggest/poi} —— 地名联想（inputtips v3，datatype=poi）</li>
 *   <li>{@code GET /suggest/district} —— 城市联想（district v3，支持模糊匹配）</li>
 * </ul>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/suggest")
public class SuggestController {

    private final AmapClient amapClient;

    /**
     * 地名联想：起点/终点输入框用。
     *
     * @param keywords 输入框内容（如"奥森"）
     * @param city    城市名（限定搜索范围）
     */
    @GetMapping("/poi")
    public PoiSuggestResponse suggestPoi(@RequestParam String keywords,
                                          @RequestParam(required = false) String city) {
        // city 非空时限定城市范围（v3 参数名 citylimit，无下划线）
        Boolean cityLimit = (city != null && !city.isBlank()) ? Boolean.TRUE : null;
        AmapInputtipsResponse resp = amapClient.inputtips(keywords, "all", city, cityLimit);
        if (resp == null || !"1".equals(resp.getStatus())) {
            throw BizException.upstream("地图服务暂时不可用");
        }

        List<PoiSuggestResponse.SuggestItem> items = new ArrayList<>();
        if (resp.getTips() != null) {
            for (AmapInputtipsResponse.Tip tip : resp.getTips()) {
                if (tip.getName() == null || tip.getName().isBlank()) continue;
                items.add(new PoiSuggestResponse.SuggestItem(
                        tip.getName(), tip.getLocation(), tip.getAddress(), tip.getDistrict()));
            }
        }

        PoiSuggestResponse result = new PoiSuggestResponse();
        result.setSuggestions(items);
        return result;
    }

    /**
     * 城市联想：城市输入框用。支持模糊匹配（输"北"返回北京市/北海市）。
     *
     * @param keywords 输入框内容（如"北"）
     */
    @GetMapping("/district")
    public DistrictSuggestResponse suggestDistrict(@RequestParam String keywords) {
        AmapDistrictResponse resp = amapClient.district(keywords, "0");
        if (resp == null || !"1".equals(resp.getStatus())) {
            throw BizException.upstream("地图服务暂时不可用");
        }

        List<DistrictSuggestResponse.DistrictItem> items = new ArrayList<>();
        if (resp.getDistricts() != null) {
            for (AmapDistrictResponse.District d : resp.getDistricts()) {
                if (d.getName() == null || d.getName().isBlank()) continue;
                // level 翻译成中文辅助小字（country/province/city/district/street → 国家/省份/城市/区县/街道）
                String levelCn = DictUtils.getLabel(DictUtils.TYPE_LEVEL_LABEL, d.getLevel());
                // 仅 district/street 级附带所属地级市名（消歧）；province/city 级不附带（避免自指）
                String city = resolveParentCity(d);
                items.add(new DistrictSuggestResponse.DistrictItem(d.getName(), levelCn, d.getCitycode(), city));
            }
        }

        DistrictSuggestResponse result = new DistrictSuggestResponse();
        result.setSuggestions(items);
        return result;
    }

    /**
     * 仅 district/street 级候选，按 adcode 前 4 位查映射表得出所属地级市名。
     * province/city 级返回 null（避免"长沙市 · 长沙市"自指）；查不到（省直辖）返回 null。
     */
    private String resolveParentCity(AmapDistrictResponse.District d) {
        String level = d.getLevel();
        if (!"district".equals(level) && !"street".equals(level)) {
            return null;
        }
        String adcode = d.getAdcode();
        if (adcode == null || adcode.length() < 4) {
            return null;
        }
        return DictUtils.getValue(DictUtils.TYPE_ADCODE_TO_CITY, adcode.substring(0, 4));
    }
}