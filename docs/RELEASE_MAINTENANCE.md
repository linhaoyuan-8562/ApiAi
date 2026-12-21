# V1.0.1 发行与维护

[PRD §8](PRD.md) 定义正式发布条件。保留 com.apiai.client，versionName 1.0.1，核对旧分发码为 2 后选用 code 3。正式签名、许可版权、合规、手机及 Pad 体验、覆盖安装和真机性能证据须在发布前完成。

公开 CI 用只读权限，上传测试报告。release.yml 在预检时核对标签、构建版本与门禁。全部通过后才创建 v1.0.1 标签并在 GitHub Releases 分发已验签 APK、SHA-256、实际更新内容及安装说明。内部 APK 只用于合成验证和受控真机验收。

覆盖安装需核对旧证书与正式证书，保持应用身份与 Room v1→v2 兼容。回退用经验证的修复源码和更高 versionCode 发布，防止低版本直接降级导致数据不兼容。旧版兼容记录见 [归档](archive/v1.0.0/RELEASE_MAINTENANCE.md)。
