# ScanClientNetwork

扫描客户端网络入口。

- 客户端启动后安装三个处理器：结果交给 [ScanClientState](ScanClientState.md)，结构化回执交给 [ScanRequestTracker](ScanRequestTracker.md)，服务端有效开关交给 [ClientEquipmentView](../equipment/ClientEquipmentView.md)。
- 回执在客户端游戏线程消费；当 HUD 不可见时，拒绝/取消原因回退到动作栏，避免同一原因在动作栏与 HUD 重复。
- 统计接收方块数和字节数到 [RenderProfiler](../profile/RenderProfiler.md) 的现有扫描计数。
- 不触发颜色提取、不信任服务端之外的扫描结果、不持久化。
