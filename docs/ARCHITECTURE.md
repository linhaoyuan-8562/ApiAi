# 实现架构

以 [ENGINEERING](ENGINEERING.md#3-目标架构) 为主，具体增量和兼容决策见 [V1.0.1 工程说明](ENGINEERING.md)。

| 职责 | 路径 |
|---|---|
| App 组合与入口 | MainActivity 与 app/ClientApplication |
| 状态与页面 | presentation/ClientViewModel、ui |
| 聊天状态机与准入 | domain/engine、domain/policy、domain/model |
| 事务与存储 | data/repository/RoomChatStore、ClientRepository、Preferences、data/database、data/secrets |
| 合成适配 | app/src/debug 与内部 Profile 下的独立提供商和验收资源 |
| 生产适配 | app/src/release 提供空适配，等待真实服务准入 |

ChatEngine 依赖领域 ChatStore。RoomChatStore 实现数据库事务、历史快照及终态持久化。审批和取消规则由引擎处理。Room v1→v2 增加可选获准摘要及语言提示，保持数据库名；公告确认版本存入已有 DataStore 的新键，旧安装缺失此键时视为未读。
