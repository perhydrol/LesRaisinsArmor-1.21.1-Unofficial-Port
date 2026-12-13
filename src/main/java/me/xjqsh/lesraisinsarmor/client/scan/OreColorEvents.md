# OreColorEvents

客户端颜色缓存生命周期事件。

- `TagsUpdatedEvent` 标记颜色表 dirty；`ClientTickEvent.Post` 驱动一次延迟重建。
- `ModelEvent.BakingCompleted` 标记模型就绪并重建；资源重载由 [ScanReloadListener](ScanReloadListener.md) 处理。
- 仅客户端加载，不包含线程或渲染逻辑。
