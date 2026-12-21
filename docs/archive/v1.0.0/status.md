# ApiAI V1.0.0 进度

工作分支 `upgrade/v1.0.0`。S0 基线与远端 main 一致，SHA 为 `67ced24fac6ae57586067a069a837508ff001e27`。无发布标签。已公开的 0.1.0-mock APK 为 versionCode 1，仍可从历史提交下载。保持 `com.apiai.client`，本次预留 versionCode 2。正式签名身份与覆盖安装仍需验收。

| 阶段 | 状态 | 证据或后续条件 |
|---|---|---|
| S0 | PASS | Gradle 8.13、Temurin 21.0.8+9、SDK 36、Build Tools 35.0.0；云端基线构建通过，远端基线 CI 的 Java 精确版本匹配失败 |
| S1 / G3 | PASS | [已交付交互原型](../../design/v1-ui-review.html)，涵盖手机与 Pad、浅深主题、状态、弹层及公告，用户已确认按此方案实施 |
| S2–S5 | 部分 PASS | 分层、六页、离线公告、schema 兼容、生产隔离和本地云端构建已验证；真实服务、设备项及公开发行仍阻断 |
| S6 / G6 | NOT_RUN | 需要符合验收矩阵的手机与 Pad，当前云环境无连接设备 |
| S7 / G7 | BLOCKED | 真实服务准入、正式签名、许可与版权、覆盖升级实测及完整验收 |

## 阶段映射

| 需求 | 实现位置 | 验收障碍 |
|---|---|---|
| V01–V03 | domain/engine、domain/policy、data/repository、Room、既有页面 | 合法真实服务；设备迁移 |
| V04 | ui/renderer | 新版真机富文本和链接体验 |
| V05–V06 | docs/design/v1-ui-review.html | 原型已确认；云端覆盖部分动效路径，真机待测 |
| V07–V08 | Preferences 公告确认键、BuildConfig 版本 | 公告弹层、每版本已读和设置重开已实现；真机安装待验 |
| V09 | debug/release 源集隔离、SecretStore、manifest | 真实审核语义和真机加密/备份验证 |
| V10 | Room 分页与渲染基线 | 真机 P95、帧时间、无障碍 |
| V11 | AI-SE 规范、文档归档、贡献模板、CI 和门禁脚本 | [最终 GitHub Actions 验证](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50742596247) PASS |
| V12 | 正式版本元数据、只读预检、原应用身份 | G2–G7 及签名覆盖兼容 |
| V13 | 无未经准入的扩展入口 | 独立审核后方可开放 |
