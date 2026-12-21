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
| D07 | 不内置检查版本更新；不做远程自动更新功能 | 最新确认 |
| D08 | MIT 许可证、版权主体、包名/发布地区 | 建议/待明确 |
| D09 | 首个真实服务商、受众准入、服务条款、密钥直连许可、真实测试授权 | 未获准，默认关闭 |
| D10 | 依赖精确稳定版本、性能、签名配置 | S0/S4/S5实测决策 |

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

## 交付物边界
当前交付仅项目文档，未创建真正 Android 源码、GitHub 仓库、签名文件、正式 API 接入或 APK。网页是模拟交互原型。原 Word 的技术细节已合并更新，以本包的最新决定为准。任何外部公开发布与真实服务使用须通过准入和授权。
