# ArmorDefinition

`lrarmor:armor` 的数据值。唯一来源是服务端物品注册表上的 Data Map，客户端通过 NeoForge 整表同步获得。

## 契约

- 键是护甲物品 ID，值是单件护甲的基础定义。
- `suit` 是套装归属；`slot` 只能是四个类人槽，`BODY` 会被构造器拒绝。
- `plugin_slots` 使用稳定槽位 ID，默认 `["main"]`，最多 4 个且不可重复。
- 属性值必须有限且非负，`max_durability` 必须为正。
- `Ingredient` 与 `SoundEvent` 使用带注册表上下文的 Codec 解码。
- 定义缺失时物品回退到注册时的基础行为；不会把值写进共享 `Item` 对象。

## 变更边界

外部数据包可以按物品 ID 覆盖、移除或恢复条目。槽位缩减后，已安装组件仍保留原插件，拆卸链路不依赖当前槽位列表。
