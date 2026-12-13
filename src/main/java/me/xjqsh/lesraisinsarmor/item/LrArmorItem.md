# LrArmorItem

护甲物品只保存不可变的套装默认 ID；可被数据包修改的基础属性从 `lrarmor:armor` Data Map 读取。

## 属性接口

- `getMaxDamage(ItemStack)`、`getEnchantmentValue(ItemStack)`、`getEquipSound()`、`isValidRepairItem` 查询定义，缺失时回退到注册材质或原版行为。
- `getDefaultAttributeModifiers(ItemStack)` 是原版基础属性（护甲、韧性、击退抗性）的唯一物品侧来源；每个条目使用物品与完整属性 ID 派生的稳定 ID。配置关闭时返回空。
- 动态效果修饰符不在此类添加；由 `AttributeEffectManager` 管理。
- 耐久占位值在注册时写入；显示和实际上限由 Data Map 决定。
- `getSuitIdf()` 在有定义时返回数据包裁定值，否则返回注册时默认值。

## 客户端

- 物品类不直接链接客户端类型：Tooltip 通过 `FMLEnvironment.dist` 分支进入 `ArmorTooltip`。
- 渲染扩展在 `ClientSetupHandler` 中通过 `RegisterClientExtensionsEvent` 注册。

## 禁止

不得把定义、槽位或插件实例写回共享 `Item` 对象；不得在此类重新引入套装计数或效果施加逻辑。
