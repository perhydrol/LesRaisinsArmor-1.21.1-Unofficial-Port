# ScanClientHooks

扫描客户端网络分发钩子。

- 在客户端主线程分别调用结果、结构化回执和有效开关处理器。
- 结果交给 [ScanClientState](../client/scan/ScanClientState.md)，回执交给 [ScanRequestTracker](../client/scan/ScanRequestTracker.md)。
- 不执行服务端逻辑，不持久化；专用服务器可安全加载本类。
- 保持注册入口与业务状态分离。
