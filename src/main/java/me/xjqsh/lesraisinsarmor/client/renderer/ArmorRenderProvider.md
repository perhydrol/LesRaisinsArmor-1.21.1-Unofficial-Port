# ArmorRenderProvider

每个护甲物品一个的 `GeoRenderProvider`。

## 契约

- 首次请求时创建 `BedrockArmorRenderer`，之后复用；不按实体创建，不把某个实体的上下文写进其他物品的渲染器。
- 每次请求都读取 `LrArmorItem#getSuitIdf`。视觉套装变化时丢弃旧渲染器并延迟重建，避免把首次查询的套装永久绑定到 Item。
- 视觉套装先经 `SuitId` 归一化：裸名使用 `lrarmor` 命名空间，`namespace:path` 保留命名空间；模型基路径为 `<namespace>:armor/<path>`，因此数据包使用完整套装 ID 时不会把冒号拼进资源路径。
- 只返回渲染器，不调用四参数 `prepForRender`；渲染上下文由 GeckoLib 的标准路径或 Epic Fight 转换器提供。
- `renderer_create` 只统计本模组构造渲染器的次数和耗时，不代表模型解析、纹理上传或 Epic Fight 烘焙。
- 物品侧入口见 [LrArmorItem](../../item/LrArmorItem.md)。
