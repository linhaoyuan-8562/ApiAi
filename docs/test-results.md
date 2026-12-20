# 云端验收记录

仅合成输入，版本 0.1.0-mock。各阶段对应本地 Git 同名阶段提交。云环境为 Linux x86_64，JDK/SDK 见 status.md。标准构建命令如下：

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## S0

- 环境准备：沙箱内 Gradle 原生服务及网络接口初始化失败，改用已授权的云端执行环境与工作区专用缓存。预装 Java 21 仅运行时，首次构建缺 JAVA_COMPILER；安装并核对 Temurin JDK 后重试。
- SHA-256 核对通过：Gradle 发行包见 wrapper.properties，Wrapper JAR 为 81a82aaea5abcc8ff68b3dfcb58b3c3c429378efd98e7433460610fecd7ae45f。
- adb devices 无设备。connectedDebugAndroidTest、GitHub Actions、真机、正式签名、安装覆盖、A12/A13 均未验证。
- 修正 Kotlin 默认 JVM 21 与 Java 17 不一致后，标准命令加 :app:assembleDebugAndroidTest 通过（2m31s）。3/3 MockProvider 单测通过，Lint 0 错误、11 警告（版本与图标），Debug APK 9,773,524 字节，aapt dump permissions 未见 INTERNET 或安装权限。设备测试仅编译。

## S1

标准命令加 :app:assembleDebugAndroidTest 通过。2m04s，5/5 单测通过，Lint 0 错误、20 警告。A06/A07 部分覆盖：Robolectric API 35 关闭重开、标题检索、草稿与偏好恢复、连接移除后历史保留、清除数据；JVM 合成密文 IV 与身份绑定。Keystore 真机与设备 schema 基线测试未执行；仅有 v1，暂无跨版本迁移。

## S2

标准命令加 :app:assembleDebugAndroidTest 通过。26s，9/9 通过，Lint 0 错误、21 警告。A03–A07 合成回归覆盖十轮、并发去重、编辑/重生成、截取完整轮、跨会话隔离、逐字节 UTF-8/CRLF、多 data、心跳、空事件、EOF、终止后迟到数据、拒绝、分类错误、取消、残留恢复及级联删除。无真实网络或系统杀进程实测。

## S3a

标准命令加 :app:assembleDebugAndroidTest 通过。35s，10/10 通过，Lint 0 错误、22 警告。A01/A02 合成验证失败无写入、24h 边界、失败保留、未知/退役过滤、模型切换不迁移历史、连接隔离及级联清空目录。S3b/A12 独立 BLOCKED。

## S4

标准命令加 :app:assembleDebugAndroidTest 通过。31s，16/16 通过，Lint 0 错误、19 项依赖版本提示。修正公式测试字符串转义；连续运行窗口测试时出现旧会话，改用当前应用容器显式注入 ViewModel，并隔离测试数据，增加数据库和界面单行断言。A08/A09 部分：Robolectric API 35 手机竖屏发送、切换模型，横屏字体 200% 重建后输入与发送可见，深色 Pad 横屏双栏及输入，设置、混排、链接限制、1000 条合成记录分批读取通过。无实机 TalkBack、完整字体矩阵、帧时间、P95 证据。
