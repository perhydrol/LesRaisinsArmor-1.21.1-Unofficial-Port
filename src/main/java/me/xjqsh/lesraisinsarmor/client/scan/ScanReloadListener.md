# ScanReloadListener

资源重载监听器。

- 在重载 apply 阶段清除扫描结果和几何会话，并让 [OreColorService](OreColorService.md) 使颜色表失效。
- 世界位置从不持久化，重载后必须由服务端重新扫描。
- 不主动读取资源，不阻塞重载线程。
