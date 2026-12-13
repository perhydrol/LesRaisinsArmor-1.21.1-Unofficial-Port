# ClientSetupHandler

- 仅在物理客户端加载，只处理客户端资源与可选兼容初始化。
- 注册四个资源重载监听器：`ArmorRenderConfigManager`（显示位掩码）、`ArmorAnimationState`（动画文件静态指纹）、`ProfileClientEvents.ReloadListener`（结束采集并记录重载中断）、`ScanReloadListener`（清除扫描结果和颜色缓存）。
- 不再通过 `RegisterClientExtensionsEvent` 注册护甲渲染器。护甲模型由 GeckoLib 4.9.3 的 `GeoRenderProvider` 发现，入口在 [LrArmorItem](../item/LrArmorItem.md)。
- `onClientSetup` 在客户端主线程读取一次 `lrarmor.renderMode` 并记录实际模式；初始化矿石颜色服务。只有 `ModList` 报告 Iris 存在时才读取公开 API 可用性并记录；只有 `ModList` 报告 Epic Fight 存在时才加载 `EpicFightClientCompat`。
- 渲染策略和监控协议分别见 [ArmorRenderMode](../../../../../../../doc/cookbook/performance-profiling.md) 与 [rendering-plan](../../../../../../../doc/rendering-plan.md)。
