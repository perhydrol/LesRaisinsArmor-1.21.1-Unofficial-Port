# ScanKeyHandler

扫描键位注册与客户端 tick 驱动。

- `key.lrarmor.scan` 默认 V，分类 `key.categories.lrarmor`。
- 点击只发送空 `ScanRequestPayload`；是否可用、冷却和耐久由服务端判定。未协商请求通道时不发包，并显示本地兼容性提示。
- 发送前把反馈通道是否存在传给 `ScanRequestTracker`：反馈对端必须先收到 `started` 才能接受结果，旧对端才走无 started 的一次结果路径。
- 每客户端 tick 依次刷新 [ClientEquipmentView](../equipment/ClientEquipmentView.md)、[ScanRequestTracker](ScanRequestTracker.md)、HUD 状态与 [ScanClientState](ScanClientState.md) 过期/资格检查；不包含渲染或颜色逻辑。
- `LivingEquipmentChangeEvent` 只在服务端实体 tick 发出，客户端收不到，因此换装不由该事件通知；[ClientEquipmentView](../equipment/ClientEquipmentView.md) 依赖自身 10 tick 的组件指纹比较发现变化。
- 未决请求期间合并连续点击；数据同步与配方刷新只标脏缓存。
- 登出重置连接与会话水位；重生清屏但保留水位；死亡清除临时请求。
