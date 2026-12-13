# ClientSetupHandler

- 仅在物理客户端加载。
- 注册 `ProfileClientEvents.ReloadListener`，资源重载时结束正在进行的性能采集并记录中断原因。
- `onClientSetup` 在客户端主线程读取一次 `lrarmor.renderMode` 并记录实际模式。
- 渲染策略和监控协议分别见 [ArmorRenderMode](../../../../../../../doc/cookbook/performance-profiling.md) 与 [rendering-plan](../../../../../../../doc/rendering-plan.md)。
