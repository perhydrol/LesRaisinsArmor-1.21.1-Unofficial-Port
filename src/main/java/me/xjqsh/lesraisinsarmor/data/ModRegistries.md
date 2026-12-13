# ModRegistries

注册本模组的同步数据包注册表。

## `lrarmor:suit`

- 文件路径：`data/<pack>/lrarmor/suit/<suit>.json`。
- 使用磁盘与网络共用 `SuitDefinition.CODEC`，客户端能读取与服务器相同的套装定义。
- 注册键 `lrarmor:suit` 是唯一来源；旧 `armor` Data Map 中的 `suit` 字段只负责把物品归入该键。

## 边界

- 不在这里读取文件或缓存定义。
- 运行时查询统一走 `EquipmentDefinitions.suit`；缺失注册表时返回空而不是抛出。
