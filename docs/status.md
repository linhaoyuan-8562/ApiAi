# 云端进度

按 DEVELOPMENT 顺序推进，每阶段运行 testDebugUnitTest、lintDebug、assembleDebug。详细记录见 test-results.md。

- S0：初始化工程、导航、模拟契约和 CI，云端构建通过。
- S1：Room v1、DataStore、模拟身份加密、离线历史与设置。
- S2：模拟事件分帧、审核后提交、聊天状态机、会话上下文、停止和最近一轮替换。
- S3a：按连接缓存模拟目录，切换建新会话，重验、移除、过期与空态提示。
- S4：手机单栏、宽屏双栏、主题、灰色滚动滑块、IME、选择复制、富文本和本地公式子集。
- S5：待前序验证。
- S3b：BLOCKED，见 provider-review.md。

公开库 origin 为 linhaoyuan-8562/ApiAi，初次检查无提交。云端 work 分支独立开发。Git 2.56.1，GitHub 连接显示 push 权限，未验证工作流写入及 Actions 配额。D08 许可证和版权主体尚待确认，依 AGENTS.md 暂缓公开推送。无设备连接，签名、正式发布与真机验收待授权或设备。

## S0 版本选择

AGP 8.11.1 支持 API 36，配套 Gradle 8.13、Build Tools 35.0.0；Temurin 21.0.8+9 运行 Gradle，Java/Kotlin 目标 17。Kotlin 与 Compose 编译插件均为 2.2.20，Compose BOM 2025.06.01。依赖版本见 gradle/libs.versions.toml，minSdk 26，targetSdk 36。
