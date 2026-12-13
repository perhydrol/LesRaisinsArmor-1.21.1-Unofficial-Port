# ScanClientState

客户端扫描结果缓存与失效规则。

- 接收时复验维度、中心距离、会话单调性、每项偏移和加载状态；无效结果不覆盖当前结果。
- 结果保存会话、中心、半径、持续时间、起止 tick、位置快照与服务端返回数量。客户端过滤未加载位置后为空时保留 `serverCount`，不推断附近无矿。
- 维度切换、离开世界、资源重载、过期或失去扫描装备时清除可见结果；`clear` 保留会话水位，只有新连接 `reset` 清零。
- 每 10 tick 检查一次 `ClientEquipmentView.hasScanAbility()`，不重复解析装备。
- `Result` 是只读记录；`revealRadius` 用 `now - startTick` 在前 8 tick 展开，`fadeAlpha` 用绝对剩余 `endTick - now` 在最后 12 tick 淡出，`visibleAt` 在 `endTick` 当 tick 即为 false。
- 结果接受前询问 `ScanRequestTracker`，重复包、取消后的迟到包和旧会话不会复活几何。
- HUD 不可见时，动作栏区分“服务端返回 0 个位置”和“返回了位置但都不在已加载区块”；后者使用 `hud.lrarmor.not_loaded`，不误报“未发现矿物”。
