# 云端验收记录

仅合成输入，版本 0.1.0-mock。各阶段对应本地 Git 同名阶段提交。云环境为 Linux x86_64，JDK/SDK 见 status.md。标准构建命令如下：

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## S0

- 环境准备：沙箱内 Gradle 原生服务及网络接口初始化失败，改用已授权的云端执行环境与工作区专用缓存。预装 Java 21 仅运行时，首次构建缺 JAVA_COMPILER；安装并核对 Temurin JDK 后重试。
- SHA-256 核对通过：Gradle 发行包见 wrapper.properties，Wrapper JAR 为 81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f。
- adb devices 无设备。connectedDebugAndroidTest、GitHub Actions、真机、正式签名、安装覆盖、A12/A13 均未验证。
- 修正 Kotlin 默认 JVM 21 与 Java 17 不一致后，标准命令加 :app:assembleDebugAndroidTest 通过（2m31s）。3/3 MockProvider 单测通过，Lint 0 错误、11 警告（版本与图标），Debug APK 9,773,524 字节，aapt dump permissions 未见 INTERNET 或安装权限。设备测试仅编译。
