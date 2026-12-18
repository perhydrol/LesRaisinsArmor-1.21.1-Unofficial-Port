# datagen/Items

- 数据生成订阅只在物理客户端加载；处理器由 `@EventBusSubscriber(value = Dist.CLIENT)` 自动路由到 mod 总线。
- 物品模型生成器只遍历 `BuiltInRegistries.ITEM` 中命名空间为 `lrarmor` 的条目，不依赖注册器具体类型。
- 模型路径为 `assets/lrarmor/models/item/<registry path>.json`，纹理为 `lrarmor:item/<registry path>`，与迁移前生成结果一致。
- 同时注册 `ArmorDataProvider`（物品 Data Map）与 `SuitDataProvider`（`lrarmor:suit` 注册表）。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
- 服务端数据生成时注册 [ArmorItemTagsProvider](ArmorItemTagsProvider.md)。
