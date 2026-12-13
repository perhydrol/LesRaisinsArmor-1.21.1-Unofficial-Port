# MinecraftEquipmentDefinitions

`EquipmentDefinitions` 的服务端/客户端实现，读取物品 Data Map 与 `lrarmor:suit` 注册表。

## 规则

- 物品定义通过 `Holder<Item>.getData` 读取，客户端使用框架同步后的同一份数据。
- 套装注册表不存在时（过早查询或未同步）返回 `null`，不抛异常。
- 标签查询使用物品 Holder 当前标签，数据包重载后自动反映新结果。

## 边界

- 不缓存定义；Data Map 与注册表本身由框架缓存。
- 不读取玩家、世界时间或运行时状态。
