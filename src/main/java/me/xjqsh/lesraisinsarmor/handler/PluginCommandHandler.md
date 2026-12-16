# PluginCommandHandler

服务端插件操作与诊断命令入口，权限等级 2。只解析参数并展示 `PluginService` 的结果。

## 命令

- `/lrarmor install <armor_slot> <plugin_slot>`：把主手插件装入当前护甲的指定槽。
- `/lrarmor replace <armor_slot> <plugin_slot>`：替换已占用槽；旧插件先放回背包。
- `/lrarmor remove <armor_slot> <plugin_slot>`：拆卸并还原完整插件快照。
- `/lrarmor list <armor_slot>`：列出插件并标注当前兼容状态。
- `/lrarmor info <armor_slot>`：输出护甲定义、效果和白名单。
- `/lrarmor plugininfo`：输出主手插件定义与效果解析结果。
- `/lrarmor dump`：输出物品、护甲、插件、套装定义计数。
- `/lrarmor selftest`：只读自检组件复制、持久化、网络往返、状态组件和嵌套/上限拒绝；检查逻辑在 [RuntimeSelfCheck](RuntimeSelfCheck.md)，输出字段与返回码保持既有兼容行为，不修改玩家或存档。

## 安全边界

客户端只提供槽位参数；物品、数量、兼容性、冷却和背包空间全部由服务端读取。命令不直接修改背包或护甲，失败时两侧保持原状。
