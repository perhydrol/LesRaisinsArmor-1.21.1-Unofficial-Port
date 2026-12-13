# ArmorClientExtensions

每个护甲物品一份的 `IClientItemExtensions`。首次请求时创建对应套装的 `BedrockArmorRenderer`，之后复用。

## 契约

- 只实现 `getHumanoidArmorModel`，使用 GeckoLib 4.9.3 仍保留的四参 `prepForRender` 过渡入口。
- 不填充缺失的渲染上下文；升级 GeckoLib 时应改用十参重载并从实际渲染层传入 `MultiBufferSource` 和时间参数。
- 渲染器实例按物品隔离，套装纹理路径由 `LrArmorItem#getSuitIdf` 决定。
