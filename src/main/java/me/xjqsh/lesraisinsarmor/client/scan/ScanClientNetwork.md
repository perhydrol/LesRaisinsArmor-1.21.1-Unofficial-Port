# ScanClientNetwork

扫描结果客户端网络入口。

- 接收 `ScanResultPayload` 后交给 [ScanClientState](ScanClientState.md) 做维度、距离、会话和偏移校验。
- 统计接收方块数和字节数到 [RenderProfiler](../profile/RenderProfiler.md)。
- 不触发颜色提取、不信任服务端之外的扫描结果、不持久化。
