# EffectDescriptions

## 职责

Tooltip、JEI、EMI 共用的效果文本格式化与可用性过滤。输入已同步的 `EffectSpec`/`ResolvedEffect` 和调用方捕获的 `RegistryAccess`，不接收 Player。

## 契约

- 覆盖全部现有效果类型；属性数值区分加值与乘数，扫描显示半径、持续、冷却和耐久费用。
- 可选伤害类型/标签在注册表缺失或标签为空时隐藏对应行；未知 MobEffect/Attribute 同样过滤。
- 效果名称、正负样式和数值格式只在本次调用生成；调用方各自持有可变文本副本。
- `Context.EMPTY` 表示注册表未知，此时不因不可验证而隐藏行；`Context` 带注册表时执行真实可用性检查。
- `EquipmentCatalog` 在构建能力页时也用本类检查可显示性；缺少可选内容的页面不会注册，避免出现只有标题的空页。
