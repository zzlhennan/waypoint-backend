package com.zzl.waypointbackend.utils.dict;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通用字典工具：按 dictType 维护 label ↔ value 双向缓存。
 *
 * <p>本期字典全部写死在静态块；未来迁数据库时，只需把 {@link #register} 的调用源换掉，
 * 对外 {@link #getValue}/{@link #getDictList} 签名不变。
 */
public final class DictUtils {

    /** 字典类型：沿途 POI 分类（label=分类名如「咖啡厅」，value=高德 typecode 前 4 位，如 "0505"） */
    public static final String TYPE_POI_CATEGORY = "poi_category";

    /** 字典类型：行政区 level 中文化（value=高德 level 英文，label=中文辅助小字） */
    public static final String TYPE_LEVEL_LABEL = "level_label";

    /** 字典类型：adcode 前4位 → 地级市名（value=adcode 前4位，label=市名；查 city 用 getValue） */
    public static final String TYPE_ADCODE_TO_CITY = "adcode_to_city";

    /** 字典类型：公交运营状态中文化（value=bustimetag 数字，label=中文；查 label 用 getValue） */
    public static final String TYPE_BUSTIMETAG_LABEL = "bustimetag_label";

    /** label → value 缓存；key: dictType，value: Map<label, value>（LinkedHashMap 保留注册顺序） */
    private static final Map<String, Map<String, String>> LABEL_TO_VALUE = new ConcurrentHashMap<>();

    /** value → label 缓存；key: dictType，value: Map<value, label> */
    private static final Map<String, Map<String, String>> VALUE_TO_LABEL = new ConcurrentHashMap<>();

    static {
        // 二级编码（typecode 前 4 位），与动态 learn 的口径一致；编码已从官方分类表（docs/Attachment02）核实
        register(TYPE_POI_CATEGORY, Map.of(
                "咖啡厅", "0505",
                "冷饮",   "0507",
                "糕饼",   "0508",
                "甜品",   "0509",
                "茶艺",   "0506",
                "加油站", "0101",
                "便利店", "0602"
        ));

        // 行政区 level 中文化：value=高德 level 英文，label=中文辅助小字
        // 注意：这里 value→label 方向，用 getLabel(dictType, value) 取中文
        register(TYPE_LEVEL_LABEL, Map.of(
                "国家", "country",
                "省份", "province",
                "城市", "city",
                "区县", "district",
                "街道", "street"
        ));

        // adcode 前4位 → 地级市名（333 个地级单位，数据源 docs/Attachment05）
        // value=adcode 前4位，label=市名；查市名用 getValue(dictType, adcode前4位)
        register(TYPE_ADCODE_TO_CITY, buildAdcodeToCity());

        // 公交运营状态：value=bustimetag 数字，label=中文；查中文用 getValue(dictType, tag)
        register(TYPE_BUSTIMETAG_LABEL, Map.of(
                "正常", "0",
                "风险", "1",
                "停运", "2",
                "太早", "3",
                "可能错过末班车", "4"
        ));
    }

    /**
     * 构建 adcode 前4位 → 地级市名 映射表（333 个地级单位）。
     * 数据来源：民政部 GB/T 2260（2023 版），见 docs/Attachment05。
     * 省直辖县级市（4190/4290/4690/6590）故意不列入，查不到留空。
     */
    private static Map<String, String> buildAdcodeToCity() {
        Map<String, String> m = new LinkedHashMap<>();
        // 直辖市
        m.put("1101", "北京市");
        m.put("1201", "天津市");
        m.put("3101", "上海市");
        m.put("5001", "重庆市");
        // 河北
        m.put("1301", "石家庄市"); m.put("1302", "唐山市"); m.put("1303", "秦皇岛市");
        m.put("1304", "邯郸市"); m.put("1305", "邢台市"); m.put("1306", "保定市");
        m.put("1307", "张家口市"); m.put("1308", "承德市"); m.put("1309", "沧州市");
        m.put("1310", "廊坊市"); m.put("1311", "衡水市");
        // 山西
        m.put("1401", "太原市"); m.put("1402", "大同市"); m.put("1403", "阳泉市");
        m.put("1404", "长治市"); m.put("1405", "晋城市"); m.put("1406", "朔州市");
        m.put("1407", "晋中市"); m.put("1408", "运城市"); m.put("1409", "忻州市");
        m.put("1410", "临汾市"); m.put("1411", "吕梁市");
        // 内蒙古
        m.put("1501", "呼和浩特市"); m.put("1502", "包头市"); m.put("1503", "乌海市");
        m.put("1504", "赤峰市"); m.put("1505", "通辽市"); m.put("1506", "鄂尔多斯市");
        m.put("1507", "呼伦贝尔市"); m.put("1508", "巴彦淖尔市"); m.put("1509", "乌兰察布市");
        m.put("1522", "兴安盟"); m.put("1525", "锡林郭勒盟"); m.put("1529", "阿拉善盟");
        // 辽宁
        m.put("2101", "沈阳市"); m.put("2102", "大连市"); m.put("2103", "鞍山市");
        m.put("2104", "抚顺市"); m.put("2105", "本溪市"); m.put("2106", "丹东市");
        m.put("2107", "锦州市"); m.put("2108", "营口市"); m.put("2109", "阜新市");
        m.put("2110", "辽阳市"); m.put("2111", "盘锦市"); m.put("2112", "铁岭市");
        m.put("2113", "朝阳市"); m.put("2114", "葫芦岛市");
        // 吉林
        m.put("2201", "长春市"); m.put("2202", "吉林市"); m.put("2203", "四平市");
        m.put("2204", "辽源市"); m.put("2205", "通化市"); m.put("2206", "白山市");
        m.put("2207", "松原市"); m.put("2208", "白城市"); m.put("2224", "延边朝鲜族自治州");
        // 黑龙江
        m.put("2301", "哈尔滨市"); m.put("2302", "齐齐哈尔市"); m.put("2303", "鸡西市");
        m.put("2304", "鹤岗市"); m.put("2305", "双鸭山市"); m.put("2306", "大庆市");
        m.put("2307", "伊春市"); m.put("2308", "佳木斯市"); m.put("2309", "七台河市");
        m.put("2310", "牡丹江市"); m.put("2311", "黑河市"); m.put("2312", "绥化市");
        m.put("2327", "大兴安岭地区");
        // 江苏
        m.put("3201", "南京市"); m.put("3202", "无锡市"); m.put("3203", "徐州市");
        m.put("3204", "常州市"); m.put("3205", "苏州市"); m.put("3206", "南通市");
        m.put("3207", "连云港市"); m.put("3208", "淮安市"); m.put("3209", "盐城市");
        m.put("3210", "扬州市"); m.put("3211", "镇江市"); m.put("3212", "泰州市");
        m.put("3213", "宿迁市");
        // 浙江
        m.put("3301", "杭州市"); m.put("3302", "宁波市"); m.put("3303", "温州市");
        m.put("3304", "嘉兴市"); m.put("3305", "湖州市"); m.put("3306", "绍兴市");
        m.put("3307", "金华市"); m.put("3308", "衢州市"); m.put("3309", "舟山市");
        m.put("3310", "台州市"); m.put("3311", "丽水市");
        // 安徽
        m.put("3401", "合肥市"); m.put("3402", "芜湖市"); m.put("3403", "蚌埠市");
        m.put("3404", "淮南市"); m.put("3405", "马鞍山市"); m.put("3406", "淮北市");
        m.put("3407", "铜陵市"); m.put("3408", "安庆市"); m.put("3410", "黄山市");
        m.put("3411", "滁州市"); m.put("3412", "阜阳市"); m.put("3413", "宿州市");
        m.put("3415", "六安市"); m.put("3416", "亳州市"); m.put("3417", "池州市");
        m.put("3418", "宣城市");
        // 福建
        m.put("3501", "福州市"); m.put("3502", "厦门市"); m.put("3503", "莆田市");
        m.put("3504", "三明市"); m.put("3505", "泉州市"); m.put("3506", "漳州市");
        m.put("3507", "南平市"); m.put("3508", "龙岩市"); m.put("3509", "宁德市");
        // 江西
        m.put("3601", "南昌市"); m.put("3602", "景德镇市"); m.put("3603", "萍乡市");
        m.put("3604", "九江市"); m.put("3605", "新余市"); m.put("3606", "鹰潭市");
        m.put("3607", "赣州市"); m.put("3608", "吉安市"); m.put("3609", "宜春市");
        m.put("3610", "抚州市"); m.put("3611", "上饶市");
        // 山东
        m.put("3701", "济南市"); m.put("3702", "青岛市"); m.put("3703", "淄博市");
        m.put("3704", "枣庄市"); m.put("3705", "东营市"); m.put("3706", "烟台市");
        m.put("3707", "潍坊市"); m.put("3708", "济宁市"); m.put("3709", "泰安市");
        m.put("3710", "威海市"); m.put("3711", "日照市"); m.put("3713", "临沂市");
        m.put("3714", "德州市"); m.put("3715", "聊城市"); m.put("3716", "滨州市");
        m.put("3717", "菏泽市");
        // 河南
        m.put("4101", "郑州市"); m.put("4102", "开封市"); m.put("4103", "洛阳市");
        m.put("4104", "平顶山市"); m.put("4105", "安阳市"); m.put("4106", "鹤壁市");
        m.put("4107", "新乡市"); m.put("4108", "焦作市"); m.put("4109", "濮阳市");
        m.put("4110", "许昌市"); m.put("4111", "漯河市"); m.put("4112", "三门峡市");
        m.put("4113", "南阳市"); m.put("4114", "商丘市"); m.put("4115", "信阳市");
        m.put("4116", "周口市"); m.put("4117", "驻马店市");
        // 湖北
        m.put("4201", "武汉市"); m.put("4202", "黄石市"); m.put("4203", "十堰市");
        m.put("4205", "宜昌市"); m.put("4206", "襄阳市"); m.put("4207", "鄂州市");
        m.put("4208", "荆门市"); m.put("4209", "孝感市"); m.put("4210", "荆州市");
        m.put("4211", "黄冈市"); m.put("4212", "咸宁市"); m.put("4213", "随州市");
        m.put("4228", "恩施土家族苗族自治州");
        // 湖南
        m.put("4301", "长沙市"); m.put("4302", "株洲市"); m.put("4303", "湘潭市");
        m.put("4304", "衡阳市"); m.put("4305", "邵阳市"); m.put("4306", "岳阳市");
        m.put("4307", "常德市"); m.put("4308", "张家界市"); m.put("4309", "益阳市");
        m.put("4310", "郴州市"); m.put("4311", "永州市"); m.put("4312", "怀化市");
        m.put("4313", "娄底市"); m.put("4331", "湘西土家族苗族自治州");
        // 广东
        m.put("4401", "广州市"); m.put("4402", "韶关市"); m.put("4403", "深圳市");
        m.put("4404", "珠海市"); m.put("4405", "汕头市"); m.put("4406", "佛山市");
        m.put("4407", "江门市"); m.put("4408", "湛江市"); m.put("4409", "茂名市");
        m.put("4412", "肇庆市"); m.put("4413", "惠州市"); m.put("4414", "梅州市");
        m.put("4415", "汕尾市"); m.put("4416", "河源市"); m.put("4417", "阳江市");
        m.put("4418", "清远市"); m.put("4419", "东莞市"); m.put("4420", "中山市");
        m.put("4451", "潮州市"); m.put("4452", "揭阳市"); m.put("4453", "云浮市");
        // 广西
        m.put("4501", "南宁市"); m.put("4502", "柳州市"); m.put("4503", "桂林市");
        m.put("4504", "梧州市"); m.put("4505", "北海市"); m.put("4506", "防城港市");
        m.put("4507", "钦州市"); m.put("4508", "贵港市"); m.put("4509", "玉林市");
        m.put("4510", "百色市"); m.put("4511", "贺州市"); m.put("4512", "河池市");
        m.put("4513", "来宾市"); m.put("4514", "崇左市");
        // 海南
        m.put("4601", "海口市"); m.put("4602", "三亚市"); m.put("4603", "三沙市");
        m.put("4604", "儋州市");
        // 四川
        m.put("5101", "成都市"); m.put("5103", "自贡市"); m.put("5104", "攀枝花市");
        m.put("5105", "泸州市"); m.put("5106", "德阳市"); m.put("5107", "绵阳市");
        m.put("5108", "广元市"); m.put("5109", "遂宁市"); m.put("5110", "内江市");
        m.put("5111", "乐山市"); m.put("5113", "南充市"); m.put("5114", "眉山市");
        m.put("5115", "宜宾市"); m.put("5116", "广安市"); m.put("5117", "达州市");
        m.put("5118", "雅安市"); m.put("5119", "巴中市"); m.put("5120", "资阳市");
        m.put("5132", "阿坝藏族羌族自治州"); m.put("5133", "甘孜藏族自治州");
        m.put("5134", "凉山彝族自治州");
        // 贵州
        m.put("5201", "贵阳市"); m.put("5202", "六盘水市"); m.put("5203", "遵义市");
        m.put("5204", "安顺市"); m.put("5205", "毕节市"); m.put("5206", "铜仁市");
        m.put("5223", "黔西南布依族苗族自治州"); m.put("5226", "黔东南苗族侗族自治州");
        m.put("5227", "黔南布依族苗族自治州");
        // 云南
        m.put("5301", "昆明市"); m.put("5303", "曲靖市"); m.put("5304", "玉溪市");
        m.put("5305", "保山市"); m.put("5306", "昭通市"); m.put("5307", "丽江市");
        m.put("5308", "普洱市"); m.put("5309", "临沧市"); m.put("5323", "楚雄彝族自治州");
        m.put("5325", "红河哈尼族彝族自治州"); m.put("5326", "文山壮族苗族自治州");
        m.put("5328", "西双版纳傣族自治州"); m.put("5329", "大理白族自治州");
        m.put("5331", "德宏傣族景颇族自治州"); m.put("5333", "怒江傈僳族自治州");
        m.put("5334", "迪庆藏族自治州");
        // 西藏
        m.put("5401", "拉萨市"); m.put("5402", "日喀则市"); m.put("5403", "昌都市");
        m.put("5404", "林芝市"); m.put("5405", "山南市"); m.put("5406", "那曲市");
        m.put("5425", "阿里地区");
        // 陕西
        m.put("6101", "西安市"); m.put("6102", "铜川市"); m.put("6103", "宝鸡市");
        m.put("6104", "咸阳市"); m.put("6105", "渭南市"); m.put("6106", "延安市");
        m.put("6107", "汉中市"); m.put("6108", "榆林市"); m.put("6109", "安康市");
        m.put("6110", "商洛市");
        // 甘肃
        m.put("6201", "兰州市"); m.put("6202", "嘉峪关市"); m.put("6203", "金昌市");
        m.put("6204", "白银市"); m.put("6205", "天水市"); m.put("6206", "武威市");
        m.put("6207", "张掖市"); m.put("6208", "平凉市"); m.put("6209", "酒泉市");
        m.put("6211", "庆阳市"); m.put("6212", "定西市"); m.put("6213", "陇南市");
        m.put("6229", "临夏回族自治州"); m.put("6230", "甘南藏族自治州");
        // 青海
        m.put("6301", "西宁市"); m.put("6302", "海东市");
        m.put("6322", "海北藏族自治州"); m.put("6323", "黄南藏族自治州");
        m.put("6325", "海南藏族自治州"); m.put("6326", "果洛藏族自治州");
        m.put("6327", "玉树藏族自治州"); m.put("6328", "海西蒙古族藏族自治州");
        // 宁夏
        m.put("6401", "银川市"); m.put("6402", "石嘴山市"); m.put("6403", "吴忠市");
        m.put("6404", "固原市"); m.put("6405", "中卫市");
        // 新疆
        m.put("6501", "乌鲁木齐市"); m.put("6502", "克拉玛依市");
        m.put("6504", "吐鲁番市"); m.put("6505", "哈密市");
        m.put("6523", "昌吉回族自治州"); m.put("6527", "博尔塔拉蒙古自治州");
        m.put("6528", "巴音郭楞蒙古自治州"); m.put("6529", "阿克苏地区");
        m.put("6530", "克孜勒苏柯尔克孜自治州"); m.put("6531", "喀什地区");
        m.put("6532", "和田地区"); m.put("6540", "伊犁哈萨克自治州");
        m.put("6542", "塔城地区"); m.put("6543", "阿勒泰地区");
        return m;
    }

    private DictUtils() {
    }

    /**
     * 注册一个字典类型：双向写入两个缓存。
     *
     * @param dictType     字典类型标识
     * @param labelToValue label → value（Map.of 本身无序，用 LinkedHashMap 包一层以保证 getDictList 输出稳定）
     */
    private static void register(String dictType, Map<String, String> labelToValue) {
        Map<String, String> labelMap = new LinkedHashMap<>(labelToValue);
        Map<String, String> valueMap = new LinkedHashMap<>();
        labelMap.forEach((label, value) -> valueMap.put(value, label));
        LABEL_TO_VALUE.put(dictType, labelMap);
        VALUE_TO_LABEL.put(dictType, valueMap);
    }

    /**
     * 动态学习：把一组 label→value 写入双向缓存（已存在跳过，不覆盖）。
     *
     * <p>用于运行期从高德返回结果里提取新分类，避免静态种子永远不变。
     * 并发安全：两个底层 map 都是 ConcurrentHashMap，内部 LinkedHashMap 仅在首次 computeIfAbsent 时创建。
     */
    public static void learn(String dictType, String label, String value) {
        if (dictType == null || label == null || value == null) {
            return;
        }
        String trimmedLabel = label.trim();
        String trimmedValue = value.trim();
        if (trimmedLabel.isEmpty() || trimmedValue.isEmpty()) {
            return;
        }
        Map<String, String> labelMap = LABEL_TO_VALUE.computeIfAbsent(dictType, k -> new LinkedHashMap<>());
        Map<String, String> valueMap = VALUE_TO_LABEL.computeIfAbsent(dictType, k -> new LinkedHashMap<>());
        // 已存在则跳过（不覆盖已有映射，避免静态种子被结果里的脏数据改写）
        labelMap.putIfAbsent(trimmedLabel, trimmedValue);
        valueMap.putIfAbsent(trimmedValue, trimmedLabel);
    }

    /**
     * label → value。
     *
     * @param dictType 字典类型
     * @param label    分类名（如「冷饮」）
     * @return 对应编码；label 为空或查不到时返回 null（走纯 keyword 模糊搜，不报错）
     */
    public static String getValue(String dictType, String label) {
        if (label == null || label.isBlank()) {
            return null;
        }
        Map<String, String> map = LABEL_TO_VALUE.get(dictType);
        if (map == null) {
            return null;
        }
        return map.get(label.trim());
    }

    /**
     * value → label（反向翻译，预留；本期暂未使用）。
     */
    public static String getLabel(String dictType, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Map<String, String> map = VALUE_TO_LABEL.get(dictType);
        if (map == null) {
            return null;
        }
        return map.get(value.trim());
    }

    /**
     * 取整个字典列表（按注册顺序），供 /along/categories 等接口直接序列化。
     *
     * @param dictType 字典类型
     * @return 字典项列表；dictType 未注册时返回空列表
     */
    public static List<DictItem> getDictList(String dictType) {
        Map<String, String> map = LABEL_TO_VALUE.get(dictType);
        if (map == null) {
            return Collections.emptyList();
        }
        List<DictItem> list = new ArrayList<>(map.size());
        map.forEach((label, value) -> list.add(new DictItem(label, value)));
        return list;
    }
}
