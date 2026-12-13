# AttributeEffectManager

动态属性贡献的唯一写入方。

## 写入规则

- 从贡献中筛选 `ResolvedEffect.Attribute`，用 `ArmorModifierIds.effect` 生成稳定 ID。
- 先按 `AttributeDiff` 删除消失或变化的旧修饰符；只删除自己记录过的 ID。
- 再逐项核对实体实际 `AttributeInstance`：已存在且数值/运算相同则零写入，缺失或被其他路径移除则补加。
- 相同效果的不同来源拥有不同 ID，因此拆掉一个来源不会删除其他来源。
- 已应用集合保存在实体的非持久附件 `ATTRIBUTE_STATE` 中，以实体实例为键；客户端副本或同 ID 的重生实体不会继承旧记录。

## 边界

- 不处理原版物品基础属性；那由原版换装系统和 `BaseAttributeSync` 的重载修复负责。
- 不把附件作为权威存储；玩家死亡、重登或换服后从实物重建。
