# ScanEventHandler

主动扫描任务的服务端生命周期。

- `ServerTickEvent.Post` 驱动 `ScanService` 队列，并注入 [ServerScanOutput](../network/ServerScanOutput.md) 适配器；性能分区见 [ModProfiler](../util/ModProfiler.md)。
- 登出/离开世界离线清理；死亡、维度切换和护甲槽变化在线发送结构化取消，取消事件同样经输出适配器。
- 所有清理只接受 `ServerPlayer` 且只处理服务端关卡事件。单人集成服务器中客户端实体触发的 `LivingDeathEvent`/`EntityLeaveLevelEvent` 不会访问服务端任务表。
- 普通手持物变化不再取消扫描；`finish` 仍会重新校验来源与组件。
- 数据包重载取消在线任务并清空限频记录；服务器停止静默清空；COMMON 配置重载仍在服务端线程调用同一重载取消入口。
- 任务不跨会话、不跨维度、不持久化；不读取客户端渲染状态。
