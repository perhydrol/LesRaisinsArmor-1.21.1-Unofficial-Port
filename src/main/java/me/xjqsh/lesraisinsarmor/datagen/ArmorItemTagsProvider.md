# ArmorItemTagsProvider

为 ModItems 注册的 LrArmorItem 追加原版部位、耐久与可穿戴附魔标签。部位取自物品类型，未支持的动物护甲会使生成失败。普通物品不参与。

直接写入 enchantable 下的标签，保留原版对通用护甲附魔的聚合，同时避免基础护甲标签连带开放锻造台纹饰。附魔强度仍由护甲定义控制。

回归验证见 [ArmorContentTests](../gametest/tests/ArmorContentTests.md)。
