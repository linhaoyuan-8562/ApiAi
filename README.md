# ApiAI

Android 手机与 Pad 的本地优先 API 聊天客户端，使用 Kotlin、Compose 和 Room。V1.0.1 已有已验签的验收 APK。真实服务仍待准入。当前代码保留离线历史，Debug 变体提供合成验收流程。

## 安装与构建

需要 Android 8.0 或以上。已通过签名核验的历史 0.1.0-mock 仍可从 [原 APK 提交下载](https://raw.githubusercontent.com/linhaoyuan-8562/ApiAi/67ced24fac6ae57586067a069a837508ff001e27/ApiAI-v0.1.0-mock-debug.apk)。[下载 V1.0.1 验收 APK](https://raw.githubusercontent.com/linhaoyuan-8562/ApiAi/1312b482116d210984c799d4285d9a40f0406793/artifacts/ApiAI-v1.0.1-internal.apk)。后续按 [E01](docs/policies/E01.md) 直接交付。

云端使用 JDK 21、Gradle Wrapper 8.13、Android SDK 36 和 Build Tools 35.0.0。

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
./gradlew :app:assembleProfile :app:compileReleaseKotlin
```

## 项目文档

[需求](docs/PRD.md) · [工程与阶段](docs/ENGINEERING.md) · [准入与安全](docs/SECURITY_PROVIDER.md) · [进度](docs/status.md) · [验收证据](docs/test-results.md) · [APK 交付与回退](docs/RELEASE_MAINTENANCE.md) · [贡献](CONTRIBUTING.md) · [AI-SE V1.0](docs/standards/ai-se-v1/STANDARD.md)
