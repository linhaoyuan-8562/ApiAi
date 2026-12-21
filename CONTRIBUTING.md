# 贡献指南

按 [AI-SE V1.0](docs/standards/ai-se-v1/STANDARD.md) 和 [ApiAI 工程文档](docs/ENGINEERING.md) 开发。提交关联 PRD 需求编号，列出测试命令、实际结果和待验项。UI 变更附截图及窗口与字号信息。

运行 `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest`。设备测试需要 Android 设备。变更 Room 结构须附非破坏性迁移、schema 与真实迁移测试。
