<h1 align="center">追迹 · Tracing</h1>

<p align="center">
  <strong>公交与地铁，一屏掌握</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-9%2B-3DDC84?style=flat-square" alt="最低 Android 9" />
  <img src="https://img.shields.io/badge/targetSdk-36-64748B?style=flat-square" alt="targetSdk 36" />
  <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=flat-square" alt="Kotlin 2.3" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-2563EB?style=flat-square" alt="GPL-3.0 许可证" /></a>
</p>

<p align="center">
  <a href="https://github.com/ENDDREAM-ZM/Tracing/releases"><strong>下载与更新</strong></a> ·
  <a href="https://github.com/ENDDREAM-ZM/Tracing/issues">问题反馈</a>
</p>

---

追迹把公交实时到站、地铁线网与首末班、线路收藏、步行导航整合在一个应用里。

> [!IMPORTANT]
> 公交与地铁数据来自掌上公交、高德地图的公开接口，非官方授权数据，到站时间与时刻表仅供参考，实际以运营方为准

## 功能一览

| 方向 | 说明 |
| :--- | :--- |
| **公交** | 附近站点、经过线路、实时车辆与路段畅通度、预计到站、到站提醒、首末班、发车时刻表 |
| **地铁** | 城市线网、方向切换、每站两班到达时间、换乘线路、全程与票价、时刻表、运营公告 |
| **收藏** | 公交与地铁按方向分别收藏，同类超过 3 条按城市折叠 |
| **搜索** | 按线路号、站点名查询，支持跨城市 |

## 使用教程

1. 安装 [Releases](https://github.com/ENDDREAM-ZM/Tracing/releases)里的apk文件。
2. 首次启动选择城市，定位可用时会自动选中当前城市。
3. 首页查看附近公交与地铁站点，点进线路查看实时到站与时刻表。
4. 需要提醒的站点设置到站提醒，提前 1、3、5 分或自定义分钟数。
5. 常用线路收藏后，在收藏页按公交与地铁分组查看。

城市选择页只在首次启动出现，之后可从设置或顶栏入口重新打开。

## 兼容性

- 系统：Android 9 及以上
- 需要定位权限，拒绝授予时附近站点不可用，线路查询、时刻表、收藏不受影响

## 开发与构建

需要 Android SDK 36 与 JDK 17。

构建前必须指定两件事，都没有默认值：**应用包名**和**定位方案**。

### 1. 应用包名

包名随便填，写你自己想要的就行，比如 `com.yourname.tracing`。

```bash
./gradlew :app:assembleSystemRelease -PappId=com.yourname.tracing
```

也可以写进 `android/keystore.properties`：

```properties
appId=com.yourname.tracing
```

不填会报错并提示。源码里的 `namespace` 固定为 `com.enddream.tracing`，它只决定 Java/Kotlin 包结构和 R 类，跟应用身份（包名）无关，不用改。

### 2. 定位方案

二选一：

| 方案 | 命令 | 需要什么 |
| :--- | :--- | :--- |
| 系统定位 | `./gradlew :app:assembleSystemRelease` | 什么都不用准备 |
| 高德定位 | `./gradlew :app:assembleAmapRelease` | 自己申请高德 SDK 与 Key，见下节 |

直接跑 `assembleRelease` 或 `build` 会报错并提示选择。

产物：

- 系统定位版：`app/build/outputs/apk/system/release/app-system-release.apk`
- 高德定位版：`app/build/outputs/apk/amap/release/app-amap-release.apk`

签名信息放在 `android/keystore.properties` 与 `android/keystore/`，两者不纳入版本库。

### 高德定位版要自己接 SDK 和申请 Key

本仓库不分发高德定位 SDK，也不提供 Key。

**高德 Key 是绑定包名的**——你构建时用的 `appId` 是什么，申请 Key 时就必须填什么，两者对不上定位会失败（返回错误码 12）。签名 SHA1 也要和你自己的签名一致。

步骤：

1. 先读高德官方的定位 SDK 接入文档：<https://lbs.amap.com/api/android-location-sdk/locationsummary/>
2. 到 [高德开放平台](https://lbs.amap.com/) 注册开发者，创建应用，**用你自己的包名 + 签名 SHA1 申请 Android 定位 SDK 的 Key**
3. 下载「定位 SDK」，把 `amap-location-*.jar` 放到 `android/app/libs/`，把 `libapssdk.so`（arm64-v8a 与 armeabi-v7a）放到 `android/app/src/amap/jniLibs/` 对应目录
4. 把 Key 写进 `android/keystore.properties`：

```properties
amapKey=你的Key
```

缺 SDK 时高德版编译不过；缺 Key 时能编译但定位不可用。

## 隐私

系统定位版使用 Android 系统定位服务；高德定位版在同意《隐私政策》后启用高德定位 SDK，失败时回退系统定位。应用不上传任何个人数据，只向数据源请求线路、站点与到站信息。

## 法律

- [用户协议](https://enddream-zm.github.io/legal/tracing/terms)
- [隐私政策](https://enddream-zm.github.io/legal/tracing/privacy)

## 致谢与许可证

数据来源：

- 掌上公交：公交线路、站点、实时车辆、发车时刻表，地铁城市表
- 高德地图：地铁线网、换乘线路、全程里程、票价与运营公告；公交首末班、票价与发车间隔
- 高德定位 SDK：定位、坐标转换与地址识别

开源组件：

- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)：液态玻璃模糊、高光与阴影
- [Miuix](https://github.com/compose-miuix-ui/miuix)：界面组件与模糊
- [KernelSU](https://github.com/tiann/KernelSU)：液态玻璃底栏与拖动交互的参考实现
- [Jetpack Compose](https://developer.android.com/jetpack/compose)：界面框架，含 Material 3
- [AndroidX](https://developer.android.com/jetpack/androidx)：Core、Activity、Lifecycle、DataStore
- [Kotlin](https://kotlinlang.org)：开发语言与标准库
- [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)：协程
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)：JSON 解析
- [OkHttp](https://square.github.io/okhttp) / [Okio](https://square.github.io/okio)：网络与 I/O

Copyright (C) 2026 ENDDREAM

本项目以 **GNU General Public License v3.0** 发布，详见 [LICENSE](LICENSE)。
