# 附件 06：技术实现亮点与踩坑记录

> 本文沉淀「沿途」项目里**有技术难点、有亮点**的实现，供复盘和未来 Flutter 端/后端重构参考。
> 不是需求文档，是"我们当时为什么这么做"的决策记录。

---

## 1. 高德免费版 QPS 规避：多 key 轮询 + 主动节流

### 问题
免费版单 key 限 **3 QPS**（每秒最多 3 次请求）。一次 `/along` 要连发十几次 around（11 个采样点），单 key 必然触发 `10021` 限流。

### 方案：多 key 轮询
`application.yml` 配一个 key **列表**（不是单个 key）：

```yaml
amap:
  keys: [${AMAP_KEY_1:}, ${AMAP_KEY_2:}, ${AMAP_KEY_3:}]
```

`AmapKeyInterceptor`（Feign `RequestInterceptor`）用 `AtomicInteger` 取模轮询：

```java
private final AtomicInteger counter = new AtomicInteger(0);

// 每次请求拿一个 key，分散到配置的多个 key 上
String key = keys.get(Math.abs(counter.getAndIncrement() % keys.size()));
template.header("key", key);
```

**效果**：N 个 key × 各 3 QPS = 3N QPS 总配额，key 越多越不容易被限流。

### ⚠️ 光轮询不够：为什么还必须加 sleep 150ms

**关键认知**：key 轮询解决的是"key 之间的分配"，但**挡不住单 key 的瞬时突发**。

推演一下（3 线程并发 + 多 key 轮询）：

```
某一秒内：
  线程1 发请求 → key=A
  线程2 发请求 → key=B
  线程3 发请求 → key=C
  线程1 又发请求 → key=A   ← key=A 第 2 次
  线程2 又发请求 → key=B   ← key=B 第 2 次
  线程3 又发请求 → key=C   ← key=C 第 3 次（1 秒内第 3 次 = 打满）
```

线程跑得越快（网络越快、计算越快），1 秒内每个 key 被打到的次数越多。**轮询只是把请求轮流分，但分完之后单 key 还是可能在 1 秒内被打 3 次**——这就正好顶到 3 QPS 上限，再快一点就超限。

**所以必须主动给每个线程加节流**（见第 5 节 `COLLECT_THROTTLE_MS=150`）：
- 单线程间隔 = 150ms(sleep) + 200ms(网络) ≈ 350ms → 每秒 ~2.8 次
- 多 key 轮询，每个 key 分到的请求更少，**远低于 3 QPS 上限**

**一句话**：轮询是"分发"，sleep 是"降速"——两个一起才能既打满吞吐又不超限。光分发不降速，瞬时突发照样顶到上限。

### 关键设计：per-client 绑定，不污染全局
`AmapFeignConfig` **故意不加 `@Configuration`**——否则会被组件扫到主上下文，拦截器变成全局，污染未来其他 Feign 客户端。

```java
@FeignClient(name = "amap", url = "${amap.base-url}", configuration = AmapFeignConfig.class)
public interface AmapClient { ... }
```

拦截器只作用于 AmapClient，这是 Spring Cloud OpenFeign 的"局部配置"机制。

---

## 2. 距离计算：欧氏近似 + 经纬度→米换算

### 问题
要算 POI 到路线折线的"最近直线距离"。真实地球是球面，但 MVP 自用不值得上 GIS。

### 方案（DetourCalculator）
**两步**：
1. **经纬度→米换算**：纬度固定 1° ≈ 111000 米；经度要乘 `cos(纬度)` 修正（越往北经度间距越小）
2. **点到线段距离**：折线拆成线段，POI 对每段算点到直线距离，取最小

```java
// 经纬度→米（含 cos 纬度修正）
double dx = (lon2 - lon1) * 111000 * Math.cos(Math.toRadians((lat1 + lat2) / 2));
double dy = (lat2 - lat1) * 111000;
```

**为什么不用高德 distance**：around 返回的 `poi.distance` 是 POI→采样点（圆点）的距离，不是 POI→整条路线。我们要的是"绕路多少"，得自己算到折线的最近距离。

---

## 3. 动态分类 tab：后端返回全集，前端本地过滤+分页

### 问题演进
**最初设计**：点 tab → 重新请求后端（`category=咖啡厅`）→ 后端用高德 `types=0505` 前缀匹配搜。

**踩到的坑**：高德 `types` 是**前缀匹配**（0505 开头全部返回），跟第一次 keyword 搜的候选集**对不上**——tab 显示"咖啡厅(18)"，重新请求却返回 25 条，数量不自洽。

### 最终方案（v1 迭代）
**后端永远返回硬过滤后的全集**（topN=0 不截取），前端：
- `ALL_RESULTS` 缓存全集
- 点 tab = `ALL_RESULTS.filter(p => p.secondaryType === label)`
- topN 切换 = `filtered.slice(0, topN)`

**关键**：后端响应加了 `categories` 字段（二级分类 count 统计），但**前端本地过滤不用 categories 去搜**——categories 只是用来渲染 tab 按钮上的数字。

**为什么 categories 在带 category 时返回 null**：避免用户点了"咖啡厅"tab 后，前端用小集合的 count 覆盖掉第一次 keyword 搜索的全景 tab 缓存。

---

## 4. DictUtils 通用字典架构：双向缓存 + 动态 learn

### 设计
一个工具类，承载所有"label↔value"映射：

```java
// 两个 ConcurrentHashMap：
LABEL_TO_VALUE   // label → value
VALUE_TO_LABEL   // value → label
```

**双向查询**：
- `getValue(dictType, label)`：用 label 查 value（如"咖啡厅"→"0505"）
- `getLabel(dictType, value)`：用 value 查 label（如"0505"→"咖啡厅"）

### 三个用途
1. **静态种子**：POI 分类（7 个）、level 中文化（5 个）、bustimetag（5 个）、adcode→city（333 个）
2. **动态 learn**：从搜索结果提取新分类（如"电竞网吧"），运行时 `learn()` 写入
3. **未来迁库**：静态块的 `register()` 换成读数据库即可，对外签名不变

### 踩过的坑：value/label 方向
`register(dictType, Map<label, value>)` —— Map 的 key 是 label。查的时候要选对 `getValue` 还是 `getLabel`。bustimetag 那次就是误用 `getValue`（label→value）查数字→中文（value→label），导致 label 为 null。

---

## 5. 算法优化：并发采集 + 去重前置 + 距离附着（v3）

### 演进前的串行瓶颈
```
around采样点1 → 攒POI → around采样点2 → ... → 全部攒完 → 循环算距离
```
11 个采样点串行 + sleep 200ms ≈ 2.2 秒。

### 三件套

**① 3 线程池并发**
显式 `ThreadPoolExecutor`（不用 `Executors` 无界队列）：

```java
new ThreadPoolExecutor(3, 3, 0, ms,
    new LinkedBlockingQueue<>(200),      // 有界队列
    new Collector(),                     // 命名线程
    new ThreadPoolExecutor.CallerRunsPolicy() // 反压
);
```

**为什么不用 `Executors.newFixedThreadPool`**：底层是**无界队列**（Integer.MAX_VALUE），任务堆积会 OOM。显式 ThreadPoolExecutor + 有界队列是《阿里手册》硬性规定。

**② 去重前置（ConcurrentHashMap.putIfAbsent 闸门）**
```java
if (candidates.putIfAbsent(p.getId(), c) == null) {
    // 只有第一个搜到该 POI 的线程走到这
    c.setDistanceToRouteMeters(...);
}
```
`putIfAbsent` 原子返回值 = "抢锁"信号。重复 POI 绝不重复算距离。

**③ 距离附着计算**
路线（折线）第一步就拿到了，POI 一从 around 出来就立刻算距离，不攒批。10ms 藏在网络等待里，免费。

**④ CountDownLatch 同步**
共享池不能 shutdown，用 `CountDownLatch` 等一批任务完成：

```java
CountDownLatch latch = new CountDownLatch(samples.size());
// 每个任务 finally { latch.countDown(); }
latch.await(60, TimeUnit.SECONDS);
```

**为什么 finally 里 countDown**：任务抛异常也要 countDown，否则计数器不归零，主线程永久挂起。

**⑤ 节流配合并发**
每线程发请求前 `sleep(150ms)`：单 key ≈ 2.8 QPS，刚好低于 3 QPS 上限。

**⑥ 失败兜底：异步任务的异常静默丢失问题（关键坑）**

**踩坑**：`collectExecutor.submit(() -> collectAround(...))` 提交的任务，异常**不会抛回主线程**——它被封进 Future 里，而我们没调 `future.get()`。结果：
- 某个采样点限流（10021）抛异常 → 工作线程 stderr 打一行日志
- **主线程完全无感知**，照常返回其他采样点的结果
- 用户拿到"缺斤少两"的结果，却以为搜全了

**为什么 finally 里 countDown 不够**：finally 保证 latch 归零（不卡死），但**不保证异常被处理**。异常被吞 = 静默丢失。

**修法：任务内 try-catch + 重试 + 记录**

```java
collectExecutor.submit(() -> {
    try {
        try {
            collectAround(...);                    // 第一次
        } catch (Exception e) {
            Thread.sleep(300);                     // 等限流恢复
            try {
                collectAround(...);                // 重试一次
            } catch (Exception e2) {
                failures.add("采样点... 采集失败");  // 还失败就记下来
            }
        }
    } finally {
        latch.countDown();
    }
});
```

- `failures` 用 `ConcurrentLinkedQueue`（线程安全）
- 主线程等完后，failures 非空 → 追加一条 warning："部分采样点搜索受限，N 个采样点失败，结果可能不全"
- **不抛整体失败**：一个采样点失败不影响其他采样点继续搜，尽量返回部分结果 + 提示

**核心认知**：异步任务的异常，主线程默认是看不见的。要么 `future.get()` 显式接收，要么任务内 try-catch 记下来。**"finally countDown"只解决卡死，不解决异常丢失**。

---

## 6. v3 老接口坑：空数组反序列化（Jackson 3）

### 问题
高德 v3 接口（inputtips/district）字段缺失时返回**空数组 `[]`**，不是 `""` 或 null：

```json
{ "address": [] }   // 不是 "address": ""
```

Jackson 直接把 `[]` 往 String 字段塞 → 反序列化失败 → FeignException → 502。

### 方案
自定义反序列化器（Jackson 3 包名从 `com.fasterxml.jackson` 迁到 `tools.jackson`，`JsonDeserializer` 改名 `ValueDeserializer`）：

```java
public class EmptyArrayAsNullDeserializer extends ValueDeserializer<String> {
    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) {
        JsonNode node = p.readValueAsTree();
        if (node.isArray() && node.isEmpty()) return null;  // 空数组 → null
        String text = node.asString();
        return text == null || text.isBlank() ? null : text;
    }
}
```

字段标注：
```java
@JsonDeserialize(using = EmptyArrayAsNullDeserializer.class)
private String address;
```

**坑点**：Jackson 3 的 `ValueDeserializer.deserialize` 签名**不再抛 IOException**——覆盖时加 `throws IOException` 反而编译报错。

---

## 7. 公交模式：站点采样（不用等距采样）

### 问题
驾车/骑行/步行用"沿折线等距采样"（每 1000m 一个点）。但公交路线本身由**站点**构成，再密采样没意义。

### 方案：用高德返回的站点当采样点
公交接口 `transits[0].segments[].bus.buslines[]` 里直接有站点坐标（基础返回，不需要 show_fields）：
- `departure_stop`（上车站）
- `arrival_stop`（下车站）
- `via_stops[]`（途经站）

按站名去重收集坐标，每个站点 around 搜 POI。

**关键**：只取 `transits[0]`（第一个推荐方案）——用户只走这一条，不合并其他方案的站点（否则会搜到"不走的路线上"的店）。

**距离口径**：公交模式不算"到折线距离"，直接用 around 返回的 `poi.distance`（POI 到站点的距离）——因为采样点就是站点本身。

---

## 8. 异常响应：业务错误 vs 系统错误分层

### 设计
统一异常响应体 `{code, message, detail?}`：

| 错误类型 | detail | 例子 |
|---|---|---|
| 业务错误（BizException） | 不填 | "找不到起点：奥森"（message 已是友好文案） |
| Feign 调用异常 | 填 | "地图服务暂时不可用" + detail=真实异常 |
| 兜底未知异常 | 填 | "服务器内部错误" + detail=异常类名+message |

**前端**：默认只显示 message，detail 藏在"▸ 查看详情"后面（用户看不到技术细节，开发者能展开排查）。

---

## 9. 公交运营时间警告（warnings 透传）

### 问题
用户凌晨 1 点选公交，拿到"停运"线路的沿线咖啡推荐——实际根本坐不了。

### 方案：采样不动，只额外收集警告
- 站点坐标是真实物理存在的（地铁 2 号线芙蓉广场站不会因停运消失），沿线咖啡推荐依然有效
- 用户看到警告自行判断，后端不替用户做决定

```java
// bustimetag≠0 且 bus_time_tips 非空才收，按线路 id 去重
if (tag != null && !"0".equals(tag) && tips 非空) {
    String label = DictUtils.getLabel(TYPE_BUSTIMETAG_LABEL, tag);  // "2" → "停运"
    map.put(lineId, new WarningItem(name, label, tips));
}
```

**为什么 bus_time_tips 空也不收**：避免前端渲染一行空提示。

---

## 10. 城市联想同名歧义：adcode→city 映射

### 问题
搜"北山"，district 返回一堆同名乡镇，裸 name 无法区分。

### 方案
后端按 adcode 前 4 位查本地映射表（333 个地级单位），把父级市名透传给前端。

**规则**：
- 只对 `level=district/street` 的候选附带 `city`（消歧）
- `level=province/city` 不附带（避免"长沙市 · 长沙市"自指）
- 省直辖县级市（4190/4290/4690/6590）故意不列入，查不到留空，不硬凑

---

## 汇总：技术难点 vs 解决方式

| 难点 | 解决方式 |
|---|---|
| 免费版 QPS 限流 | 多 key 轮询 + 主动节流 + 并发打满 |
| 距离计算精度 | 欧氏近似 + cos 纬度修正 |
| tab count 自洽 | 后端返回全集，前端本地过滤 |
| 字典多类型扩展 | DictUtils 双向缓存 + 静态种子/动态 learn |
| 并发去重 | ConcurrentHashMap.putIfAbsent 闸门 |
| 老接口空数组 | ValueDeserializer 自定义反序列化 |
| 公交采样 | 用站点坐标代替等距采样 |
| 异常信息分层 | detail 字段（系统错误才填） |

---

*附件 06 · 技术沉淀 · 2026-12*