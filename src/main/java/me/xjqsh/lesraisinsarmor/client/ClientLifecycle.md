# ClientLifecycle

客户端生命周期协调者。公共事件入口只接收事件或从 `Minecraft.getInstance()` 取当前客户端状态，不暴露 `LocalPlayer` 参数。

## 每 tick 顺序

1. `ClientEquipmentView.tick(player)` 推进只读配装视图。
2. 死亡时 `ScanRequestTracker.clearTransient` 清临时请求并清可见结果；否则推进请求超时与反馈。
3. `AbilityHud.tick` 更新 HUD 布局与文案状态。
4. `ScanClientState.tick` 处理结果过期、维度变化和扫描能力丢失。
5. 最后调用 [ScanKeyHandler](../scan/ScanKeyHandler.md).consumeInput 发送按键请求；取消按键绑定不影响前四步。

## 连接与资源

- 退出：重置可见结果与重放水位、连接级请求状态、配装视图（含服务端开关）并失效展示目录。
- 登录：重置连接级请求状态并标脏配装视图。
- 重生（Clone）：只清临时请求与可见结果，保留当前连接的规则和会话水位。
- Data Map 客户端同步与配方同步：无论到达顺序如何都失效 `EquipmentCatalog` 并标脏配装视图。
- 资源重载仍由 [ScanReloadListener](../scan/ScanReloadListener.md) 处理；它只清几何、标脏视图和通知颜色服务。

专用服务端不会加载本类；真实客户端的按键解绑与跨服切换属于联机验收项。
