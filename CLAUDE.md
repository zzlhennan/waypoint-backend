# CLAUDE.md

> Claude Code 项目入口（启动时自动读取）。本文件只做**导航 + 硬约束 + 实操指引**。
> 需求 / 高德细节在 `docs/`，**按需读取**——不要用 `@` 把全文 import 进上下文（浪费 token）。

## 1. 项目一句话

「沿途」——输入 城市+起点+终点+关键词（MVP 只做"咖啡"），返回沿途按「绕路直线距离」排序的 Top 3 POI。不是导航、不是点评、无用户系统。

## 2. 技术栈与包名

JDK 21 · Spring Boot 4.1.2（保持勿降）· Maven · 高德 API · 无前端（Postman 自测）
包名 `com.zzl.waypointbackend`（勿改）

**pom 现状（已全部引入）**：
- `spring-boot-starter-web` / `spring-boot-starter-validation` / `spring-boot-starter-test`
- `spring-cloud-starter-openfeign`（配 Spring Cloud **2025.1.4** BOM，锁定 OpenFeign 5.0.4）
- `lombok`（provided，POJO 样板代码）
- `h2`（runtime，**MVP 预留未用**——mapper 留空、不引 ORM）
> Spring Boot **保持 4.1.2 不要降**（3.5 已临近 EOL，4.x 是当前主流）。

## 3. 工作方式（最重要，先读这条）

1. **先分析，不要急着写代码**：接到需求先读懂、想清楚再动手。
2. **告诉我你的想法**：方案、思路、会影响哪些文件。
3. **把待确定的事项都列出来跟我讨论**：选型、命名、边界、取舍，一个都别自己拍脑袋。
4. **等我说「开始改代码」，才动手写代码**。在此之前只讨论、不新建/修改任何代码文件。
5. **编译/构建与 git 由我（开发者）亲自操作，你只负责写/改代码**：
   - 不主动执行 `mvn`/`mvnw` 等构建命令，不做 `git add/commit/push` 等任何 git 写操作；
   - 只读类操作（`git status/log/diff/show`、读文件、全局搜索）正常做，禁令仅限"执行构建"与"git 写操作"；
   - 代码写完即止，编译验证、提交都由我本地完成，测出问题我直接拿报错来问你；
   - 提交仍遵循"一个功能一个 commit"，但动作由我执行，你不要替我提交。
   - **每完成一个步骤，你要主动提醒我"这步做完了"，并给出建议的 commit 注释（message），由我来执行 add/commit/push。**

## 4. 目录结构与分层职责

```
src/main/java/com/zzl/waypointbackend/
├── WaypointBackendApplication.java   # 启动类（已存在）
│
├── common/                    # 横切通用（所有业务域共享）
│   ├── dto/Point.java         #   经纬度坐标（feignclient 解析 polyline / DetourCalculator / along 共用）
│   └── exception/             #   BizException、GlobalExceptionHandler、统一错误响应体
│
├── config/                    # 配置类（@ConfigurationProperties：AmapProperties、AlongProperties）
├── feignclient/               # 外部服务调用层（高德 API，Feign 声明式客户端；dto/ 放高德响应结构）
│
├── along/                     # 业务域：沿途 POI 推荐（按 controller/service/dto/vo/mapper 垂直分包）
│   ├── controller/            #   AlongController（GET /along/search）+ SuggestController（/suggest/poi + /suggest/district）
│   ├── service/               #   AlongService（impl/ 放实现类）
│   ├── dto/                   #   AlongQuery、PoiCandidate（算法内部对象）
│   ├── vo/                    #   AlongResponse、PoiItem、PoiSuggestResponse、DistrictSuggestResponse
│   └── mapper/                #   数据访问层（MVP 暂无表，package-info 占位；未来接库后归各业务域自己）
│
├── category/                  # 业务域：分类字典
│   ├── controller/            #   CategoryController（GET /category/list?dictType=poi_category）
│   └── vo/                    #   CategoriesResponse（只暴露 label，types 不下发）
│
└── utils/                     # 工具类
    ├── DetourCalculator.java #   纯几何（绕路距离计算）
    └── dict/                  #   DictUtils（通用字典，双向缓存按 dictType 分组）、DictItem
```

> **分包原则**：按业务域垂直分包（along / category），横切通用的放 `common/`；
> 外部调用统一收口 `feignclient/`；配置 `config/`、工具 `utils/` 保持根级。
> 新增业务域时，照 along 的样子建自己的 controller/service/dto/vo/mapper。

## 5. 编码约定

- 配置一律读 `along.*` / `amap.*`（`@ConfigurationProperties`），勿硬编码
- 配置类统一用 Java `record` + 构造器绑定（`@ConfigurationProperties` + 类上 `@Validated`），字段不可变；启动类用 `@ConfigurationPropertiesScan` 扫描，校验注解（`@NotBlank`/`@Positive` 等）做启动期 fail-fast
- Spring 组件（Controller/Service 等）依赖注入统一 `@RequiredArgsConstructor` + `private final` 字段（构造器注入），不用字段 `@Autowired`；POJO/DTO 用 Lombok `@Data`，不写样板 getter/setter
- 外部调用（高德）统一收口到 `feignclient` 层，用 **Feign 声明式客户端**，业务代码不直接发 HTTP
- 数据传输：入参 / 内部用 `dto`，返回给调用方用 `vo`
- 业务错误抛 `BizException`，配合全局异常处理返回统一错误结构（400/404/502）
- 候选 POI 必须按 id **去重**（采样圈重叠会重复）；`distanceToRouteMeters` 由 DetourCalculator 自算（≠高德 distance）；欧氏近似须先做**经纬度→米换算**（含 cos纬度）
- 3 并发采集 + 去重前置（putIfAbsent）+ 距离附着计算；每线程发请求前 sleep 150ms

## 6. 开工前必读（先读后写）

1. `docs/01-需求文档.md` —— 需求基线：用户故事、验收标准、算法口径、决策记录
2. `docs/02-高德API.md` —— 高德对接：接口、参数、key 管理、错误码（**开头有 MVP 接口速查表**）
3. `docs/03-接口文档.md` —— 概要设计 + 详细设计：接口字段定义、类设计、配置项、异常处理
4. `docs/04-MVP收尾.md` —— MVP 收尾清单（已全部完成）
5. `docs/05-前端页面设计.md` —— HTML 单文件页面详细设计（下一期任务）
6. `docs/Attachment01-绕路距离算法.md` —— DetourCalculator 数学原理（按需查阅）
7. `docs/Attachment02-高德POI分类与编码（中英文）_V1.06_20230208.xlsx` —— 官方类型编码表（按需查阅）
8. `docs/Attachment03-路径规划2.0.md` —— newroute 官方文档 + **公交返回 segments 实测结构树**（transit 实现前必读，按需查阅）
9. `docs/Attachment04-搜索POI2.0.md` —— newpoisearch 官方文档（text/around/polygon/detail，按需查阅）

## 7. 当前进度与下一步

> 详细进度看 git log（一个功能一个 commit），本节**只维护"下一步"指针，不堆历史快照**。

**MVP 已交付（2026-11）**：主干端到端通 + 收尾三件套（category/DictUtils/strategy 透传、edge case 400/404/502 全绿、README）+ QPS 优化（多 key 轮询 + sleep 200ms + 采样间隔 1000）。
**优化迭代 v3 已交付（2026-11）**：同名歧义父级市名（`adcode_to_city`）、bustimetag warnings 透传、3 并发采集+去重前置+距离附着（每线程发请求前 sleep 150ms 卡 QPS）。
**前端已交付（2026-11）**：`src/main/resources/static/index.html` 单文件页面（访问 `http://localhost:22830/`）。
**包结构已重构（2026-11）**：按业务域垂直分包（along/、category/），横切归 common/（dto/Point、exception/），字典归 utils/dict/。
**前端迭代 v1 已交付（2026-11）**：
- 分类 tab 动态化（从搜索结果提取二级分类，DictUtils 加 learn() 动态学习）
- 本地过滤 + 本地分页（后端返回全集，前端 filter + slice，tab count 与结果自洽）
- 硬过滤距离 1km → 2km
- topN 默认 0（不限制），"全部"选项
- 默认选中驾车
- 地名/城市联想（`/suggest/poi` + `/suggest/district`，后端代理高德 inputtips + district v3）

**优化迭代 v2 已交付（2026-11）**：level 中文化（DictUtils level_label）、地名 district 拼接、公交方式 transit（站点采样）+ 出发时间（仅公交生效）。

**下一期（待启动）**：按 `docs/09-需求文档v2.md` 做对外发布版（Phase 1：新手引导/错误文案友好化/加载动画/路线静态图/版本号 → v1.4）。

整体路线（顺序固定；每一步都先走第 3 节讨论流程，我说开始才写）：
1. ~~`AmapProperties` / `AlongProperties`（读配置 + fail-fast）~~ ✅
2. ~~高德定位封装（Feign，v5 place/text 已 Postman 实测调通）~~ ✅
3. ~~`DetourCalculator`（纯几何 + 单测，8 例全绿）~~ ✅
4. ~~`AlongService` + `AlongController`（串起 `/along`，Postman 端到端已通）~~ ✅

## 8. 红线（违反立刻停手问我）

1. 不加 MVP 范围外功能（登录/评分/前端/并发）
2. 不换技术栈、不改包名、不擅自加 starter / 框架（Feign 已批准；MyBatis 等其他框架仍需先问我）
3. 真实高德 key 只在 `application-local.yml`（git 忽略），绝不入 git
4. **未经我明确说「开始改代码」，不写/不改任何代码文件**
5. scope 模糊先问再写
6. 小步提交，一个功能一个 commit

## 9. 常见坑

- 起点/终点定位用 **place/text**，**不要用 geocode**（对"奥森公园"报 30001）
- **全站 v5 2.0**：定位/周边共用 `AmapV5PoiResponse`，路径共用 `AmapV5RouteResponse`
- v5 **路径要坐标串必须传 `show_fields=polyline`**（默认 steps 无坐标）；**POI 要 `tel` 传 `show_fields=business`**（在 `poi.business.tel`，嵌套）
- v5 城市入参是 **`region`/`city_limit`**（≠v3 `city`/`citylimit`，旧名兼容但用官方名）
- **分类参数用 `category=冷饮`（传名字）**，后端 `DictUtils.getValue()` 翻译成 types 编码；不要让前端/用户传裸编码
- 咖啡厅 types 编码是 **`050500`**（不是 `050300`，那是快餐厅），完整编码表见 Attachment02 xlsx
- **QPS 限流（免费版单 key 3 QPS）**：多 key 轮询（`amap.keys` 列表）+ 3 并发采集 + 每线程发请求前 `sleep 150ms`；采样间隔 1000m 减少请求数
- **报错分类**：高德 `status!=1`（key错/限流）→ 502；`status=1` 但 `pois空` → 400（地名查不到）；全程候选空 → 404
- Windows 控制台中文乱码是 GBK 显示问题，文件本身 UTF-8 正常，不用改文件
