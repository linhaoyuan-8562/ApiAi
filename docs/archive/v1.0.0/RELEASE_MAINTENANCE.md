# 发行与维护

[ENGINEERING 第 7–10 节](ENGINEERING.md#7-github-仓库治理与发布) 定义正式发行。GitHub PR 构建使用只读权限，固定 Action 哈希。公开 CI 仅上传测试报告。正式签名由有权维护者保管，完成 G1–G7 后以受验 commit 构建并分发 v1.0.0。

`release.yml` 手动运行 `scripts/check_release.py`，校验标签、Android 版本和门禁记录。它是构建前置检查。正式签名、签名核验、合法服务验收、安装实测和上传见 [工程文档](ENGINEERING.md#10-g1g7-正式发布清单初始全待本次验证)。

保留 applicationId 和版本递增。发布前核对旧 APK 与正式签名证书；签名不同时 Android 拒绝覆盖安装，须单独核验数据转移方案。回退以兼容源码回退并发布更高 versionCode 为主，验证 schema 兼容。APK 和 SHA-256 作为 Release 附件上传。历史模拟 APK 可通过 README 的原提交链接获取。
