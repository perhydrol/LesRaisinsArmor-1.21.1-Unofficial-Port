# LrArmorItem

护甲物品本身只保存不可变的套装默认 ID 和套装效果引用；所有可被数据包修改的基础属性都从 `lrarmor:armor` Data Map 读取。

## 属性接口

- `getMaxDamage(ItemStack)`、`getEnchantmentValue(ItemStack)`、`getEquipSound()`、`isValidRepairItem` 查询定义，缺失时回退到注册材质或原版行为。
- `getDefaultAttributeModifiers(ItemStack)` 按数据定义构建 `ItemAttributeModifiers`，每个条目使用物品派生的稳定 ID；配置关闭时返回空。
- 耐久占位值在注册时写入，使物品可损耗；显示和实际上限由 Data Map 决定。
- `getSuitIdf()` 在有定义时返回数据包裁定值，否则返回注册时默认值。

## 客户端

- 物品类不直接链接客户端类型：Tooltip 通过 `FMLEnvironment.dist` 分支进入 `ArmorTooltip`。
- 渲染扩展在 `ClientSetupHandler` 中通过 `RegisterClientExtensionsEvent` 注册，渲染器按物品惰性创建。

## 禁止

不得把定义、槽位或插件实例写回共享 `Item` 对象；不得缓存包含其他模组动态修正的属性结果。
