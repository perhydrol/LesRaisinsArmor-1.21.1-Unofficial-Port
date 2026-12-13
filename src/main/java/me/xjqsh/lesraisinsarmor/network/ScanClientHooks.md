# ScanClientHooks

扫描结果 payload 的客户端分发钩子。

- 仅在客户端主线程调用 [ScanClientState](../client/scan/ScanClientState.md).accept。
- 不执行服务端逻辑，不持久化。
- 保持注册入口与业务状态分离。
