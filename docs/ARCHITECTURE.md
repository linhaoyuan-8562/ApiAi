# 技术架构与实现规范

## 1. 分层
Compose UI → ViewModel(StateFlow / 单向数据流) → ChatEngine / UseCase → ProviderAdapter / repository。
Room 是聊天与连接元数据的持久化事实来源。DataStore 仅轻量偏好。SecretStore 单独保存加密密文，Android Keystore 保存加密密钥。AppContainer 手动 DI；避免多模块/Hilt 等未经需求证明的复杂度。共享网络客户端；MockProvider 不需要任何网络。测试中可用受控本地模拟服务，不将正式白名单放宽。
| 包/层 | 责任 | 不允许 |
|---|---|---|
| ui | 页面、用户事件、渲染、状态显示 | 直接网络/数据库/Key |
| presentation | ViewModel、ScreenState、事件 | 持久化 Key，整段历史存 SavedState |
| domain/model | immutable model、能力枚举、终态和业务错误 | Android UI 依赖 |
| domain/engine | 请求快照、上下文裁剪、状态转换、取消 | 重复提交、绕过审批 |
| domain/policy | 服务和能力准入检查、审核闸门 | UI 开关绕过 |
| data | adapter、Room、repo、密钥、配置 | 跨会话隐式取历史 |

## 2. Provider 契约（先 mock，不实现受限真实接口）
ProviderSpec: stable providerId, label, approvedOfficialHost, protocolVersion, credentialKind, eligibility (BLOCKED/REVIEW/APPROVED), modelCatalogStrategy, policyVersion, checkedAt。能力每项 YES/NO/UNKNOWN（UNKNOWN=关闭）。ModelDescriptor: modelId, label, textChat, stream, reasonToggle, approvedSummary, imageInput, nativeAttachment, nativeSearch, contextWindow?, maxOutput?, lifecycle, fetchedAt。内部 ProviderAdapter 提供发现目录、校验许可/凭据、对话及取消逻辑。接口仅对符合准入的真实适配器开放网络；MockAdapter 固定安全数据、不收真实密钥。真实授权及协议验证为独立阶段；不按官网 C 端能力推断 API 能力。

目录缓存按 connectionId/modelId，24h 缓存建议值；失败保留旧目录标注过期；刷新单独可取消，过滤非文本模型及未知能力。公开目录不等于有效推理凭证。默认已验证的可用模型（不硬编码当代服务商模型 ID）。模型下架不自动切换。

## 3. 消息状态机与上下文
状态 IDLE → CONNECTING → GENERATING → REVIEWING → COMPLETED；从工作态进入 FAILED / CANCELLED / FILTERED / INTERRUPTED，每个请求只接受一次终态，忽略已失效 requestId 的迟到事件。引擎拿到 providerId, connectionId, modelId, conversationId, requestId, frozenHistory, capabilitySnapshot；建立 mutex/原子 guard 全局只运行一个生成。只将安全批准事件转换为 UI 及可恢复状态。
事件：Accepted、Progress、ApprovedText、ApprovedSummary、Usage、Completed、Filtered、Failure、Cancelled；未经审查数据仅可短暂存在内存；若审查仅流末进行，必须等待最终批准，不显示中间正文。终态拒绝清除候选与未批准缓存，拒绝单独显示。停止底层工作、取消协程并关闭响应，未审批数据清空。重新生成只允许最后回复；事务替换，不自动重试。
上下文预算 = 模型确认的 contextWindow - reserveOutput - 安全余量；目录不足用经核实保守值。按完整用户/助手轮次从旧到新裁剪请求副本，保留近期轮次和最新提问；提示“部分早期内容未发送”，本地完整历史不删除。最新消息超限则要求缩短，不静默截断、不自动摘要、不跨会话检索。只使用本次会话可信已批准正文。

## 4. 网络与异常（仅合格适配器）
网络实现必须通过 SECURITY_PROVIDER 的准入。共享 OkHttp；HTTPS 官方域名固定白名单，不允许外部配置改变密钥目标；关闭跨域凭据转发，不关闭 TLS 校验。连接超时建议15s，读取空闲120s可配置内部常量。流协议按事件完整边界解 UTF-8、CRLF、多 data 行、空行及注释心跳，忽略非关键未知字段；限制单事件和缓冲大小，EOF 无合法完成标志判中断。请求协程 Dispatchers.IO；明确目录类读请求有限退避，计费生成 POST 不自动重试。429尊重服务商等待规则。认证/权限、余额（仅适用服务商）、参数、限额、离线、超时、服务端故障、内容拒绝彼此区分；不重试拒绝、不换账户、不泄漏正文。错误详情脱敏。

## 5. Room 数据模型（schema 1）
| Entity / 主键 | 字段与约束 |
|---|---|
| conversation / id | title, providerId, credentialId?, modelId, createdAt, updatedAt；updatedAt 索引，断开连接不级联删历史 |
| message / id | conversationId FK→conversation cascade, sequence, role(USER/ASSISTANT), approvedText, state, createdAt, updatedAt；unique(conversationId, sequence) |
| generation / requestId | conversationId FK, assistantMessageId FK, modelId, state, startedAt, finishedAt?, finishReason?, usageInput?, usageOutput?, errorCategory? |
| connection / id | providerId, aliasLabel, secretRef, status, verifiedAt?, policyVersion；无明文 Key |
| model_cache / connectionId+modelId | connectionId FK cascade, modelId, label, capabilityJson, limitJson, lifecycle, fetchedAt |
| DataStore | theme(SYSTEM/LIGHT/DARK), lastConversationId?, textScale；无 Key、大正文或远程配置 |

生成发送单事务创建用户消息、占位回复和 generation；终态提交事务同步请求和会话时间。已批准部分0.5–1秒合批存储（不逐token写）；最终必须落盘。进程重启将残留 CONNECTING/GENERATING/REVIEWING 标 INTERRUPTED，不自动续发。分页查询和稳定 ID；卸载/清数据不可恢复；Room 导出 schemas，生产禁止 destructive migration；迁移测试验证记录完整。秘密存储详见 SECURITY_PROVIDER。

## 6. 渲染和性能
Markdown CommonMark 兼容经许可审查的轻量库转换为 Compose 块结构。分块渲染段落、标题、列表、表格（横向滚动）、代码（等宽、复制、经测试的轻量高亮）、LaTeX 行内/块公式（本地选型PoC，失败用原文）；不为每条消息创建 WebView、不调用在线公式图。HTML、脚本、自动外链图片和命令不执行；用户主动打开普通链接先显示目标。LazyColumn 稳定 key 和 contentType，分页加载；只刷新当前消息。已批准内容以 StringBuilder 聚合40–80ms刷新；最终富解析一次；不在主线程做 I/O/大文本解析。缓存有大小上限、退出会话释放。性能目标按 PRD 实测。
