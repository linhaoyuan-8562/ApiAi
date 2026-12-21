# V1.0.1 云端验收记录

## S0

- 工作区干净，核对开发分支、main、产物分支及 Git 标签。实际 APK 元数据和 SHA-256 见 [状态](status.md)。
- 基线 `./gradlew :app:testDebugUnitTest --tests '*ChatScreenTest*' --rerun` 通过，33s，3 项。覆盖合成文字聊天、手机横屏字号和 Pad 双栏草稿。基线远端 [Actions](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50742596247) 为历史记录。
- 只收到文字文档，未收到原始反馈截图或视频。源代码检查显示旧 Scaffold 按路由条件插拔全局 topBar，改变内容区起点。真机帧时间和因果归因需要 trace，当前 NOT_RUN。

## S1–S5

实现提交 `ee7e7b3c649f4d5e3d7a71c7afe6991605ebd30c`。在 Temurin 21.0.8+9、Gradle 8.13、Android SDK 36 / Build Tools 35.0.0 的云端完成干净构建。运行 `:app:clean :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleProfile :app:compileReleaseKotlin` 并设置 `-PapiaiVisualEvidenceDir`。2m48s，151 项任务执行、1 项已最新。22 项测试全过，Lint 0 错误、19 项依赖版本提示。调试和 Profile APK 仅留内部，正式包未触发签名或打包。设备测试包已编译；adb 无连接设备。

| 验收 | 对应实现与证据 | 结论 |
|---|---|---|
| A101-01 / R101-01 | AppContainer、release 独立源集、编译类与合并 Manifest 检查；无模拟提供商类、固定凭据、INTERNET、安装权限或 Profile 元素 | 静态隔离 PASS，真实功能准入 BLOCKED |
| A101-02 / R101-02、05 | ShapeTokens、Chat、History、Settings、Connections、ClientNavigation；VisualEvidenceTest 使用 Robolectric Native 绘制 360×800 手机和 1280×800 Pad 的浅深布局 | 云端截图 PASS，真机、TalkBack NOT_RUN |
| A101-03 / R101-03 | Connections 与 SectionDivider；360dp Compose 验证短线可见且宽 40dp、空状态明确；Pad 浅深截图 | 云端 PASS，实际 Pad 的 200% 字号 NOT_RUN |
| A101-04 / R101-04 | ProviderEvent/ChatEngine/RoomChatStore/Chat，合成引擎和 Compose 测试；中文折叠、非中文提示、无摘要、拒绝、取消、迟到、未知能力、上下文隔离 | 合成 PASS，真实服务 BLOCKED |
| A101-05 / R101-05、06 | 单 NavHost、固定安全边距、局部返回、当前模型幂等。ChatScreenTest 在 1280×800 深色窗口重复设置返回与重复选择当前模型各 10 次，工具栏坐标、草稿和会话数保持一致 | 几何及数据回归 PASS；同设备前后 trace NOT_RUN |
| A101-06 / R101-06 | Profile 构建通过；见 PERFORMANCE.md。旧基线 3 项 Compose 回归通过，本轮新增布局断言 | 手机/Pad 实机帧分布、掉帧、获准事件 P95、离线冷启动 P95、真实 IME 与动画关闭 NOT_RUN |
| A101-07 / R101-07 | versionName 1.0.1，code 3，applicationId 保持；Debug/Profile 显式标为内部。Preferences、StorageTest、ChatScreenTest、ScreenTest 覆盖公告每版本确认、重开与清除；无更新联网路径 | 云端 PASS；签名覆盖安装 NOT_RUN |
| A101-08 / R101-08、09 | Room v1→v2 导出两个 schema，Robolectric 使用 v1 schema 创建 SQLite 并迁移，原回复和草稿完整、删除级联正常；Compose 200% 字号横屏、千条合成记录、SecretStore、富文本回归 | 云端 PASS；设备 SchemaTest、真实 Keystore/备份/无障碍 NOT_RUN |
| A101-09 / R101-08 | 原 v1.0.0 文档归档，活跃链接、YAML/Bash、Git 差异及源码树常见密钥模式检查通过；CI 只读并锁定 Action 提交 | 本地 PASS，在线 CI 链接见下 |
| A101-10 / R101-10 | 历史 [发行预检](archive/pre-e01/check_release.py) 拒绝当时状态，G2/G3最终验收/G4/G5设备性能证据/G6/G7 待完成 | BLOCKED |

视觉证据覆盖四组手机和 Pad 的浅深接入、聊天、设置、连接页，手机历史抽屉，以及 Pad 深色公告、模型和中文摘要，共 21 张云端渲染图。PixelCopy 在 Robolectric 中超时，改用同一 Compose 实例的 native Canvas 截取实际界面，未以参考稿替代截图。

本地内部 APK 都通过 apksigner、16 KiB zipalign 及权限检查。Debug 为 11,268,052 字节，Profile 为 8,299,130 字节，两者含 ARM64、ARMv7、x86 与 x86_64。正式 ARM64 APK 大小和正式证书未取得。实机操作路径与指标采集方法见 [PERFORMANCE.md](PERFORMANCE.md)。

### GitHub Actions

[升级分支验证](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50785473211) 通过。Gradle 回归、Lint、Debug/设备测试包及 Profile 构建、生产源码编译、schema 与产物隔离检查均通过。在线 CI 的四个截图用例须配置截图目录才运行，已在本次云端全量命令中执行。

E01 实施后，按已获授权交付验收 APK。包名、版本码、签名、对齐、权限和 GitHub 回下载校验通过。真实服务仍未准入，真机覆盖安装尚未实测。
