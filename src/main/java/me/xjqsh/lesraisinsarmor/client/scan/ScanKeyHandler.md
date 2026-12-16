# ScanKeyHandler

扫描键位注册与输入处理。

- `key.lrarmor.scan` 默认 V，分类 `key.categories.lrarmor`；取消绑定不影响配装视图和 HUD 刷新。
- 点击只发送空 `ScanRequestPayload`；是否可用、冷却和耐久由服务端判定。未协商请求通道时不发包，并显示本地兼容性提示。
- 发送前把反馈通道是否存在传给 `ScanRequestTracker`：反馈对端必须先收到 `started` 才能接受结果，旧对端才走无 started 的一次结果路径。
- 未决请求期间合并连续点击。
- 每 tick 的装备视图、请求生命周期、HUD 与结果过期顺序由 [ClientLifecycle](../ClientLifecycle.md) 驱动，本类只保留注册与输入；生命周期适配器在最后调用 `consumeInput`。
- 服务端换装事件不会发到客户端；[ClientEquipmentView](../equipment/ClientEquipmentView.md) 依赖自身 10 tick 的组件指纹比较发现变化。
