# 路径规划2.0（newroute）

>
> 来源：[https://lbs.amap.com/api/webservice/guide/api/newroute](https://lbs.amap.com/api/webservice/guide/api/newroute)
> 已剔除：产品介绍、功能介绍、流量限制、使用说明

## 驾车路线规划

### 驾车路线规划 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/direction/driving?parameters](https://restapi.amap.com/v5/direction/driving?parameters) | GET，当参数过长导致请求失败时，需要使用 POST 方式请求 |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数 | 说明 | 是否必填 | 缺省值 |  |
| --- | --- | --- | --- | --- |
| key | 高德Key，用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |  |
| origin | 起点经纬度，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |  |
| destination | 目的地，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |  |
| destination_type | 终点的 poi 类别，当用户知道终点 POI 的类别时候，建议填充此值 | 否 | 无 |  |
| origin_id | 起点 POI ID，起点为 POI 时，建议填充此值，可提升路线规划准确性 | 否 | 无 |  |
| destination_id | 目的地 POI ID，目的地为 POI 时，建议填充此值，可提升路径规划准确性 | 否 | 无 |  |
| strategy | 驾车算路策略   0：速度优先（只返回一条路线），此路线不一定距离最短   1：费用优先（只返回一条路线），不走收费路段，且耗时最少的路线   2：常规最快（只返回一条路线）综合距离/耗时规划结果   32：默认，高德推荐，同高德地图APP默认   33：躲避拥堵   34：高速优先   35：不走高速   36：少收费   37：大路优先   38：速度最快   39：躲避拥堵＋高速优先   40：躲避拥堵＋不走高速   41：躲避拥堵＋少收费   42：少收费＋不走高速   43：躲避拥堵＋少收费＋不走高速   44：躲避拥堵＋大路优先   45：躲避拥堵＋速度最快 | 否 | 32 |  |
| waypoints | 途经点，途径点坐标串，默认支持1个有序途径点。多个途径点坐标按顺序以英文分号`;`分隔。最大支持16个途经点。 | 否 | 无 |  |
| avoidpolygons | 避让区域，区域避让，默认支持1个避让区域，每个区域最多可有16个顶点；多个区域坐标按顺序以英文竖线符号分隔，如果是四边形则有四个坐标点，如果是五边形则有五个坐标点；最大支持32个避让区域。   每个避让区域不能超过81平方公里，否则避让区域会失效。 | 否 | 无 |  |
| plate | 车牌号码，车牌号，如 京AHA322，支持6位传统车牌和7位新能源车牌，用于判断限行相关。 | 否 | 无 |  |
| cartype | 车辆类型   0：普通燃油汽车   1：纯电动汽车   2：插电式混动汽车 | 否 | 0 |  |
| ferry | 是否使用轮渡   0:使用渡轮   1:不使用渡轮 | 否 | 0 |  |
| show_fields | 返回结果控制，show_fields 用来筛选 response 结果中可选字段。show_fields的使用需要遵循如下规则：   1、具体可指定返回的字段类请见下方返回结果说明中的“show_fields”内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段； | 否 | 空 |  |
| sig | 数字签名，请参考数字签名获取和使用方法 | 否 | 无 |  |
| output | 返回结果格式类型，可选值：JSON | 否 | json |  |
| callback | 回调函数，callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |  |

### 服务示例

```
https://restapi.amap.com/v5/direction/driving?origin=116.434307,39.90909&destination=116.434446,39.90816&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 路径规划方案总数 |
| route | object | 返回的规划方案列表 |
| origin | string | 起点经纬度 |
| destination | string | 终点经纬度 |
| taxi_cost | string | 预计出租车费用，单位：元 |
| paths | object | 算路方案详情 |
| distance | string | 方案距离，单位：米 |
| restriction | string | 0 代表限行已规避或未限行，即该路线没有限行路段   1 代表限行无法规避，即该线路有限行路段 |
| steps | object | 路线分段 |
| instruction | string | 行驶指示 |
| orientation | string | 进入道路方向 |
| road_name | string | 分段道路名称 |
| step_distance | string | 分段距离信息 |

>
> 注意以下字段如果需要返回，需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | cost | | object | 设置后可返回方案所需时间及费用成本 |
> |   duration | | string | 线路耗时，分段 step 中的耗时，单位：秒 |
> |   tolls | | string | 此路线道路收费，单位：元，包括分段信息 |
> |   toll_distance | | string | 收费路段里程，单位：米，包括分段信息 |
> |   toll_road | | string | 主要收费道路 |
> |   traffic_lights | | string | 方案中红绿灯个数，单位：个 |
> | tmcs | | object | 设置后可返回分段路况详情 |
> |   tmc_status | | string | 路况信息，包括：未知、畅通、缓行、拥堵、严重拥堵 |
> |   tmc_distance | | string | 从当前坐标点开始 step 中路况相同的距离 |
> |   tmc_polyline | | string | 此段路况涉及的道路坐标点串，点间用`,`分隔 |
> | navi | | object | 设置后可返回详细导航动作指令 |
> |   action | | string | 导航主要动作指令 |
> |   assistant_action | | string | 导航辅助动作指令 |
> | cities | | object | 设置后可返回分段途径城市信息 |
> |   adcode | | string | 途径区域编码 |
> |   citycode | | string | 途径城市编码 |
> |   city | | string | 途径城市名称 |
> |     district | | object | 途径区县信息 |
> |     name | | string | 途径区县名称 |
> |     adcode | | string | 途径区县 adcode |
> | polyline | | string | 设置后可返回分路段坐标点串，两点间用`;`分隔 |

---

## 步行路线规划

### 步行路线规划 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/direction/walking?parameters](https://restapi.amap.com/v5/direction/walking?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数 | 说明 | 是否必填 | 缺省值 |
| --- | --- | --- | --- |
| key | 高德Key，用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |
| origin | 起点信息，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| destination | 目的地信息，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| origin_id | 起点 POI ID，起点为 POI 时，建议填充此值，可提升路线规划准确性 | 否 | 无 |
| destination_id | 目的地 POI ID，目的地为 POI 时，建议填充此值，可提升路线规划准确性 | 否 | 无 |
| alternative_route | 返回路线条数   1：多备选路线中第一条路线   2：多备选路线中前两条路线   3：多备选路线中三条路线   不传则默认返回一条路线方案 | 否 | 空 |
| show_fields | 返回结果控制，show_fields 用来筛选 response 结果中可选字段。   1、具体可指定返回的字段类请见下方返回结果说明中的“show_fields”内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |
| sig | 数字签名，请参考数字签名获取和使用方法 | 否 | 无 |
| isindoor | 是否需要室内算路   0：不需要   1：需要 | 否 | 0 |
| output | 返回结果格式类型，可选值：JSON | 否 | json |
| callback | 回调函数，callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |

### 服务示例

```
https://restapi.amap.com/v5/direction/walking?isindoor=0&origin=116.466485,39.995197&destination=116.46424,40.020642&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 路径规划方案总数 |
| route | object | 返回的规划方案列表 |
| origin | string | 起点经纬度 |
| destination | string | 终点经纬度 |
| paths | object | 算路方案详情 |
| distance | string | 方案距离，单位：米 |
| steps | object | 路线分段 |
| instruction | string | 步行指示 |
| orientation | string | 进入道路方向 |
| road_name | string | 分段道路名称 |
| step_distance | string | 分段距离信息 |

>
> 注意以下字段如果需要返回，需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | cost | | object | 设置后可返回方案所需时间及费用成本。注意：steps 中不返回 taxi 字段。 |
> |   duration | | string | 线路耗时，包括方案总耗时及分段 step 中的耗时，单位：秒 |
> |   taxi | | string | 预估打车费用 |
> | navi | | object | 设置后可返回详细导航动作指令 |
> |   action | | string | 导航主要动作指令 |
> |   assistant_action | | string | 导航辅助动作指令 |
> |   walk_type | | string | 算路结果中存在的道路类型：  0，普通道路 1，人行横道 3，地下通道 4，过街天桥  5，地铁通道 6，公园 7，广场 8，扶梯 9，直梯  10，索道 11，空中通道 12，建筑物穿越通道  13，行人通道 14，游船路线 15，观光车路线 16，滑道  18，扩路 19，道路附属连接线 20，阶梯 21，斜坡  22，桥 23，隧道 30，轮渡 |
> | polyline | | string | 设置后可返回分路段坐标点串，两点间用`,`分隔 |

---

## 骑行路线规划

### 骑行路线规划 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/direction/bicycling?parameters](https://restapi.amap.com/v5/direction/bicycling?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数 | 说明 | 是否必填 | 缺省值 |
| --- | --- | --- | --- |
| key | 高德Key，用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |
| origin | 起点经纬度，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| destination | 目的地，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| show_fields | 返回结果控制，show_fields 用来筛选 response 结果中可选字段。   1、具体可指定返回的字段类请见下方返回结果说明中的“show_fields”内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |
| sig | 数字签名，请参考数字签名获取和使用方法 | 否 | 无 |
| output | 返回结果格式类型，可选值：JSON | 否 | json |
| callback | 回调函数，callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |

### 服务示例

```
https://restapi.amap.com/v5/direction/bicycling?origin=116.466485,39.995197&destination=116.46424,40.020642&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 路径规划方案总数 |
| route | object | 返回的规划方案列表 |
| origin | string | 起点经纬度 |
| destination | string | 终点经纬度 |
| paths | object | 算路方案详情 |
| distance | string | 方案距离，单位：米 |
| steps | object | 路线分段 |
| instruction | string | 骑行指示 |
| orientation | string | 进入道路方向 |
| road_name | string | 分段道路名称 |
| step_distance | string | 分段距离信息 |

>
> 注意以下字段如果需要返回，需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | cost | | object | 设置后可返回方案所需时间 |
> |   duration | | string | 线路耗时，单位：秒 |
> | navi | | object | 设置后可返回详细导航动作指令 |
> |   action | | string | 导航主要动作指令 |
> |   assistant_action | | string | 导航辅助动作指令 |
> |   walk_type | | string | 道路类型，同步行 |
> | polyline | | string | 设置后可返回分路段坐标点串，两点间用`,`分隔 |

---

## 电动车路线规划

### 电动车（骑行）路线规划 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/direction/electrobike?parameters](https://restapi.amap.com/v5/direction/electrobike?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数 | 说明 | 是否必填 | 缺省值 |
| --- | --- | --- | --- |
| key | 高德Key，用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |
| origin | 起点经纬度，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| destination | 目的地，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| alternative_route | 返回方案条数   1：多备选路线中第一条路线   2：多备选路线中前两条路线   3：多备选路线中三条路线   不传则默认返回一条路线方案 | 否 | 空 |
| show_fields | 返回结果控制，show_fields 用来筛选 response 结果中可选字段。   1、具体可指定返回的字段类请见下方返回结果说明中的“show_fields”内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |
| sig | 数字签名，请参考数字签名获取和使用方法 | 否 | 无 |
| output | 返回结果格式类型，可选值：JSON | 否 | json |
| callback | 回调函数，callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |

### 服务示例

```
https://restapi.amap.com/v5/direction/electrobike?origin=116.466485,39.995197&destination=116.46424,40.020642&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 路径规划方案总数 |
| route | object | 返回的规划方案列表 |
| origin | string | 起点经纬度 |
| destination | string | 终点经纬度 |
| paths | object | 算路方案详情 |
| distance | string | 方案距离，单位：米 |
| steps | object | 路线分段 |
| instruction | string | 行驶指示 |
| orientation | string | 进入道路方向 |
| road_name | string | 分段道路名称 |
| step_distance | string | 分段距离信息 |

>
> 注意以下字段如果需要返回，需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | cost | | object | 设置后可返回方案耗时 |
> |   duration | | string | 线路耗时，单位：秒 |
> | navi | | object | 设置后可返回详细导航动作指令 |
> |   action | | string | 导航主要动作指令 |
> |   assistant_action | | string | 导航辅助动作指令 |
> |   walk_type | | string | 道路类型，同步行 |
> | polyline | | string | 设置后可返回分路段坐标点串，两点间用`,`分隔 |

---

## 公交路线规划

### 公交路线规划 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/direction/transit/integrated?parameters](https://restapi.amap.com/v5/direction/transit/integrated?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数 | 说明 | 是否必填 | 缺省值 |
| --- | --- | --- | --- |
| key | 高德Key，用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |
| origin | 起点经纬度，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| destination | 目的地经纬度，经度在前，纬度在后，经度和纬度用`,`分割，经纬度小数点后不得超过6位。 | 是 | 无 |
| originpoi | 起点 POI ID   1、起点 POI ID 与起点经纬度均填写时，服务使用起点 POI ID；   2、该字段必须和目的地 POI ID 成组使用。 | 否 | 无 |
| destinationpoi | 目的地 POI ID   1、目的地 POI ID 与目的地经纬度均填写时，服务使用目的地 POI ID；   2、该字段必须和起点 POI ID 成组使用。 | 否 | 无 |
| ad1 | 起点所在行政区域编码，仅支持 adcode，参考行政区域编码表 | 否 | 无 |
| ad2 | 终点所在行政区域编码，仅支持 adcode，参考行政区域编码表 | 否 | 无 |
| city1 | 起点所在城市，仅支持 citycode，相同时代表同城，不同时代表跨城 | 是 | 无 |
| city2 | 目的地所在城市，仅支持 citycode，相同时代表同城，不同时代表跨城 | 是 | 无 |
| strategy | 公共交通换乘策略   0：推荐模式，综合权重，同高德APP默认   1：最经济模式，票价最低   2：最少换乘模式，换乘次数少   3：最少步行模式，尽可能减少步行距离   4：最舒适模式，尽可能乘坐空调车   5：不乘地铁模式，不乘坐地铁路线   6：地铁图模式，起终点都是地铁站（地铁图模式下 originpoi 及 destinationpoi 为必填项）   7：地铁优先模式，步行距离不超过4KM   8：时间短模式，方案花费总时间最少 | 否 | 0 |
| AlternativeRoute | 返回方案条数，可传入1-10的阿拉伯数字，代表返回的不同条数。 | 否 | 5 |
| nightflag | 考虑夜班车   0：不考虑夜班车   1：考虑夜班车 | 否 | 0 |
| date | 请求日期，例如:2013-10-28 | 否 | 空 |
| time | 请求时间，例如:9-54 | 否 | 空 |
| show_fields | 返回结果控制，show_fields 用来筛选 response 结果中可选字段。   1、具体可指定返回的字段类请见下方返回结果说明中的“show_fields”内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |
| sig | 数字签名，请参考数字签名获取和使用方法 | 否 | 无 |
| output | 返回结果格式类型，可选值：JSON | 否 | json |
| callback | 回调函数，callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |

### 服务示例

```
https://restapi.amap.com/v5/direction/transit/integrated?origin=116.466485,39.995197&destination=116.46424,40.020642&key=<用户的key>&city1=010&city2=010
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 路径规划方案总数 |
| route | object | 返回的规划方案列表 |
| origin | string | 起点经纬度 |
| destination | string | 终点经纬度 |
| transits | object | 公交方案列表 |
| distance | string | 本条路线的总距离，单位：米 |
| nightflag | string | 0：非夜班车；1：夜班车 |
| segments | object | 路线分段 |
| walking | string | 此分段中需要步行导航的信息 |
| steps | - | 步行路段详情 |
| bus | string | 此分段中需要公交导航的信息 |
| steps | - | 公交路段详情 |
| railway | string | 此分段中需要火车路段详情 |
| steps | - | 火车路段详情 |
| ferry | string | 轮渡信息 |

>
> 注意以下字段如果需要返回，需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | cost | | object | 耗时、票价信息 |
> |   duration | | string | 总耗时，单位：秒 |
> |   fare | | string | 总票价，单位：元 |
> | polyline | | string | 路线坐标串 |

---

## 附：公交返回 segments 内部结构（实测 2026-11）

> 官方文档只列到 segments 层就断了，以下为实测 v5/direction/transit/integrated 返回（origin=天安门，destination=望京，city1=010）。

### 实测结构树

```
route
├── origin / destination / distance（整条路线）
└── transits[]                          ← 公交方案列表（count=5 个方案）
     ├── distance（本方案总距离）
     ├── walking_distance（本方案总步行距离）
     ├── nightflag（0 非夜班 / 1 夜班）
     └── segments[]                     ← 本方案的"乘车腿"列表
          │                            ⚠️ 一个 segment = 一次"乘车腿"：
          │                            先 walking 走到站 + 再 bus 乘车
          │                            （walking.destination ≈ bus.departure_stop）
          │
          ├── walking（本腿的步行接驳部分，几乎每条腿都有）
          │    ├── origin（本腿起点 = 上一腿 bus 的下车站）
          │    ├── destination（本腿终点 = 本腿 bus 的上车站）
          │    ├── distance（步行距离，米）
          │    └── steps[]
          │         ├── instruction（"步行391米左转"）
          │         ├── road（路名，空串表示无名路）
          │         └── distance（此步距离）
          │         ⚠️ 不传 show_fields 时无 polyline / duration / action
          │
          ├── bus（本腿的乘车部分；最后一腿走到终点时没有此字段）
          │    └── buslines[]
          │         ├── departure_stop（上车站）
          │         │    ├── name（"天安门西"）
          │         │    ├── id（站点 ID）
          │         │    ├── location（"116.391278,39.907472"）← ✅ 基础返回
          │         │    └── entrance（出入口，地铁才有）
          │         │         ├── name（"B东北口"）
          │         │         └── location
          │         ├── arrival_stop（下车站，结构同上，多一个 exit）
          │         │    └── exit（出口，如"A西北口"）
          │         ├── name（线路名，"地铁1号线八通线(苹果园--环球度假区)"）
          │         ├── id（线路 ID）
          │         ├── type（"地铁线路" / "普通公交线路"）
          │         ├── distance（本段行驶距离，米）
          │         ├── start_time / end_time（首末班，格式"0509"=05:09）
          │         ├── station_start_time / station_end_time（本站首末班）
          │         ├── via_num（途经站数）
          │         └── via_stops[]（途经站，结构同 departure_stop，无 entrance/exit）
          │              ├── name
          │              ├── id
          │              └── location
          │
          └── taxi（仅混合方案：先打车到地铁站再换乘公交）
               ├── distance / price / drivetime
               ├── startpoint / startname
               └── endpoint / endname
```

### 实测要点

1. **segment 是"乘车腿"不是"步行段/公交段"**：每个 segment 自带 walking（步行接驳）+ bus（乘车）两部分；walking.destination ≈ bus.departure_stop.location
2. **站点坐标是基础返回**：departure_stop.location / arrival_stop.location / via_stops[].location 不传 show_fields 就有
3. **换乘衔接靠坐标链**：上一腿 bus.arrival_stop ≈ 本腿 walking.origin；最后一腿只有 walking（出站走到终点），无 bus
4. **混合方案有独立 taxi 段**：实测第 3 个方案是"先打车 3.2km 到东四，再坐地铁"——提取站点时要判空 `segment.bus != null`
5. **bus 是统称**：buslines[].type 区分"地铁线路"/"普通公交线路"，同一数组，采样不用区分
6. **空数组坑**：`via_stops` 可能是空数组 `[]`（如 via_num=0 时），遍历时要判空

