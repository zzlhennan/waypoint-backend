# 搜索POI 2.0

>
> 来源：[https://lbs.amap.com/api/webservice/guide/api-advanced/newpoisearch#t3](https://lbs.amap.com/api/webservice/guide/api-advanced/newpoisearch#t3)
> 已剔除：产品概述、功能介绍、使用说明

## 关键字搜索

### 关键字搜索 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/place/text?parameters](https://restapi.amap.com/v5/place/text?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数名 | 含义 | 规则说明 | 是否必须 | 缺省值 |  |
| --- | --- | --- | --- | --- | --- |
| key | 高德Key | 用户在高德地图官网申请 Web 服务 API 类型Key | 是 | 无 |  |
| keywords | 地点关键字 | 需要被检索的地点文本信息。   只支持一个关键字 ，文本总长度不可超过80字符 | 二选一必填（keywords / types） | 无 |  |
| types | 指定地点类型 | 地点文本搜索接口支持按照设定的 POI 类型限定地点搜索结果；地点类型与 poi typecode 是同类内容，可以传入多个 poi typecode，相互之间用` `分隔，内容可以参考 POI 分类码表；地点（POI）列表的排序会按照高德搜索能力进行综合权重排序； | 二选一必填（keywords / types） | 无 |  |
| region | 搜索区划 | 增加指定区域内数据召回权重，如需严格限制召回数据在区域内，请搭配使用 city_limit 参数，可输入 citycode，adcode，cityname；cityname 仅支持城市级别和中文，如"北京市"。 | 否 | 无，默认全国范围内搜索 |  |
| langCode | 返回结果语言   说明：POI 多语言搜索为高级服务，如有需要，请通过工单进行商务咨询。 | 默认：zh（中文）   可选：en（英文） | 否 | zh |  |
| city_limit | 指定城市数据召回限制 | 可选值：true/false   为 true 时，仅召回 region 对应区域内数据。 | 否 | false |  |
| show_fields | 返回结果控制 | show_fields 用来筛选 response 结果中可选字段。show_fields 的使用需要遵循如下规则：   1、具体可指定返回的字段类请见下方返回结果说明中的"show_fields"内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |  |
| page_size | 当前分页展示的数据条数 | page_size 的取值1‑25 | 否 | 10 |  |
| page_num | 请求第几分页 | 请求第几分页 | 否 | 1 |  |
| sig | 数字签名 | 请参考数字签名获取和使用方法 | 否 | 无 |  |
| output | 返回结果格式类型 | 默认格式为 json，目前只支持 json 格式； | 否 | json |  |
| callback | 回调函数 | callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |  |

### 服务示例

```
https://restapi.amap.com/v5/place/text?keywords=北京大学&types=141201&region=北京市&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅info状态表 |
| count | string | 单次请求返回的实际 poi 点的个数 |
| pois | object | 返回的 poi 完整集合 |
| poi | object | 单个 poi 内包含的完整返回数据 |
| name | string | poi 名称 |
| id | string | poi 唯一标识 |
| parent | string | 父 POI 的 ID，当前 POI 如果有父 POI，则返回父 POI 的 ID。可能为空 |
| distance | string | 离中心点距离，单位米；仅在周边搜索的时候有值返回 |
| location | string | poi 经纬度 |
| type | string | poi 所属类型 |
| typecode | string | poi 分类编码 |
| pname | string | poi 所属省份 |
| cityname | string | poi 所属城市 |
| adname | string | poi 所属区县 |
| address | string | poi 详细地址 |
| pcode | string | poi 所属省份编码 |
| adcode | string | poi 所属区域编码 |
| citycode | string | poi 所属城市编码 |

>
> 注意以下字段如需返回需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | children | | object | 设置后返回子 POI 信息 |
> |   id | | string | 子 poi 唯一标识 |
> |   name | | string | 子 poi 名称 |
> |   location | | string | 子 poi 经纬度 |
> |   address | | string | 子 poi 详细地址 |
> |   subtype | | string | 子 poi 所属类型 |
> |   typecode | | string | 子 poi 分类编码 |
> |   sname | | string | 子 poi 分类信息 |
> | business | | object | 设置后返回 poi 商业信息 |
> |   business_area | | string | poi 所属商圈 |
> |   opentime_today | | string | poi 今日营业时间，如 08:30‑17:30 08:30‑09:00 12:00‑13:30 09:00‑13:00 |
> |   opentime_week | | string | poi 营业时间描述，如 周一至周五:08:30‑17:30(延时服务时间:08:30‑09:00；12:00‑13:30)；周六延时服务时间:09:00‑13:00(法定节假日除外) |
> |   tel | | string | poi 的联系电话 |
> |   tag | | string | poi 特色内容，目前仅在美食poi下返回 |
> |   rating | | string | poi 评分，目前仅在餐饮、酒店、景点、影院类 POI 下返回 |
> |   cost | | string | poi 人均消费，目前仅在餐饮、酒店、景点、影院类 POI 下返回 |
> |   parking_type | | string | 停车场类型（地下、地面、路边），目前仅在停车场类 POI 下返回 |
> |   alias | | string | poi 的别名，无别名时不返回 |
> |   keytag | | string | poi 标识，用于确认poi信息类型 |
> |   rectag | | string | 用于再次确认信息类型 |
> | indoor | | object | 设置后返回室内相关信息 |
> |   indoor_map | | string | 是否有室内地图标志，1为有，0为没有 |
> |   cpid | | string | 如果当前 POI 为建筑物类 POI，则 cpid 为自身 POI ID；如果当前 POI 为商铺类 POI，则 cpid 为其所在建筑物的 POI ID。indoor_map 为0时不返回 |
> |   floor | | string | 楼层索引，一般会用数字表示，例如8；indoor_map 为0时不返回 |
> |   truefloor | | string | 所在楼层，一般会带有字母，例如F8；indoor_map 为0时不返回 |
> | navi | | object | 设置后返回导航位置相关信息 |
> |   navi_poiid | | string | poi 对应的导航引导点坐标。大型面状 POI 的导航引导点，一般为各类出入口，方便结合导航、路线规划等服务使用 |
> |   entr_location | | string | poi 的入口经纬度坐标 |
> |   exit_location | | string | poi 的出口经纬度坐标 |
> |   gridcode | | string | poi 的地理格 id |
> | photos | | object | 设置后返回 poi 图片相关信息 |
> |   title | | string | poi 的图片介绍 |
> |   url | | string | poi 图片的下载链接 |

---

## 周边搜索

### 周边搜索 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/place/around?parameters](https://restapi.amap.com/v5/place/around?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数名 | 含义 | 规则说明 | 是否必须 | 缺省值 |  |
| --- | --- | --- | --- | --- | --- |
| key | 高德Key | 用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |  |
| keywords | 地点关键字 | 需要被检索的地点文本信息。   只支持一个关键字 ，文本总长度不可超过80字符 | 否 | 无 |  |
| types | 指定地点类型 | 地点文本搜索接口支持按照设定的POI类型限定地点搜索结果；地点类型与 poi typecode 是同类内容，可以传入多个 poi typecode，相互之间用` `分隔，内容可以参考 POI 分类码表；地点（POI）列表的排序会按照高德搜索能力进行综合权重排序；   当 keywords 和 types 均为空的时候，默认指定 types 为050000（餐饮服务）、070000（生活服务）、120000（商务住宅） | 否 | 050000（餐饮服务）   070000（生活服务）   120000（商务住宅） |
| location | 中心点坐标 | 圆形区域检索中心点，不支持多个点。经度和纬度用`,`分割，经度在前，纬度在后，经纬度小数点后不得超过6位 | 是 | 无 |  |
| radius | 搜索半径 | 取值范围:0‑50000，大于50000时按默认值，单位：米 | 否 | 5000 |  |
| sortrule | 排序规则 | 规定返回结果的排序规则。   按距离排序：distance；综合排序：weight   sortrule参数设置距离排序在只传keywords参数的情况下不生效。 | 否 | distance |  |
| region | 搜索区划 | 增加指定区域内数据召回权重，如需严格限制召回数据在区域内，请搭配使用 city_limit 参数，可输入行政区划名或对应 citycode 或 adcode | 否 | 无，默认全国范围内搜索 |  |
| langCode | 返回结果语言   说明：POI 多语言搜索为高级服务，如有需要，请通过工单进行商务咨询。 | 默认：zh（中文）   可选：en（英文） | 否 | zh |  |
| city_limit | 指定城市数据召回限制 | 可选值：true/false   为 true 时，仅召回 region 对应区域内数据 | 否 | false |  |
| show_fields | 返回结果控制 | show_fields 用来筛选 response 结果中可选字段。show_fields 的使用需要遵循如下规则：   1、具体可指定返回的字段类请见下方返回结果说明中的"show_fields"内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |  |
| page_size | 当前分页展示的数据条数 | page_size 的取值1‑25 | 否 | 10 |  |
| page_num | 请求第几分页 | 请求第几分页 | 否 | 1 |  |
| sig | 数字签名 | 请参考数字签名获取和使用方法 | 否 | 无 |  |
| output | 返回结果格式类型 | 默认格式为 json，目前只支持 json 格式； | 否 | json |  |
| callback | 回调函数 | callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |  |

### 服务示例

```
https://restapi.amap.com/v5/place/around?location=116.473168,39.993015&radius=10000&types=011100&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 单次请求返回的实际 poi 点的个数 |
| pois | object | 返回的 poi 完整集合 |
| poi | object | 单个 poi 内包含的完整返回数据 |
| name | string | poi 名称 |
| id | string | poi 唯一标识 |
| parent | string | 父 POI 的 ID，当前 POI 如果有父 POI，则返回父 POI 的 ID。可能为空 |
| location | string | poi 经纬度 |
| distance | string | 离中心点距离，单位米 |
| type | string | poi 所属类型 |
| typecode | string | poi 分类编码 |
| pname | string | poi 所属省份 |
| cityname | string | poi 所属城市 |
| adname | string | poi 所属区县 |
| address | string | poi 详细地址 |
| pcode | string | poi 所属省份编码 |
| adcode | string | poi 所属区域编码 |
| citycode | string | poi 所属城市编码 |

>
> 注意以下字段如需返回需要通过`show_fields`进行参数类设置
> | show_fields | 子字段 | 类型 | 说明 |
> | --- | --- | --- | --- |
> | children | | object | 设置后返回子 POI 信息 |
> |   id | | string | 子 poi 唯一标识 |
> |   name | | string | 子 poi 名称 |
> |   location | | string | 子 poi 经纬度 |
> |   address | | string | 子 poi 详细地址 |
> |   subtype | | string | 子 poi 所属类型 |
> |   typecode | | string | 子 poi 分类编码 |
> |   sname | | string | 子 poi 分类信息 |
> | business | | object | 设置后返回 poi 商业信息 |
> |   business_area | | string | poi 所属商圈 |
> |   opentime_today | | string | poi 今日营业时间 |
> |   opentime_week | | string | poi 营业时间描述 |
> |   tel | | string | poi 的联系电话 |
> |   tag | | string | poi 特色内容，目前仅在美食 poi 下返回 |
> |   rating | | string | poi 评分，目前仅在餐饮、酒店、景点、影院类 POI 下返回 |
> |   cost | | string | poi 人均消费，目前仅在餐饮、酒店、景点、影院类 POI 下返回 |
> |   parking_type | | string | 停车场类型（地下、地面、路边），目前仅在停车场类 POI 下返回 |
> |   alias | | string | poi 的别名，无别名时不返回 |
> |   keytag | | string | poi 标识，用于确认poi信息类型 |
> |   rectag | | string | 用于再次确认信息类型 |
> | indoor | | object | 设置后返回室内相关信息 |
> |   indoor_map | | string | 是否有室内地图标志，1为有，0为没有 |
> |   cpid | | string | 如果当前 POI 为建筑物类 POI，则 cpid 为自身 POI ID；如果当前 POI 为商铺类 POI，则 cpid 为其所在建筑物的 POI ID。indoor_map 为0时不返回 |
> |   floor | | string | 楼层索引，一般会用数字表示，例如8；indoor_map 为0时不返回 |
> |   truefloor | | string | 所在楼层，一般会带有字母，例如F8；indoor_map 为0时不返回 |
> | navi | | object | 设置后返回导航位置相关信息 |
> |   navi_poiid | | string | poi 对应的导航引导点坐标。大型面状 POI 的导航引导点，一般为各类出入口，方便结合导航、路线规划等服务使用 |
> |   entr_location | | string | poi 的入口经纬度坐标 |
> |   exit_location | | string | poi 的出口经纬度坐标 |
> |   gridcode | | string | poi 的地理格 id |
> | photos | | object | 设置后返回 poi 图片相关信息 |
> |   title | | string | poi 的图片介绍 |
> |   url | | string | poi 图片的下载链接 |

---

## 多边形区域搜索

### 多边形区域搜索 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/place/polygon?parameters](https://restapi.amap.com/v5/place/polygon?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数名 | 含义 | 规则说明 | 是否必须 | 缺省值 |  |
| --- | --- | --- | --- | --- | --- |
| key | 高德Key | 用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |  |
| polygon | 多边形区域 | 多个坐标对集合，坐标对用` `分割。多边形为矩形时，可传入左上右下两顶点坐标对；其他情况下首尾坐标对需相同。 | 是 | 无 |  |
| keywords | 地点关键字 | 需要被检索的地点文本信息。   只支持一个关键字 ，文本总长度不可超过80字符 | 否 | 无 |  |
| types | 指定地点类型 | 地点文本搜索接口支持按照设定的 POI 类型限定地点搜索结果；地点类型与 poi typecode 是同类内容，可以传入多个 poi typecode，相互之间用` `分隔，内容可以参考 POI 分类码表；地点（POI）列表的排序会按照高德搜索能力进行综合权重排序； | 否 | 120000（商务住宅）   150000（交通设施服务） |
| show_fields | 返回结果控制 | show_fields 用来筛选 response 结果中可选字段。show_fields 的使用需要遵循如下规则：   1、具体可指定返回的字段类请见下方返回结果说明中的"show_fields"内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields 未设置时，只返回基础信息类内字段。 | 否 | 空 |  |
| langCode | 返回结果语言   说明：POI 多语言搜索为高级服务，如有需要，请通过工单进行商务咨询。 | 默认：zh（中文）   可选：en（英文） | 否 | zh |  |
| page_size | 当前分页展示的数据条数 | page_size 的取值1‑25 | 否 | 10 |  |
| page_num | 请求第几分页 | 请求第几分页 | 否 | 1 |  |
| sig | 数字签名 | 请参考数字签名获取和使用方法 | 否 | 无 |  |
| output | 返回结果格式类型 | 默认格式为 json，目前只支持 json 格式； | 否 | json |  |
| callback | 回调函数 | callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |  |

### 服务示例

```
https://restapi.amap.com/v5/place/polygon?polygon=116.460988,40.006919|116.48231,40.007381|116.47516,39.99713|116.472596,39.985227|116.45669,39.984989|116.460988,40.006919&keywords=肯德基&types=050301&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| count | string | 单次请求返回的实际 poi 点的个数 |
| pois | object | 返回的 poi 完整集合 |
| poi | object | 单个 poi 内包含的完整返回数据 |
| name | string | poi 名称 |
| id | string | poi 唯一标识 |
| parent | string | 父 POI 的 ID，当前 POI 如果有父 POI，则返回父 POI 的 ID。可能为空 |
| distance | string | 离中心点距离，单位米；仅在周边搜索的时候有值返回 |
| location | string | poi 经纬度 |
| type | string | poi 所属类型 |
| typecode | string | poi 分类编码 |
| pname | string | poi 所属省份 |
| cityname | string | poi 所属城市 |
| adname | string | poi所属区县 |
| address | string | poi 详细地址 |
| pcode | string | poi 所属省份编码 |
| adcode | string | poi 所属区域编码 |
| citycode | string | poi 所属城市编码 |

---

## ID搜索

### ID搜索 API 服务地址

| URL | 请求方式 |
| --- | --- |
| [https://restapi.amap.com/v5/place/detail?parameters](https://restapi.amap.com/v5/place/detail?parameters) | GET |

parameters 代表的参数包括必填参数和可选参数。所有参数均使用和号字符(&)进行分隔。下面的列表枚举了这些参数及其使用规则。

### 请求参数

| 参数名 | 含义 | 规则说明 | 是否必须 | 缺省值 |  |
| --- | --- | --- | --- | --- | --- |
| key | 高德Key | 用户在高德地图官网申请 Web 服务 API 类型 Key | 是 | 无 |  |
| id | poi唯一标识 | 最多可以传入10个 id，多个 id 之间用` `分隔。 | 是 | 无 |  |
| show_fields | 返回结果控制 | show_fields 用来筛选 response 结果中可选字段。show_fields 的使用需要遵循如下规则：   1、具体可指定返回的字段类请见下方返回结果说明中的"show_fields"内字段类型；   2、多个字段间采用`,`进行分割；   3、show_fields未设置时，只返回基础信息类内字段。 | 否 | 空 |  |
| langCode | 返回结果语言   说明：POI 多语言搜索为高级服务，如有需要，请通过工单进行商务咨询。 | 默认：zh（中文）   可选：en（英文） | 否 | zh |  |
| sig | 数字签名 | 请参考数字签名获取和使用方法 | 否 | 无 |  |
| output | 返回结果格式类型 | 默认格式为 json，目前只支持 json 格式； | 否 | json |  |
| callback | 回调函数 | callback 值是用户定义的函数名称，此参数只在 output 参数设置为 JSON 时有效。 | 否 | 无 |  |

### 服务示例

```
https://restapi.amap.com/v5/place/detail?id=B000A7BM4H|B0FFKEPXS2&key=<用户的key>
```

### 返回结果

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| status | string | 本次 API 访问状态，如果成功返回1，如果失败返回0。 |
| info | string | 访问状态值的说明，如果成功返回"ok"，失败返回错误原因，具体见错误码说明。 |
| infocode | string | 返回状态说明,10000代表正确,详情参阅 info 状态表 |
| pois | object | 完整的 POI 列表 |
| poi | object | 单个 POI 返回的数据字段 |
| name | string | poi 名称 |
| id | string | poi 唯一标识 |
| parent | string | 父 POI 的 ID，当前 POI 如果有父 POI，则返回父 POI 的 ID。可能为空 |
| distance | string | 离中心点距离，单位米；仅在周边搜索的时候有值返回 |
| location | string | poi 经纬度 |
| type | string | poi 所属类型 |
| typecode | string | poi 分类编码 |
| pname | string | poi 所属省份 |
| cityname | string | poi 所属城市 |
| adname | string | poi 所属区县 |
| address | string | poi 详细地址 |
| pcode | string | poi 所属省份编码 |
| adcode | string | poi 所属区域编码 |
| citycode | string | poi 所属城市编码 |
| atag | string | poi 类目，例如：985大学/粤菜 |
