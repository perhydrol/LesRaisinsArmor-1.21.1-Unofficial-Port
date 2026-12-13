# InstalledPlugins

护甲栈上的 `lrarmor:installed_plugins` 组件，保存稳定槽位 ID 到单件插件物品快照的映射。

## 契约

- 值按不可变快照管理；每次更新替换整个组件值。
- 单个护甲最多 8 条，槽位 ID 为 `[a-z0-9_]{1,32}`，不可重复。
- 快照必须是数量为 1 的非空物品，且不得再包含 `installed_plugins`，禁止递归嵌套。
- `InstalledPlugin` 内部保存私有 ItemStack，`copyStack()` 返回副本；相等性按槽位与物品内容比较，不按对象身份。
- `with` 只接受空槽；`withReplaced` 是显式替换入口，调用方必须先把旧插件还给玩家。
- 持久化 Codec 使用 `ItemStack.CODEC`；网络 Codec 使用 `ItemStack.STREAM_CODEC`，两者都经过构造器校验。
- 安装时由 `InstalledPlugin.of` 复制完整快照；嵌套组件直接拒绝，不静默剥离。拆卸还原名称、损耗、冷却和其他自定义组件。

## 失败模式

非法快照在构造时拒绝，不写入半成品。插件物品从注册表移除后，组件仍可读取，但贡献暂停，拆卸依赖物品仍存在这一前提。
