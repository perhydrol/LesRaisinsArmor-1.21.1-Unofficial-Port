# PluginAccess

`lrarmor:installed_plugins` 组件的唯一读写封装。

## 契约

- `read` 在缺失组件时返回 `InstalledPlugins.EMPTY`。
- `withPlugins` 复制护甲栈后替换整个组件值；空列表移除组件。
- 内部不暴露可变 ItemStack；调用方拿到的是新栈。

## 边界

- 不校验槽位、兼容性或物品数量；这些由 `PluginValidator` 与 `PluginService` 负责。
