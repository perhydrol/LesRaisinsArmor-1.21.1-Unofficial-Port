# LrArmorItem

护甲物品只保存不可变的套装默认 ID；可被数据包修改的基础属性从 `lrarmor:armor` Data Map 读取。

## 属性接口

- `getMaxDamage(ItemStack)`、`getEnchantmentValue`、`getEquipSound`、`isValidRepairItem` 查询定义，缺失时回退到注册材质或原版行为。
- `getDefaultAttributeModifiers(ItemStack)` 是原版基础属性的唯一物品侧来源；每个条目使用物品与完整属性 ID 派生的稳定 ID。配置关闭时返回空。
- 动态效果修饰符不在此类添加；由 `AttributeEffectManager` 管理。
- 耐久占位值在注册时写入；显示和实际上限由 Data Map 决定。
- `getSuitIdf()` 在有定义时返回数据包裁定值，否则返回注册时默认值。渲染器在每次取得 Provider 时比较该值，数据同步后不会继续使用旧套装。

## 客户端渲染

- `createGeoRenderer` 把 [ArmorRenderProvider](../client/renderer/ArmorRenderProvider.md) 交给 GeckoLib 的惰性 Provider 缓存；渲染器按物品复用，不按实体创建，也不跨物品共享带当前穿戴者的渲染器。
- `registerControllers` 只在 `full` 与 `static` 模式注册空闲控制器；`no_controller` 仅用于实验对照。`static` 模式保留控制器以支持资源包动画回退。
- 物品类不直接链接客户端模型类型；`createGeoRenderer` 方法只在 GeckoLib 的物理客户端分支执行。客户端类型隔离边界见 [ArmorRenderProvider](../client/renderer/ArmorRenderProvider.md)。
