# V1.0.1 工程实现与发布

[PRD](PRD.md) 定义 R101-01–R101-10、研发与验收矩阵。项目继续使用单 app 模块和已锁定的 Wrapper、AGP、Kotlin、Compose、Room。上一版 [工程文档](archive/v1.0.0/ENGINEERING.md) 提供继承背景。

- 界面使用 ui/design/ApiTheme 的 ShapeTokens、语义颜色与窗口尺寸。ui/ClientNavigation 管理单个 NavHost、安全边距、局部返回和模型浮层。聊天和历史订阅既有 ViewModel，保留草稿和阅读锚点。选择当前会话绑定的模型复用会话，显式新建仍可创建新会话。
- 摘要走 domain/model/ProviderEvent 和 ChatEngine。只有明确声明状态能力且发出对应事件时使用“正在思考…”。只有审核阶段的获准公开摘要可候选保存。回复完成时原子提交，拒绝、停止、失败和断流丢弃候选。中文原样展示，其余语言只存缺少中文的状态。已保存摘要与后续会话上下文独立。
- Room schema v2 通过 Migration1To2 增加可空摘要与默认关闭的语言提示。所有 v1 数据、关系和密钥隔离保留。设备覆盖安装须分别核实包名、签名和历史恢复。
- Release 保持独立无合成适配，Debug 仅用于合成回归。Profile 单独使用 com.apiai.client.profile，供真机测量，详见 [复现步骤](PERFORMANCE.md)。
- [安全规范](SECURITY_PROVIDER.md)、[准入登记](provider-review.md) 照常执行。交付由长期生效的 [E01](policies/E01.md) 管理，保留真实功能核验、必要安全检查、有效签名、许可与授权。
