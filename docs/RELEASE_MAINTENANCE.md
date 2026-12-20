# GitHub 云端构建、部署与维护

## 已冻结
项目使用公开 GitHub 仓库，GitHub Actions 云端构建并测试，GitHub Releases 提供 APK；无需服务器、域名或商店首发。用户手动在发布页获取版本，**App 不内置任何检查版本更新、更新通知、下载、安装功能，不请求 Releases API、不用远程配置检查/强制更新。** 不在 App 权限中加入用于自主安装应用的权限。保留关于页本地版本号即可。不擅自创建仓库或发布正式版；MIT 建议未确认，公开源码前确认正式许可证和版权主体。

## CI
- PR/提交：checkout、设置兼容 JDK/Android SDK、Gradle wrapper 验证、依赖缓存、lint、unit、assembleDebug；上传测试报告和测试 APK artifact。工具版本固定，第三方 Actions 尽可能锁定可信提交；最小 permissions（contents: read），取消过时任务；不把真实 API Key 当作 CI Secret。只使用合成数据，不让 PR 执行发布签名。
- Release：仅人工明确批准后，在受保护 workflow/environment 中按确认 tag 构建 release；检查 tag 与 versionName/versionCode 对应；安全扫描及回归测试；签名由有权维护者采用安全工具/授权操作执行，私钥不可进仓库、日志、聊天或普通 PR。签名权限与构建权限分离，失密或丢失停止发行并制定恢复方案。
- 正式发行前通过 TEST_ACCEPTANCE 的 A12/A13 与全部 P0 阻断用例；云端模拟版如未达真实准入，只作为标识明确的测试产物，不称正式版。
- 产物：ApiAI-vX.Y.Z.apk、独立 SHA-256 校验值、更新日志、测试环境及兼容范围、已知限制、签名验证记录、依赖许可声明。发布到 GitHub Releases 后验证附件与版本，保持 GitHub 项目同一包名/签名。签名或实际上传未验证必须明示。
- 版本：v0.x 模拟/开发；v1.0.0 为通过真实可用门槛后的候选；修复x.y.z、新增兼容功能 x.y.0、破坏性变更 x.0.0；versionCode 单调增加。相同 applicationId/合法相同签名的覆盖安装及 Room migration 真机核验，避免卸载导致本地记录丢失。

## 维护
Issues 分类 Bug、安全问题、兼容/功能（提示用户不得上传 Key/私人聊天）。安全事件优先处理，撤回有风险发行说明，提示受影响用户遵循官方凭据撤销流程；不收 Key。模型目录变化由合格服务官方目录发现；协议/政策变化重新审查后以新 APK 更新。若服务退役/不再满足准入则停止适用的发布版本和支持，更新发布说明；不通过远程配置将密钥转发到其他域名，不自动路由。依赖升级单独 PR、锁定版本与测试。每次发版记录 changelog、风险与迁移方式；旧版支持范围与具体修复承诺以真实维护能力为准。

成本目标为无自建服务器固定成本；GitHub 费用按当时仓库/runner/Actions 配额规则复核，不保证永久免费。真实 API 测试及人工时间可能产生费用。开源不等于第三方 SDK 全部可任意转载，逐一核实许可。

## v0.1.0-mock 云端操作记录

- CI 文件固定了 Action 提交哈希，只读 contents，校验 Wrapper、APK 签名、敏感权限和 schema 漂移。跑完调试构建后，下载 ApiAI-mock-debug 和 mock-reports 即可获取测试产物。当前尚待公开推送与 Actions 运行授权核验。
- release.yml 仅用于模拟标签人工预检。仓库维护者须先为 mock-review 设置受保护环境和人工审核。以匹配 v0.x.y-mock 的标签手动触发，输入 Android versionCode，核对通过后复用只读 CI。正式签名、上传 Releases 和生产密钥配置均保留在授权门槛之后。
- 在 Android 8.0 及以上测试机上核对 SHA-256，打开模拟 Debug APK 安装。启动后选择“开始模拟体验”。默认模型给出固定文字反馈；点击顶部模型，选择“模拟排版”会开启新会话。发送合成问题可检查表格、代码和公式，历史中可回看原会话。模拟测试包使用调试签名，不保证跨云环境或正式版覆盖安装。卸载会丢失本地记录。
- 复核依赖时从 Gradle 缓存的 POM 核查了 Kotlin stdlib、Coroutines、Room、DataStore、Material 3、Material Icons Core、Navigation Compose 的 Apache-2.0 声明及 CommonMark 与表格扩展父 POM 的 BSD-2-Clause 声明。正式分发前须完成全部传递依赖、NOTICE 和许可文本核对。项目自身许可证仍待确认。
