# ApiAI V1.0.0 验收证据

## S0 基线

- SHA `67ced24fac6ae57586067a069a837508ff001e27`，Temurin 21.0.8+9 / Gradle 8.13 / Android SDK 36。
- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` 成功（24s，85 个任务，1 执行、84 已最新，现有报告共 16 项通过）。设备测试包仅编译。
- GitHub Actions [基线运行](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50690489141) FAIL，setup-java 无法解析/找到 Temurin 精确标识 `21.0.8+9`，SDK 和构建步骤未运行。
- 历史结果单独归档。本文件只记本次实际证据。

## V1.0.0 升级验证

验证源码提交 `ca7182a51af7055f30c6d3a9d897dc9b2ab10b44`。云端 `./gradlew :app:clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease` 成功（1m42s，134 个任务执行，1 个已最新）。16 项单元、Robolectric 与 Compose 测试通过，0 跳过、0 失败；Lint 0 错误、19 个版本提示。单独的 UI 回归 4/4 通过。早期测试的 Espresso 导入错误通过 Compose 活动返回分发器修复。

本表的 PASS 限于注明的层级；设备测试均为 NOT_RUN。云端实现与记录由 Codex 完成，原型由项目所有者确认。

| 编号 | 实现和测试 | 本次结果 |
|---|---|---|
| T01 | ProviderAdmission、ClientRepository、CatalogTest | PASS 合成目录、空适配拒绝、移除后历史保留；真实审核 BLOCKED |
| T02 | ChatEngine、RoomChatStore、EngineTest、ChatScreenTest | PASS 十轮、重复、停止、拒绝、断流、重生成与残留恢复 |
| T03 | 原 Room v1、StorageTest、SchemaTest | PASS 1000 条分页与关闭重开；SchemaTest 仅编译、真实覆盖 NOT_RUN |
| T04 | RenderCache、RichText、RenderTest | PASS 合成混排、公式兜底与安全外链 |
| T05 | 六页、ChatScreenTest、ScreenTest | PASS 竖屏、深色 Pad、200% 字号模拟；TalkBack 和真机视觉 NOT_RUN |
| T06 | Compose 路由、抽屉、模型弹层、消息与列表动画 | PASS Compose 导航交互；系统关闭动效与帧分布实测 NOT_RUN |
| T07/T08 | Preferences、公告资源、BuildConfig、StorageTest、ScreenTest、ChatScreenTest | PASS 按版本已读、清除重置、同版重建、手动打开、实际版本显示；设备离线重装 NOT_RUN |
| T09 | Debug/Release 源集、配置、Manifest、SecretBoxTest | PASS 无联网/安装权限、Release dex 无项目模拟提供商或合成凭据、密文绑定；Keystore 真机及真实审核 BLOCKED |
| T10 | StorageTest、APK 元数据 | PASS 1000 条历史分页，通用未签名工件 8,270,522 字节，含 ARM64；设备 P95、帧时间、冷启动 NOT_RUN |
| T11 | 文档、模板、CI、Room schema | PASS 活跃文档链接、YAML/Shell、变更检查、源码树无 APK/签名文件、schema v1 未变化；在线 CI 见下 |
| T12 | release 预检、aapt、zipalign、apksigner | PASS 预检拒绝未通过门禁，包名与 code 2 校验通过。正式签名、真实服务、覆盖安装及发布 BLOCKED |
| T13 | 能力模型、准入、生产变体 APK | PASS 无未经准入的搜索和其他额外入口 |

Debug 产物版本为 `1.0.0-internal`，11,248,288 字节，SHA-256 为 `07a148a9424491524a6d912953a7cdf5ce077f839069f36fa42b26574f02a62b`。Android 调试签名已验，与旧模拟包证书一致；覆盖安装仍须真机验证。Release 版本元数据为 1.0.0/code 2，未签名，只用于静态检查；两个 APK 均通过 16 KiB zipalign 检查。

### GitHub Actions

- [升级首次远端运行](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50742274275) 的 JDK 步骤已修复，runner 缺少 sdkmanager。随后加入官方 Android CLI Tools 12.0 下载及 SHA-256 核对。
- Release dex 扫描按 ApiAI 的完整类描述符匹配，避免把 AndroidX 的 isFromMockProvider 方法误判为项目模拟适配器。
- [最终在线验证](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50742596247) PASS，提交 `c95307e8bfebae7b5685b41e59fc91b22c30ee6c`。依次通过 JDK、Android SDK、Wrapper 核验、Gradle 测试与构建、变体隔离、schema 校验及报告上传。后续验收记录提交仅改动文档。
