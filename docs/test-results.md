# V1.0.1 云端验收记录

## S0

- 工作区干净，核对开发分支、main、产物分支及 Git 标签。实际 APK 元数据和 SHA-256 见 [状态](status.md)。
- 基线 `./gradlew :app:testDebugUnitTest --tests '*ChatScreenTest*' --rerun` 通过，33s，3 项。覆盖合成文字聊天、手机横屏字号和 Pad 双栏草稿。基线远端 [Actions](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50742596247) 为历史记录。
- 只收到文字文档，未收到原始反馈截图或视频。源代码检查显示旧 Scaffold 按路由条件插拔全局 topBar，改变内容区起点。真机帧时间和因果归因需要 trace，当前 NOT_RUN。
