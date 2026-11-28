# 追迹 - Tracing

公交/地铁线路查询 APP，支持展示实时公交/地铁

## Introduction

追迹把公交实时到站、地铁线网与首末班、线路收藏、步行导航整合在一个 APP 里

- 公交：附近站点、经过线路、实时车辆与路段畅通度、到站提醒、时刻表
- 地铁：城市线网、方向切换、每站两班到达时间、换乘线路、时刻表、运营公告
- 收藏：公交与地铁按方向分别收藏
- 导航：调用已安装的高德地图、百度地图、腾讯地图、Google 地图进行导航，检测到多个时由系统选择器选择

包名 :  `com.enddream.tracing`

## Supported Versions

- Android 9 及以上（minSdk 28）
- targetSdk 36

## Download

见 [Releases](https://github.com/ENDDREAM-ZM/Tracing/releases)

## Build

```bash
cd android
./gradlew :app:assembleRelease
```

需要 Android SDK 36 与 JDK 17。签名信息放在 `android/keystore.properties` 与 `android/keystore/`，两者不纳入版本库。

自行构建需要在高德开放平台申请定位 SDK 的 Key，并写进 `android/keystore.properties`：

```properties
amapKey=你的Key
```

没有配置时构建仍可通过，但高德定位不可用（会回退系统定位）

## Credits

数据来源：

- 掌上公交：公交线路、站点、实时车辆、发车时刻表，地铁城市表
- 高德地图：地铁线网、换乘线路、全程里程、票价与运营公告；公交首末班、票价与发车间隔
- 高德定位 SDK：定位、坐标转换与地址识别
- 已安装的地图应用：通过系统选择器跳转导航

开放源代码许可：

- [高德 SDK](https://lbs.amap.com/)（高德地图开放平台授权）：定位
- [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)（Apache-2.0）：液态玻璃模糊、高光与阴影
- [Jetpack Compose](https://developer.android.com/jetpack/compose)（Apache-2.0）：界面框架，含 Material 3
- [Material Icons](https://fonts.google.com/icons)（Apache-2.0）：界面图标
- [AndroidX](https://developer.android.com/jetpack/androidx)（Apache-2.0）：Core、Activity、Lifecycle、DataStore
- [Kotlin](https://kotlinlang.org)（Apache-2.0）：开发语言与标准库
- [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)（Apache-2.0）：协程
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization)（Apache-2.0）：JSON 解析
- [OkHttp](https://square.github.io/okhttp)（Apache-2.0）：网络请求
- [Okio](https://square.github.io/okio)（Apache-2.0）：I/O 库

## Privacy

位置信息由高德定位 SDK 提供，同意《隐私政策》后启用；定位异常时自动改用系统定位。拒绝授予定位权限时，附近站点等位置功能不可用，线路查询、时刻表、收藏等功能不受影响。

## Legal

- [用户协议](https://enddream-zm.github.io/legal/tracing/terms)
- [隐私政策](https://enddream-zm.github.io/legal/tracing/privacy)

## License

[MIT](LICENSE)
