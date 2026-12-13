# LrArmorGeoModel

单个视觉套装的 `DefaultedItemGeoModel<LrArmorItem>`。

## 契约

- 构造参数是归一化后的模型基路径（`<namespace>:armor/<path>`）；模型与纹理路径由 `DefaultedGeoModel` 生成，仍为 `<namespace>:geo/item/armor/<path>.geo.json` 与 `<namespace>:textures/item/armor/<path>.png`。
- 动画路径显式返回共享的空闲动画文件，避免 `withAltAnimations` 再次拼接 `animations/item/`。
- `static` 模式且 [ArmorAnimationState](ArmorAnimationState.md) 判定当前动画文件只有元数据时，跳过父类 `handleAnimations` 并只记录跳过次数。其余情况完整执行父类路径，包括资源包加入真实关键帧后的回退。
- 不修改全局 GeckoLib 类，不合并实例 ID，不复制骨骼缓存。静态判定只在资源重载时更新。
