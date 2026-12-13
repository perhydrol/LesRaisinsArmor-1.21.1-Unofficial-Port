# ScanEventHandler

主动扫描任务的服务端生命周期。

- `ServerTickEvent.Post` 驱动 `ScanService` 队列。
- 登出、死亡、维度切换、装备变化和服务器停止时取消对应任务。
- 任务不跨会话、不跨维度、不持久化。
- 不读取客户端渲染状态。
