# EquipmentSnapshot

装备解析的不可变结果，包含已解析部件、套装状态和问题列表。嵌套 `ArmorPiece`、`PluginView`、`SuitStatus` 只在该快照与效果解析之间传递。

## 契约

- `pieces` 只包含拥有有效护甲定义的部件；缺失定义的装备不贡献效果，但原版基础属性仍由原版路径处理。
- `PluginView.active()` 同时要求插件定义存在且 `PluginValidation` 通过；非法插件仍在组件中，可拆卸。
- `SuitStatus.complete()` 使用 `SuitDefinition.requiredParts()`，不是固定四件；缺失套装定义时永远不完成。
- 所有列表在构造时复制，空列表使用 `List.of()`。

## 用途

`EffectResolver`、`DamageEffectHandler`、Tooltip 读取同一结构。快照不包含 ItemStack，因此不会把旧物品引用带入延迟写入。
