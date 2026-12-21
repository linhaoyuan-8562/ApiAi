# ApiAI V1.0.0 项目工程文档

> 2026-12-21 ｜ 正式版实施基线，待执行 ｜ 针对现有仓库而非重新起项目
> 仓库：https://github.com/linhaoyuan-8562/ApiAi ，默认分支 main
> 配套：《ApiAI V1.0.0 版本更新PRD》；遵循 AI-SE Standard V1.0。本文不等于已完成的实现或测试证明。

## 1. 现状与差距

本文件编制时通过 GitHub 只读获取 main 的 README、AGENTS、Gradle 配置、CHANGELOG、docs/ARCHITECTURE、SECURITY_PROVIDER、provider-review、status、test-results 及 ci.yml；读取用户原 PRD v1.1、AI-SE v1.0。未克隆完整源码、未运行构建、未确认已公开的 APK 或操作仓库，以下是所读内容而非本次实测。

| 项目 | 仓库可见基线 | V1.0.0 处理 |
|---|---|---|
| 版本 | 0.1.0-mock / code 1，com.apiai.client | 确认最高公开/分发 code；保持 applicationId、签名身份；正式 1.0.0/code 递增 |
| 工程 | :app 单模块；Kotlin 2.2.20、AGP 8.11.1、Compose BOM 2025.06.01、KSP 2.2.20-2.0.3、Room 2.8.3、DataStore 1.1.7 | 保留可构建锁定版本，先复现，再按确切需求升级，不追求最新 |
| SDK | compile/target 36、min 26、Build Tools 35.0.0、JVM目标17；README JDK21.0.8+9 | 保持现状，核实 Wrapper、工具链和真实构建环境；不要无故提高最低系统 |
| 功能 | 文档报告 Room v1、合成聊天状态机、模拟目录、主题、富文本和宽屏 | 审计实现，复用有测试的逻辑，重画所有主要 UI；补安全、性能、迁移及交互测试 |
| CI | ci.yml 只读权限，校验 debug、schema、禁止 mock INTERNET 与安装权限 | 保留内部测试管线，另设受控正式发布门禁；不放弃 mock 安全检查 |
| 测试 | 历史记录 S5 16项测试通过、Lint 0 errors、未连接真机；远端 CI/签名/覆盖安装未验 | 旧结果仅基线；基于本次 HEAD 重跑；真机证据必需 |
| 准入 | docs/provider-review.md 所有真实服务 BLOCKED；S3b/A12 未通过 | 继续冻结受限能力；没有真实合规服务则阻断正式发布而非交付虚假完整版 |
| 许可 | MIT 为建议，版权主体未确认 | 保留真实现有许可；缺失/冲突时待用户确认，不能自动授权 |
| 公告 | 旧规范无更新提示/联网检查 | 只新增包内静态公告和版本号；不添加更新检查 |

## 2. 工程策略：低额度与低返工

1. 首先查看 git status、HEAD、分支、最近提交、文件树、已有 AGENTS/README/文档与未提交改动；确认本地与远端差异、发布与签名现状。将实际 SHA、变更范围、测试基线写至 status.md。
2. 建议单短期开发分支 upgrade/v1.0.0（如果已有有效分支则沿用）；不重置用户工作、不删除或改写远端历史、不新建仓库。先建立小型需求追踪表 V01–V13 和改动地图。
3. 首先复现基线；按 UI 和架构风险拆成可独立测试的提交。避免全仓重读、并行互相冲突重构、反复升级依赖、大规模无意义格式化。优先现有依赖、脚本、Gradle 缓存、任务增量和组件复用；失败连续两次改策略并记录根因。不要虚报节省 token 百分比。
4. 整体重画 UI 不等于重写业务。先统一设计系统＋基础组件，再按页替换 UI，逐页保留功能；按界面依赖方向移动确需移动的代码并单独跑回归。先复现再改、优先窄测试再全量门禁。
5. 从 PRD、工程文档和实际仓库确定冻结范围。用户只确认关键原型、重大变更、许可、签名和真机验收；一般实现细节自主决定并记录。云端开发、构建、测试、CI；不要求用户安装 Android Studio 或在本机编译。
6. 所有任务在同一项目内推进，阻断事项仅暂停相关任务。无安全/发行授权时仍完成其它允许的开发与验证工作。内部测试包只用于验收，不是“完成正式版”。不声称跨会话自动运行。

## 3. 目标架构

延用单 app Gradle 模块，以 Kotlin 包边界实现可维护性；不引入 Hilt、多模块、复杂用例框架、KMP 或插件系统，除非后续有实测收益的独立变更。保持 AppContainer 组合依赖，单向状态流：Compose 页面 → ViewModel/Event → domain engine 或 repository interface → data implementation；data 返回 Flow/状态，UI 订阅；domain 不依赖 Android UI 和 data 具体类。跨 feature 使用共享域模型或导航 ID，不直接访问他 feature 的内部状态。所有外部能力必须经 policy 模块；UI 从能力快照显示入口但不负责授权。

### 3.1 建议目录（按实际包改造，不强制移动每个可用文件）

```
ApiAi/
  AGENTS.md                   # Codex 约束，替换与合并旧指令
  README.md                   # 实际状态、功能、安装与开发入口
  CODEX_START.md               # 执行顺序、恢复工作
  CHANGELOG.md                # 已确认版本事实，不提前声称发布
  LICENSE                     # 如已经确认，遵循其条款
  CONTRIBUTING.md SECURITY.md # 贡献与报告安全问题
  .gitignore
  .github/
    workflows/ci.yml
    workflows/release.yml     # 正式门禁，独立于 mock
    ISSUE_TEMPLATE/          # bug / feature
    pull_request_template.md
  docs/
    PRD.md                    # 更新到本次 PRD
    ENGINEERING.md            # 本文
    SECURITY_PROVIDER.md      # 保留有效安全要求并复审
    provider-review.md        # 准入记录，默认 BLOCKED
    DECISIONS_SOURCES.md       # ADR及证据
    TEST_ACCEPTANCE.md         # 按本文第9节维护实际映射
    RELEASE_MAINTENANCE.md
    status.md / test-results.md
    archive/                  # 历史规范与历史记录按版本存放
  gradle/libs.versions.toml
  gradle/wrapper/
  app/
    build.gradle.kts
    schemas/                  # 提交 Room 导出结构
    src/main/
      AndroidManifest.xml
      java/com/apiai/client/
        app/                  # MainActivity, AppContainer, graph
        core/design/          # theme, tokens, components, motion
        core/ui/              # adaptive layout, common feedback, accessibility
        core/render/          # markdown/math/text, bounded cache
        feature/onboarding/   # screen, state, event, viewmodel
        feature/chat/
        feature/history/
        feature/providers/
        feature/models/
        feature/settings/    # about/changelog appearance privacy
        domain/model/
        domain/engine/
        domain/policy/
        domain/repository/
        data/local/           # Room entities/dao/migrations
        data/secret/          # SecretStore
        data/preferences/     # DataStore
        data/provider/        # adapter contracts, policy-approved implementation only
        data/repository/      # interface implementation
      res/                    # strings, drawables, bundled truthful changelog
    src/debug/                # 内部测试或模拟能力，生产不引用
    src/test/                 # JVM, state machine, fixtures, unit/Robolectric
    src/androidTest/          # device, Compose, migration, Keystore
```
包和文件名是职责建议，不是要求 Codex 机械重建目录。如果实际已有等效类，复用并在文档列实际路径。每个 feature 明确 owner/公开 API 与测试；减少跨包耦合和反复复制组件。必要时使用编译边界或轻量依赖检查，先不新增构建插件。

### 3.2 数据和状态契约

- Room：聊天、连接元数据、模型目录及 generation 持久化事实来源；DataStore：theme、lastConversationId、非敏感 UI 偏好、lastAcknowledgedAnnouncementVersion；SecretStore 独立隔离。UI 不保存真实密钥或聊天全文到 SavedState；保存恢复所需最小 ID/滚动锚点。
- 基线 schema v1（实际实体字段以 app/schemas 和 DAO 为准）：conversation(id,title,providerId,credentialId?,modelId,createdAt,updatedAt)，message(id,conversationId,sequence,role,approvedText,state,createdAt,updatedAt)，generation(requestId,conversationId,assistantMessageId,modelId,state,startedAt,finishedAt?,finishReason?,usageInput?,usageOutput?,errorCategory?)，connection(id,providerId,aliasLabel,secretRef,status,verifiedAt?,policyVersion)，model_cache(connectionId+modelId,...capability,lifecycle,fetchedAt)。保留关系、唯一序号、必要索引；移除连接不级联删除历史，删会话事务清理关联行。
- 优先不变更数据库结构；若需要新增字段，明确用途并由实际当前 schema 递增（例如 v1→v2），编写非破坏性 migration、导出 schema、真实迁移测试（记录/索引/FK/默认值）；生产禁止 fallbackToDestructiveMigration。不得为美化 UI 清空历史。DataStore 缺失公告版本视为未读，不触发旧数据破坏；公告状态不放 Room。
- 发布身份：保持 com.apiai.client，如已分发 APK 签名不同则无法无损覆盖；明确告知会保留还是丢失数据，先确认可行迁移/风险，绝不假定覆盖成功或强制卸载。模拟连接/历史只能作为历史本地资料保留且清楚标示，不转为真实连接、不自动发送模拟历史到外部；对原有数据迁移进行安全复核。

### 3.3 ChatEngine 与接口边界

保留已测状态机，在实际代码核对后补缺：IDLE→CONNECTING→GENERATING→REVIEWING→COMPLETED；FAILED/CANCELLED/FILTERED/INTERRUPTED 终态。请求不可变快照（conversation/model/connection/request ID、已批准的当前会话上下文与能力信息）；单活动请求去重；一次终态；无效请求迟到事件丢弃；停止取消底层工作及未批准缓存。离线保留草稿；恢复时残留运行态标 interrupted，不自动重发或多扣费；编辑/重生成明确确认，失败有恢复状态，不删除无关历史。根据已核定模型限制裁剪完整旧轮次的请求副本，保留本地全文，提示早期部分未发送。不能静默更换服务或模型。
- ProviderSpec、ModelDescriptor、CapabilityStatus YES/NO/UNKNOWN、ProviderAdapter、PolicyGate 等类型必须强制准入、能力、许可与安全约束，UNKNOWN 关闭。目录/模型退役按现有规范处理，缓存建议24小时，失效有标记；真实目录与授权不能用原型名称推断。
- 所有真实服务商目前均未通过登记。不得实现或启用针对不符合受众、安全、用户授权、移动客户端密钥政策或地区要求的真实接入；不得要求、接收或使用用户真实密钥开展开发测试。保留受控合成测试契约和内存/本地测试夹具。后续服务商接入由资格、安全与官方条款审核结果决定；本次文档不提供受限服务访问或规避步骤。
- 只有通过审核内容可以进入状态流、渲染、复制及数据库；如果审核为最终审核，显示状态文字直到批准；不显示未经批准的文本/推理。拒绝不自动重试、不改用另一账号/服务。异常分类可持久化脱敏码，不写原始响应或密钥。

### 3.4 渲染与性能设计

现有 CommonMark/GFM、公式子集复用；本地解析，未识别公式回退原文，安全链接提示。不引入逐消息 WebView、在线公式图、远程图片自动请求。稳定 LazyColumn key/contentType，分页与可见区域更新，聊天和历史渲染隔离；获准消息在后台合批，40–80ms为初始 UI 更新窗口；存储按约0.5–1秒合批且终态必落盘；最终富文本解析一次，缓存有容量限制。I/O、解析工作不占主线程；避免全列表重新组合、重型位图/阴影/模糊；调整须以实际测量为准。

## 4. UI 重构实现要求

以 PRD 第4–5节为视觉和动效单一标准。建立 ColorScheme、Typography、Spacing、Shape、MotionTokens 等集中主题；语义颜色（surface/outline/onSurface/primary/error/selected）匹配浅深主题，控件不自带各自颜色值。可复用：AppScaffold、ModelSelector、Composer、MessageBlock、HistoryRow、EmptyState、ErrorState、AppSheet、ConfirmDialog、AnnouncementContent、灰色圆胶囊 ScrollThumb。页面 state/event 清晰、无副作用直接启动重复请求。路由只传 ID，导航状态独立于聊天引擎；Pad 与手机共用页面和状态而不是复制业务。

动效选型以已有 Compose API 为主：AnimatedVisibility、AnimatedContent、animate*AsState、Lazy 列表 item placement、NavHost transition（核对锁定版本 API），系统 IME/insets 和手势组件。统一 motion scale（从平台/辅助功能设置获得、实测关动画路径），在降低模式取消大幅位移动画、循环视觉，不改变业务时机。不得通过动画结束回调才持久化/发送/取消。禁止借此引入大而重复的动画框架或每条消息多层 animate。用 Compose test clock 验证终态/中断/减少动画，并真机测帧；只在确有必要时引入并锁定小型测量依赖。
- 先出 G3 可交互参考与截图状态矩阵，走一次集中确认。实施按主题/组件→壳层→聊天和历史→接入/模型→设置和公告→动画审核顺序，每步单独回归。所有页面、菜单、空白和错误态必须重新对照设计；保留用户指定滚动条。
- 字符串集中 string resources；支持 TalkBack 语义、可读视觉焦点、48dp最小触控、200%字体；在中低性能屏幕及宽屏变化中不遮挡输入或操作。无隐藏不可访问的核心操作。
- 公告将当前版本匹配的内容作为本地资源；测试与 CHANGELOG 同版本同步，release gate 验证版本/公告一致；首次接入期间不强遮流程。单次显示由 DataStore 持久状态与导航状态协调，防止旋转造成重复弹窗；只有用户关闭/知道了才写已读。手动查看不影响聊天。

## 5. 依赖与构建配置

默认继续使用现有 Gradle Wrapper、version catalog、Kotlin、Compose BOM/Material 3、Lifecycle、ViewModel、Navigation Compose、Coroutines、Room/KSP、DataStore、CommonMark/GFM、JUnit、Robolectric、Compose 测试及 Android runner。以实际可复现环境确认版本，不将历史版本宣称为最新或自动升级。新增依赖必须说明现有能力不足、许可、体积、兼容、维护情况及测试；不使用动态版本和未经许可组件。保持 Gradle Wrapper 校验、固定 Actions commit、依赖许可及安全审查。正式构建版本Name=1.0.0，Code高于已分发最高值；关于从实际元数据读取。内部测试包打明显非正式标识，必要时与正式 applicationId 区分并验证历史兼容；不把 mock 资源和菜单编进公开正式包。历史 mock 版本与发布工作流不得被冒用为正式发布。

## 6. 安全、隐私与准入（不可跳过）

继续遵循现有 docs/SECURITY_PROVIDER.md；本文不放宽任何保护。SecretStore 使用 Android Keystore 与独立加密密文，本地私有空间，禁止记录、回显、备份或将凭据送入 Git/CI；真实密钥输入/网络能力不暴露给未获准服务。校验失败、密钥失效和删除均遵守已定规则；备份排除检查 Android 不同 API；明确本地数据库沙盒不等同独立加密，按实际能力如实告知。合成测试使用固定无效凭证。无自建服务、遥测、隐式远程图片、版本更新联网。审核规则、目标受众、年龄与监护、服务条款、设备权限和数据发送边界均须验收。DeepSeek 等候选的资格不因用户有 Key 或旧文档而自动生效；不开发对本项目受众不合格的服务。正式 release 只有在至少一项服务通过独立合规和必要真实授权验收且所有门禁通过时才可宣称正常聊天。否则只记录阻断，不公开模拟 APK或虚构正式版本。

## 7. GitHub 仓库治理与发布

现有仓库公开，保留其身份、历史、标签、issues 与用户改动。建议短期 feature/fix/upgrade 分支→PR→main；每个 PR 对应需求ID、变更范围、测试及截图。提交示例 feat(ui): redesign chat composer [V05]、fix(chat): guard cancelled events [V02]、docs: refresh release gates [V12]。若权限和平台能力允许，建议对 main 启用需要 CI 通过的保护；属于仓库管理设置，须经用户同意后执行。不能擅自 force push、删标签、重写历史、改仓库可见性、改许可证或删除 release。

- README 顶部明确当前真实状态、安装方式、设备/版本、数据和服务限制、截图与开发入口；未发布前不得写“正式版已发布”或伪造链接。CHANGELOG 新增 Unreleased/1.0.0 待核验章节，保留0.1.0-mock历史。release 后对应确切日期、标签与公告。
- 原有 docs/PRD.md、ARCHITECTURE、UI_UX、DEVELOPMENT、TEST_ACCEPTANCE、RELEASE_MAINTENANCE、DECISIONS_SOURCES、SECURITY_PROVIDER、provider-review、status、test-results 要逐项合并新规范并去除矛盾；旧文件如归档则保留 git 历史，修正全部入链。AGENTS.md 更新索引与执行约束，CODEX_START 指明当前阶段。不要留两个都声称是最新权威的文档。只保留 docs/PRD 与 ENGINEERING 为主规范，其余专项文档引用相应章节或落实证据。
- 添加贡献说明、PR 模板、issue 模板、安全报告路径；不公开私人用户数据、签名材料、真实 Key。LICENSE 若已获授权则保留；否则等待协议与版权确认，不能擅自添加许可。源码树中不要存 APK、构建缓存、IDE个人配置、local.properties、密钥文件、日志和真实测试样本；保留 wrapper、schema 及明确需要的资源。发现泄漏先阻断、报告、按获授权流程处置；不要擅自改写历史。
- CI：现有 mock 构建工作流不要直接改成有权正式发布。普通 PR 只读最小权限，固定 Actions commit，缓存依赖不含密钥，取消冗余同分支任务，集中上传测试报告；维护 schema、manifest 权限、secret scan、版本检查。正式签名与 release 由独立受控流程处理；不可向非信任 PR 暴露 secrets 或使用可写权限执行其代码。签名身份由项目所有者合法保管，不要求在聊天里粘贴凭据。
- GitHub Releases：不公开 Alpha/Beta/RC/mock APK；内部 CI artifact 可以用于验收，明确标内部，避免面向公众宣传。G1–G7 通过并获得发行授权后，基于已验收 commit 生成唯一 v1.0.0 正式标签、签名 APK、SHA-256、安装说明、已知限制和更新日志。若有 ARM64 与通用版本，名称、ABI、体积和说明匹配真实产物；尽量只提供一个适合目标设备的易安装正式包。签名、安装、升级兼容和校验验证通过后才公开。后续紧急修复标签递增、保持签名身份；不覆盖旧标签或旧 release，回退优先源码 revert 并发布更高 versionCode 的修复版本，数据库兼容先验证，不保证 Android 降级安装。

## 8. 开发阶段与每阶段输出

| 阶段 | 执行 | 退出证据 |
|---|---|---|
| S0 / G1–G2 | 审计实际仓库、锁定 HEAD、梳理需求/现状、恢复云端构建、识别真实准入和签名阻断 | baseline SHA、实际命令、结果、风险/依赖表、迁移和 P0 映射 |
| S1 / G3 | 新 UI 高保真参考、手机/Pad浅深、状态与交互设计、确认 | 原型/截图、用户确认记录、明确差异 |
| S2 | 更新文档/目录，集中主题、MotionTokens、接口/状态边界，本地数据兼容；只做必要重构 | 架构差异、窄测试、schema及迁移结论 |
| S3 | 重画六页/弹层/状态，聊天富文本、历史、IME、动画、公告与版本 | 各页面截图和操作测试，V01–V08 对应实现路径 |
| S4 | 安全、准入状态及生产隔离、性能调优、无障碍与异常回归 | 准入记录/真实阻断、fixture tests、性能待测/实测明细 |
| S5 / G4–G5 | 完成 P0、清理仓库、PR/CI 全量回归、生成内部验收包 | 需求测试矩阵、测试日志、CI链接或未运行原因、无密钥检查 |
| S6 / G6 | 手机和 Pad 必需实机测试，覆盖安装、系统动画、低性能、Keystore、用户UI验收；修正问题 | 实际机型、测量报告、缺陷与修复、用户验收 |
| S7 / G7 | 正式产物及发行申请，核对版本、签名、标签、文档与权限；授权后公开 | 签名、SHA256、APK路由、release链接、最终审计；阻断则不得公开 |

每阶段更新 status.md（日期、HEAD、完成需求、未通过、下一步）及 test-results.md（真实命令、输出、测试数量、耗时、环境）；正常可执行事项继续推进，不能因首个内部 APK 完成而结束全部工作。变更较大先小提交再整合；如环境费用/权限或不可逆操作受阻，保留当前成果并提供恢复指令。

## 9. 验收矩阵与可观察证据

| 用例 | 关联 | 验收操作/预期 | 证据 |
|---|---|---|---|
| T01 | V01,V09 | 未获准/未知服务无真实入口，合成目录空/过期/失败、删除后历史保留 | 资格闸门单测、合成 UI 测试、准入表 |
| T02 | V02 | 十轮、快速重复发送、生成时切页、取消/迟到/拒绝/断网/重试确认、进程重建 | engine 单测、集成、设备回归；不发送真密钥 |
| T03 | V03 | 1000条合成记录列表、标题搜索、删除确认、离线读、会话隔离、升级迁移 | Room + migration tests、实机覆盖测试 |
| T04 | V04 | 中文/长文/混排、代码复制、Markdown表格、公式兜底、链接/异常输入 | 渲染单测/Compose测试和截图 |
| T05 | V05 | 六页和所有弹层、空态、错误态，浅深、手机窄屏/Pad/横竖/分屏、200%字体、TalkBack | 原型确认、真实截图矩阵及设备报告 |
| T06 | V06,V10 | 快速连续点击/返回/取消，抽屉/弹层/主题/列表/输入动画；系统关闭动画、旋转、键盘；无卡顿重复请求或操作阻塞 | 测试时钟、合成事件测试、真机帧/延迟测量 |
| T07 | V07 | 全新装、升级、同版本重开、数据清除、公告关闭、手动再开、旋转、离线；无后台更新流量 | DataStore测试、Compose测试、权限/调用审计 |
| T08 | V08 | 关于与包元数据/公告一致，主题持久化、设置项全可用 | 构建元数据检查、UI测试 |
| T09 | V09 | 敏感数据不进日志/Git/备份；审核后才显示，拒绝未落库；真实服务准入、签名与许可均不虚构 | 安全审查、manifest/备份检查、Keystore真机、准入证据 |
| T10 | V10 | 10次冷启动、获准事件延迟、各交互≥10轮帧数据、1000历史、APK体积、无障碍 | 基准报告含设备/环境/分布/P95与PRD目标对照 |
| T11 | V11 | 新文档有效链接、代码边界、贡献/安全模板、schema、CI、无密钥/二进制、无历史破坏 | diff、lint、路径审计、CI |
| T12 | V12 | 真实合法服务功能和保护证据、正式签名、覆盖升级、版本/标签公告一致、无模拟入口、校验值、安装、授权 | release checklist、实机报告、APK检查、签名/校验、最终授权 |
| T13 | V13 | 未经确认的附加能力隐藏，无虚假按钮 | capability tests；P1不阻断P0 |

已通过的历史测试不能自动计入本版本通过。结果使用 PASS / FAIL / NOT_RUN / BLOCKED，不允许把编译测试 APK 当成实际设备测试。每行必须填实现路径、测试路径、命令/证据、真实结果和负责人；安全或核心P0失败阻断发行。

基础命令以仓库现有 Wrapper 验证为准，S0先记录版本，之后窄测试再全量：
```sh
git status --short
git rev-parse HEAD
./gradlew --version
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
# 只有具备设备或受控云端模拟器，实际运行并保存报告：
./gradlew :app:connectedDebugAndroidTest
# 正式 release 构建/签名流程仅在门禁及授权满足后执行
```
构建报告在 app/build/reports 下，核对报告真实路径。 release 前做一次干净全量构建和相应 release 变体静态检查、产物权限/包名/版本、schema 和签名检查；签名配置不可用明确标 BLOCKED。无远端 CI 权限或真机时保留实际本地云端测试并单列未验；不伪造 CI URL 或提交 SHA。性能使用固定 release-like 构建、设备与测量方法，不以模拟器 debug FPS 冒充真机 release。

## 10. G1–G7 正式发布清单（初始全待本次验证）

- [ ] G1 PRD V01–V13 映射完成；P0未被静默减少。
- [ ] G2 已核对源码环境、依赖许可、安全架构、服务商准入与签名/迁移风险；没有未解决的关键风险。
- [ ] G3 UI 原型获用户确认，并完成视觉对照与必要修订。
- [ ] G4 V01–V12 全实现、无生产 mock/占位功能，无额外未批准范围。
- [ ] G5 云端全量构建、lint、单元/集成、迁移、审核、安全和性能检查有真实证据。
- [ ] G6 手机/Pad 必要真实体验、可访问性、启动/帧/迁移/覆盖安装实测通过；记录机型与实际结果。
- [ ] G7 安全准入、许可、版权、签名、版本/公告、APK/校验、发行说明与回退均满足；获用户明确发布授权。

正式交付报告模板：产品版本；实际提交 SHA；变更概要；V01–V12 实现与测试结果；CI 链接；实机与性能结果；未验证事项/风险；APK 实际文件名、版本Code、大小、SHA-256、签名核验；标签/Release链接（只有实际发行后填写）；升级/回退说明。任一核心、安全门禁未过则报告具体阻断与恢复步骤，绝不更改状态或以测试包冒充正式版本。

## 11. 迭代维护

修复版本 1.0.x 仅修正与兼容，1.x.0 新增向后兼容能力，重大不兼容另行确定。每次版本更新先写简短变更 PRD、影响矩阵、迁移/兼容风险、回归清单，再实现；同步 CHANGELOG、包内公告、版本号与发布记录。保持 provider adapter/policy、ChatEngine、渲染组件、设计令牌、存储迁移接口独立，让新增合规功能可局部扩展；不提前建长期记忆/搜索/RAG框架。依赖按安全风险和收益分批维护，复查适用服务条款；涉及费用、隐私、受众、发行和不可逆操作独立授权。记录可复用测试与故障修复，减少未来 Codex 重复分析和额度消耗。

## 12. 参考与优先级

用户原 PRD v1.1、AI-SE Standard v1.0、仓库 main 的上述现有文件（截至编制日期只读查阅）。基线依赖版本来自仓库配置，不代表新版本官方推荐；开发者若新增依赖/协议能力，必须在合法授权范围内核实相关官方文档、许可和兼容性并记录日期、链接、结论。新 PRD 与本文件为本次升级主依据，特别是本地公告取代旧规范“不提示更新”的文字但不放开联网更新。安全与合规要求不受优先级覆盖。实际源码若与文档不符，先记录差距再按目标最小改造，不假定尚未读到的功能已实现。
