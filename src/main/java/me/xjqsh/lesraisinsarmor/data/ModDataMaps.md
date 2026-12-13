# ModDataMaps

物品注册表上的两张 Data Map 类型。

## `lrarmor:armor`

- 键：护甲物品；值：`ArmorDefinition`。
- 负责基础属性、套装归属、槽位、单件效果与插件白名单。
- 磁盘和网络使用同一 Codec，登录时由 NeoForge 同步。

## `lrarmor:plugin`

- 键：插件物品；值：`PluginDefinition`。
- 独立于具体护甲查询，安装、解析和命令共用同一份定义。

## 套装定义

套装规则不是物品 Data Map，而是 `lrarmor:suit` 同步数据包注册表，见 `ModRegistries`。这样同一套装规则只存一份，不重复写到每个部件。

## 重载

服务端 `/reload` 完成后由 `EquipmentEventHandler` 的 `OnDatapackSyncEvent` 统一刷新；不额外维护 Data Map 专用刷新路径。
