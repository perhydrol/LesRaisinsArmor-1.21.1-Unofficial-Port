# PlayerModelPart

`armor_display` 中稳定 JSON 名称与编译掩码位。

- `jsonName()` 是资源包契约；`ordinal` 只用于内部位运算，不是文件格式。
- `byName` 对未知名称返回 null，由 [ArmorRenderConfigManager](../ArmorRenderConfigManager.md) 记录具体文件与槽位。
- `CLOAK` 保留以兼容旧 JSON；原版玩家模型没有对应 `ModelPart`，当前渲染路径忽略该位。
