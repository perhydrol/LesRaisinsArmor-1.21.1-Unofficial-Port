# AttributeEffectManager

动态属性贡献的唯一写入方。

## 写入规则

- 从贡献中筛选 `ResolvedEffect.Attribute`，用 `ArmorModifierIds.effect` 生成稳定 ID。
- 先按 `AttributeDiff` 删除消失或变化的旧修饰符；只删除自己记录过的 ID。
- 再逐项核对实体实际 `AttributeInstance`：已存在且数值/运算相同则零写入，缺失或被其他路径移除则补加。
- 相同效果的不同来源拥有不同 ID，因此拆掉一个来源不会删除其他来源。
- 缓存使用 `WeakHashMap`，不长期持有玩家。

## 边界

- 不处理原版物品基础属性；那由原版换装系统和 `BaseAttributeSync` 的重载修复负责。
- 不把缓存作为权威存储；玩家死亡、重登或换服后从实物重建。
