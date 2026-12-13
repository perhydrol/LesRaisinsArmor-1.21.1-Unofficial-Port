# EquipmentDefinitions

装备解析使用的只读定义与标签查询接口。

## 为什么存在

把“如何从注册表读取定义”与“如何解析装备”分开。生产实现读取 Data Map 与 `lrarmor:suit` 注册表；单元测试使用内存映射，不启动 Minecraft。

## 方法

- `armor(itemId)` / `plugin(itemId)`：按物品 ID 读取同步 Data Map。
- `suit(suitId)`：读取同步数据包注册表；缺失返回 `null`。
- `isItemInTag(itemId, tag)`：供护甲插件白名单使用，读取当前标签状态。

## 边界

- 不修改注册表、不缓存玩家数据。
- 不在接口中暴露 `ItemStack`，避免解析层依赖可变对象。
