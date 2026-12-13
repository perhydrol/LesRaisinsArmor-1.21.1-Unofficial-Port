# ScanClientState

客户端扫描结果缓存与失效规则。

- 接收时复验维度、中心距离、会话单调性、每项偏移和加载状态；无效结果不覆盖当前结果。
- 结果保存会话、中心、半径、持续时间、起止 tick 和位置快照。
- 维度切换、离开世界、资源重载、过期或失去扫描装备时清除。
- 每 10 tick 检查一次装备，避免每帧解析装备。
- `Result` 是只读记录；`revealRadius` 用 `now - startTick` 在前 8 tick 展开，`fadeAlpha` 用绝对剩余 `endTick - now` 在最后 12 tick 淡出。
