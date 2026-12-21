# 决策记录与官方资料

## 决策
| ID | 决定 | 状态 |
|---|---|---|
| D01 | 名称 ApiAI | 确认 |
| D02 | Android 手机+Pad；Kotlin / Compose 原生；本地优先、无自建服务器；单Key自动配置 | 确认 |
| D03 | 只做 API 聊天及原生能力，禁止自建扩展；App 不另设每日聊天额度，必须遵守服务限制 | 确认 |
| D04 | UI 原型风格自主设计，透明轨道细灰胶囊 | 确认 |
| D05 | GitHub公开仓库、开源、GitHub Actions、Releases手动分发 | 确认 |
| D06 | Codex 云端开发，不依赖用户电脑；手机Pad真机验证 | 确认 |
| D07 | 安装包内静态公告与版本显示；不做联网版本检查或下载 | 最新确认 |
| D08 | MIT 许可证、版权主体、包名/发布地区 | 建议/待明确 |
| D09 | 首个真实服务商、受众准入、服务条款、密钥直连许可、真实测试授权 | 未获准，默认关闭 |
| D10 | 依赖精确稳定版本、性能、签名配置 | 见本次工程文档与验收记录 |

## 官方参考索引
继承此前 Word 技术设计方案 v1.0 于 2026-12-20 的资料核查记录，不意味着所有候选合格或资料始终有效。实际实施/发行应复核最新官方规则及版本。
- Android 应用架构：https://developer.android.com/topic/architecture
- Compose：https://developer.android.com/develop/ui/compose/architecture
- 自适应列表详情：https://developer.android.com/develop/adaptive-apps/guides/canonical-layouts
- Keystore/AES-GCM：https://developer.android.com/privacy-and-security/cryptography
- Room 迁移：https://developer.android.com/training/data-storage/room/migrating-db-versions
- AGP 兼容：https://developer.android.com/build/releases/about-agp
- Compose BOM：https://developer.android.com/develop/ui/compose/bom
- GitHub Actions 与 Releases：实施时查阅 https://docs.github.com 对应官方条款、凭据安全、构建/发布权限文档。
- DeepSeek：普通服务条款 https://cdn.deepseek.com/policies/en-US/deepseek-terms-of-use.html ，内容安全说明 https://api-docs.deepseek.com/guides/safety/ ；独立 API 条款及受众仍需审查。
- OpenAI 密钥安全警示：https://help.openai.com/en/articles/8304786-keeping-your-openai-account-secure
- Gemini API 条款（年龄限制，排除）：https://ai.google.dev/gemini-api/terms

## V1.0.0 决策

- D11 采用 AI-SE V1.0 工作规范和模板，按 V01–V13 追踪升级。
- D12 保留 Room v1、原 applicationId 和历史提交，versionCode 由 1 递增至 2；Debug 明确标内部验收。
- D13 生产变体冻结真实服务，移除合成实现；正式 APK 通过 GitHub Releases 分发。
- D14 远端 CI JDK 改用 runner 可用的 21.0.13。云端基线以 Temurin 21.0.8+9 核验。
- D15 GitHub runner 缺少 sdkmanager 时，从 Google 安装并核对 Android CLI Tools 12.0 SHA-256，沿用已接受的 Android SDK 许可。

## V1.0.1 决策

- D16 以实际 V1.0.0 内部包的源码分支和 versionCode 2 为基线，保留 main 历史。
- D17 使用 PRD 提出的 12/16/20/24dp 与 40×2dp 短线，正常字形横向分段，大字体时改堆叠。深浅配色整组切换以保证前景/背景在同一帧更新。
- D18 仅在完成态写入获准摘要与语言状态，使用非破坏性 Room 迁移，摘要不进入对话上下文。
- D19 Profile 变体用独立应用 ID 和合成数据，与生产产物隔离。
