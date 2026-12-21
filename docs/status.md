# V1.0.1 开发状态

工作分支 upgrade/v1.0.1 基于 upgrade/v1.0.0 的 3da9309ce780a8f16d0203234f65abb1d642fd73；main 仍为 67ced24fac6ae57586067a069a837508ff001e27。GitHub 无发布标签。上一版验收 APK 位于 a489205fd0958296cea17f3a8a6b7eb799d0f874，SHA-256 为 07a148a9424491524a6d912953a7cdf5ce077f839069f36fa42b26574f02a62b，对应已记录的 V1.0.0 云端构建源码 ca7182a。实核 verName=1.0.0-internal、code=2、com.apiai.client；最新已知分发码 2，V1.0.1 使用 3。

此次附件仅包含文档；4742.jpg 和 4746.mp4 的反馈依据文档描述。对照 [PRD](PRD.md) 的横屏序列做合成回归。设备帧时间、触控延迟、热状态及覆盖安装需真机实际测量。

真实服务仍无已准入适配器。验收 APK 支持离线界面、数据迁移与模拟交互。

- S1–S3 云端实现：圆角、限宽、连接短线、审核后公开摘要、中文状态及离线公告。Room schema 已升至 v2，v1 导出文件保持原样。
- S4–S5 云端回归 PASS：22 项测试、Lint 0 错误，Profile 和 Debug 构建、生产源码及 Manifest 静态检查、[GitHub Actions](https://github.com/linhaoyuan-8562/ApiAi/actions/runs/50785473211) 均通过。实际帧/P95、TalkBack、键盘和设备窗口变化待测。
- 手机与 Pad 实机体验、性能和覆盖安装尚未测量。E01 允许这些事项在 APK 交付后进行。
- 用户确认本次验收 APK 及所含依赖的公开分发权，并授权上传。实际产物 [ApiAI-v1.0.1-internal.apk](https://raw.githubusercontent.com/linhaoyuan-8562/ApiAi/1312b482116d210984c799d4285d9a40f0406793/artifacts/ApiAI-v1.0.1-internal.apk) 为 versionCode 3、com.apiai.client。已从 GitHub 回下载核对 11,268,052 字节及 SHA-256，调试证书与 V1.0.0 验收包匹配。
