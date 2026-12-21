# 云端进度

按 DEVELOPMENT 顺序推进，每阶段运行 testDebugUnitTest、lintDebug、assembleDebug。详细记录见 test-results.md。

- S0：初始化工程、导航、模拟契约和 CI，云端构建通过。
- S1：Room v1、DataStore、模拟身份加密、离线历史与设置。
- S2：模拟事件分帧、审核后提交、聊天状态机、会话上下文、停止和最近一轮替换。
- S3a：按连接缓存模拟目录，切换建新会话，重验、移除、过期与空态提示。
- S4：手机单栏、宽屏双栏、主题、灰色滚动滑块、IME、选择复制、富文本和本地公式子集。
- S5：云端干净构建、调试签名与权限核验通过，人工预检配置就绪。真机与正式发行待验。

- S3b：BLOCKED，见 provider-review.md。

公开库 origin 为 linhaoyuan-8562/ApiAi，初次检查无提交。云端 work 分支独立开发。Git 2.56.1，GitHub 连接显示 push 权限，未验证工作流写入及 Actions 配额。D08 许可证和版权主体尚待确认，依 AGENTS.md 暂缓公开推送。无设备连接，正式签名、正式发布与真机验收待授权或设备。

## S0 版本选择

AGP 8.11.1 支持 API 36，配套 Gradle 8.13、Build Tools 35.0.0；Temurin 21.0.8+9 运行 Gradle，Java/Kotlin 目标 17。Kotlin 与 Compose 编译插件均为 2.2.20，Compose BOM 2025.06.01。依赖版本见 gradle/libs.versions.toml，minSdk 26，targetSdk 36。

## 交付及后续验收

0.1.0-mock 仅用于模拟测试。公式支持本地转换常用上下标、分数、根号和部分符号，未识别语法回退原文。模拟上下文按字符预算截取；MockProvider 采用最终审核，批准后一次提交回复。手机、Pad 均按当前窗口宽度布局。

后续按 TEST_ACCEPTANCE 进行设备验收：安装测试包，验证 Android Keystore、备份排除、旋转与进程恢复、TalkBack、键盘、深浅主题、覆盖安装、1000 条数据帧时间、10 次冷启动与批准后显示延迟。记录实际机型、系统与 P95。待 D08 确认后再公开推送与运行 GitHub Actions。A12 和 A13 未通过前保持模拟身份。
