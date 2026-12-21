# V1.0.1 性能复现

使用 `./gradlew :app:assembleProfile` 生成仅供内部测量的 `com.apiai.client.profile`。此变体使用合成提供商、独立数据沙盒、关闭 debug 标志并允许 Android 29+ 的 shell 采样。正式变体不继承其组件或权限。

与基线比较时，在指定 V1.0.0 源码的独立检出应用同一 profile 构建配置，使用同一实体设备、Android 版本、刷新率、冷启动条件及 1000 条合成历史。依 PRD §6.1 每个路径重复至少十轮，记录电量、动画比例、热状态和前后台条件。

```sh
adb shell dumpsys gfxinfo com.apiai.client.profile reset
# 在设备上执行该场景，立即采集；每轮单独保存，避免环形缓冲覆盖旧帧。
adb shell dumpsys gfxinfo com.apiai.client.profile framestats > pad-settings-return-01.csv
adb shell am force-stop com.apiai.client.profile
adb shell am start -W -n com.apiai.client.profile/com.apiai.client.MainActivity
```

用 Perfetto 的 FrameTimeline 核对慢帧和 GPU/CPU 归因。比较每轮实际刷新预算内的帧占比、帧耗时 P95、获准事件到 Compose 可见的延迟 P95，以及十次冷启动首帧 P95。记录窗口尺寸、样本量和实际 trace。若设备或采样方法缺失，状态为 NOT_RUN。Robolectric 的布局稳定与重复导航断言仅用于逻辑回归。
