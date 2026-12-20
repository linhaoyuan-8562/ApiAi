# 云端工程实施计划

## 0. 开发环境策略
云端 Codex 工作区承担编码、测试、Git 操作；若云端 Android SDK/JDK 可用则在该环境直接编译，否则使用已授权的 GitHub Actions runner；用户不安装本地 Android Studio、模拟器、Gradle 或相关环境，只用 Android 手机/Pad 进行真机验收。无可用构建环境/CI 时报告缺口，不虚构 APK；不得要求提供 API 秘密、签名私钥给聊天。
工具链：Kotlin、Android Gradle Plugin/Gradle Wrapper/JDK 选择官方兼容稳定组件；minSdk 26 暂定；compileSdk≥36、targetSdk36 为设计目标（实施时解决兼容，记录版本与理由）。不盲目指定未核实精确版本；根据 Android 官方兼容表、Compose BOM、KSP/Kotlin 匹配关系确定；锁定 version catalog、wrapper 和 schema。GitHub Actions 正式版本必须经授权配置，按实际配额及规则核实。
依赖：Compose BOM/Material3、Activity Compose、Lifecycle ViewModel/StateFlow、Navigation Compose、Material3 Adaptive、Coroutines、Room+KSP、DataStore Preferences、OkHttp（仅测试/已准入接口）、kotlinx.serialization JSON、CommonMark 兼容轻量库、PoC后选本地公式库；JUnit、coroutines-test、MockWebServer、Compose UI Test、Room migration-test、Macrobenchmark。禁止动态版本和不必要 SDK；所有三方库审查许可、安全、体积。

## 1. 目标仓库目录
- AGENTS.md, README.md, CODEX_START.md, CHANGELOG.md
- docs/（本包文档）；docs/status.md、docs/provider-review.md、docs/test-results.md（开发时维护）
- .github/workflows/ci.yml、release.yml（人工触发/审核、密钥安全）
- gradle/wrapper/、gradle/libs.versions.toml、gradlew、gradlew.bat、settings.gradle.kts、build.gradle.kts
- app/build.gradle.kts、app/src/main/AndroidManifest.xml、app/src/main/res/（主题、字符串、备份规则）
- app/src/main/java/com/apiai/client/{ui/{onboarding,chat,history,providers,models,settings,theme,renderer},presentation/{viewmodel,state},domain/{model,engine,policy},data/{provider,network,database,repository,secrets}}
- app/src/test/、app/src/androidTest/、app/schemas/、fixtures/{sse,model_catalog,errors}
- LICENSE（待协议正式确认；不擅自写正式版权主体）
包名 com.apiai.client 暂定，确认后固定；没有真实密钥或签名文件。

## 2. 阶段与退出标准
| 阶段 | 实际任务 | 退出证据 |
|---|---|---|
| S0 工程初始化 1–2日 | 检查仓库，锁工具链，建立 app、导航入口、MockProvider 契约、基础 test/CI 文档及状态 | 云端 assembleDebug、单测构建通过或明确环境阻断 |
| S1 数据与导航 2–3日 | Room schema/DAO/repo、迁移测试、DataStore、模拟连接页、历史 CRUD 与设置、密钥安全接口/合成测试 | 离线管理及恢复测试、无明文秘密 |
| S2 聊天核心 3–5日 | 状态机、取消、上下文、批准后显示、错误分类、mock 事件、拒绝/断流/去重/恢复 | A03–A07 mock 回归通过 |
| S3a 模型和配置 | Mock 目录、模型切换、过期、空态、能力识别、连接管理 | A01/A02 验收；无真实服务入口 |
| S3b 独立准入（2–4日估，审批等待另计） | 由有资格维护者核实并授权一个合格服务，独立审核及真实真机联调 | 若不合格/未授权：BLOCKED；不影响模拟版 |
| S4 UI/渲染 3–5日 | 依照 UI_UX 实现6页、深浅/跟随主题、手机Pad横竖屏、灰色胶囊滚动、富文本/公式及长列表 | A08/A09 记录真机与性能；无裁切 |
| S5 构建与发行验证 2–3日 | 云端 CI、lint/test/debug APK；签名、依赖许可、合规、版本号、更新日志和 SHA256 校验 | 真机安装证据、发布门槛；未授权不发布正式 APK |

估计原核心 MVP 13–22 专注工日，不保证，不含准入等待。每阶段小提交；维护 docs/status.md：计划、完成、测试命令结果、未验证、阻断项、下一步。

## 3. 执行命令约定
在实际云端工程初始化后从根目录运行 ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug；有设备/runner时运行 :app:connectedDebugAndroidTest 或等效测试。首次构建记录 JDK、SDK、Gradle 版本，CI 与本地云端一致。失败修复后重测；依赖下载受限则说明并走获准云端 Actions；报告证据，不承诺未运行项。版本发布配置参考 RELEASE_MAINTENANCE。当前文档包不是已生成项目，不包含源码、CI YAML 或 APK。
