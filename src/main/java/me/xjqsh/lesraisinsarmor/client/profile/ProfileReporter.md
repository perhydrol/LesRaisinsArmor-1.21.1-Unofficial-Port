# ProfileReporter

报告目录、环境版本和异步写出适配层。

## 契约

- 目录固定为游戏目录下 `lrarmor-profiles/<yyyyMMdd-HHmmss>-<mode>-<suffix>/`。
- 环境记录 Minecraft、NeoForge、GeckoLib、Epic Fight、Iris、Sodium（缺失时 `absent`）与 Java 版本，不记录玩家或服务器信息。
- 使用 `CompletableFuture` 公共线程池写出；工作线程只访问 [ProfileReport](ProfileReport.md) 的纯数据和目标路径。
- 完成回调切回客户端线程，调用 `RenderProfiler.completeWrite()`，成功显示相对路径，失败只提示一次。
- 不做常驻线程、不轮询、不依赖服务端。
