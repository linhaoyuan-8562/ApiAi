# ApiAI V1.0.0 验收证据

## S0 基线

- SHA `67ced24fac6ae57586067a069a837508ff001e27`，Temurin 21.0.8+9 / Gradle 8.13 / Android SDK 36。
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` 成功（24s，85 个任务，1 执行、84 已最新，现有报告共 16 项通过）。设备测试包仅编译。
- GitHub Actions [基线运行](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50690489141) FAIL，setup-java 无法解析/找到 Temurin 精确标识 `21.0.8+9`，SDK 和构建步骤未运行。
- 历史结果单独归档。本文件只记本次实际证据。
