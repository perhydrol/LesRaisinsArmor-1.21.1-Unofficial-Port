# InstalledPlugins

护甲栈上的 `lrarmor:installed_plugins` 组件，保存稳定槽位 ID 到单件插件物品快照的映射。

## 契约

- 值按不可变快照管理；每次更新替换整个组件值。
- 单个护甲最多 8 条，槽位 ID 为 `[a-z0-9_]{1,32}`，不可重复。
- 快照必须是数量为 1 的非空物品，且不得再包含 `installed_plugins`，禁止递归嵌套。
- 持久化 Codec 使用 `ItemStack.CODEC`；网络 Codec 使用 `ItemStack.STREAM_CODEC`，两者都经过构造器校验。
- 安装时由 `InstalledPlugin.of` 复制并剥离嵌套组件；拆卸直接还原快照中的名称、损耗和自定义组件。

## 失败模式

非法快照在数据解码时拒绝，不写入半成品。插件物品从注册表移除后，组件仍可读取，但贡献暂停，拆卸依赖物品仍存在这一前提。
