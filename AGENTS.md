# ApiAI 开发规范

今后采用用户提供的 [AI-SE Standard V1.0](docs/standards/ai-se-v1/STANDARD.md) 与 [Codex 工程模板](docs/standards/ai-se-v1/template/README.md)。前者定义通用工程门禁，后者作为新项目和文档的结构参考。现有项目合并有效规范，避免用模板占位内容覆盖真实记录。

- 先读 [启动说明](CODEX_START.md)、[PRD](docs/PRD.md)、[工程文档](docs/ENGINEERING.md)、[进度](docs/status.md)、[测试证据](docs/test-results.md)、[安全规范](docs/SECURITY_PROVIDER.md) 和 [准入登记](docs/provider-review.md)。
- Android 手机及 Pad 单 app 模块。沿用 Room、DataStore 和离线历史。保持 com.apiai.client 和 schema 兼容，重大需求、费用、签名、许可、不可逆仓库设置须经用户明确确认。
- 执行 S0–S7 和 G1–G7。G3 按当前 PRD 复核视觉。V1.0.1 为已明确的修复，保留此前已确认版式。普通工程事项可独立推进。按实际输出记录 PASS / FAIL / NOT_RUN / BLOCKED。
- 真实服务默认为 BLOCKED。未经适用资格、地区、监护、安全和条款准入，不提供真实网络入口或收集密钥。合成路径限内部变体。密钥、私人对话、签名材料不得进入 Git 或日志。
- 本地安装包可附静态公告，禁止更新联网、后台轮询、应用内下载及安装。禁止扩大到 PRD 非范围或未经核准的 P1。
- 仅在正式门禁通过后通过现有 GitHub 仓库分发当前正式版。禁止公开升级验收 APK、改写历史或擅自添加 LICENSE。过往工程文档存放在 [历史归档](docs/archive/v0.1.0-mock/README.md)。
