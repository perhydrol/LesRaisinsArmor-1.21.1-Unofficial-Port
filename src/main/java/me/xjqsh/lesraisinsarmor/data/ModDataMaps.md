# ModDataMaps

注册两张物品 Data Map：

- `lrarmor:armor` -> `ArmorDefinition`
- `lrarmor:plugin` -> `PluginDefinition`

两张表都使用同一个磁盘与网络 Codec，并以 `synced(CODEC, true)` 强制同步。客户端不支持表时不会允许连接，避免默认值被误当作服务端规则。

数据文件路径为 `data/<namespace>/data_maps/item/<map>.json`。服务端重载和客户端同步都会触发 `DataMapsUpdatedEvent`；本模组在服务端重载时刷新玩家属性贡献，客户端按需查询，不做额外定义包。
