# BedrockArmorRenderer

单个护甲物品的 GeckoLib 护甲渲染器。

## 契约

- 模型基路径由 Provider 归一化为 `<namespace>:armor/<path>`，默认命名空间为 `lrarmor`；动画共用 `lrarmor:animations/item/armor/default.animation.json`。
- 不在这里调用 `prepForRender`。标准路径由 GeckoLib `InternalUtil` 传入完整上下文，Epic Fight 路径由 `GeoModelTransformer` 准备。
- `actuallyRender` 只增加 `armor_draw` 计时，不改变绘制顺序、可见性或姿态。
- 模型视图策略见 [LrArmorGeoModel](LrArmorGeoModel.md)；Provider 生命周期见 [ArmorRenderProvider](ArmorRenderProvider.md)。
