# ApiAI · Android 模拟测试版

原生 Kotlin、Jetpack Compose、Material 3，手机及 Pad。当前开发构建仅运行本地合成服务，所有真实服务均处于阻断状态。请勿输入 API 密钥或私人内容。阶段范围及验证情况见 [进度](status.md) 和 [验收记录](test-results.md)。

## 云端构建

GitHub Actions 配置位于 [.github/workflows/ci.yml](https://github.com/linhaoyuan-8562/ApiAi/blob/67ced24fac6ae57586067a069a837508ff001e27/.github/workflows/ci.yml)。公开提交须先确认许可证和版权主体。云端使用 Temurin 21.0.8+9（字节码 17）、Android SDK Platform 36、Build Tools 35.0.0、Platform Tools。指定 JAVA_HOME、ANDROID_HOME 后在仓库根目录执行：

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:assembleDebugAndroidTest
# 云端连接 Android 26+ 设备后
./gradlew :app:connectedDebugAndroidTest
```

Debug 测试包位于 app/build/outputs/apk/debug/app-debug.apk，报告位于 app/build/reports/。暂定包名 com.apiai.client。当前无正式签名、正式版或应用内更新。正式发布流程及手动下载安装规则见 [维护说明](RELEASE_MAINTENANCE.md)。

## 项目规范 v1.1

[开发指令](AGENTS.md) · [启动顺序](CODEX_START.md) · [产品需求](PRD.md) · [架构](ARCHITECTURE.md) · [界面](UI_UX.md) · [安全](SECURITY_PROVIDER.md) · [开发阶段](DEVELOPMENT.md) · [测试矩阵](TEST_ACCEPTANCE.md) · [决策](DECISIONS_SOURCES.md) · [准入登记](provider-review.md)
