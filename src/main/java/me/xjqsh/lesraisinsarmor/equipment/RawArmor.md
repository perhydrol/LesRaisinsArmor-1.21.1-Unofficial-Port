# RawArmor

装备解析的纯输入。

## 内容

- `slot`：四个类人部位之一。
- `itemId`：护甲物品注册 ID。
- `plugins`：`RawPlugin(slot, itemId)` 列表；只保留身份，不携带 ItemStack。

## 契约

- 插件槽 ID 与物品 ID 必须非空；实际合法性由 `PluginValidator` 在解析时判断。
- 列表在构造时复制，调用方修改原列表不会影响输入。
