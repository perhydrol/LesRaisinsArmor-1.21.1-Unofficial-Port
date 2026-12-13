# PluginCommandHandler

阶段 4/5 的服务端插件操作入口，权限等级 2。

## 命令

- `/lrarmor install <armor_slot> <plugin_slot>`：把主手中的插件装入当前穿戴的护甲槽。
- `/lrarmor remove <armor_slot> <plugin_slot>`：拆卸并把快照放回背包；背包无空间时拒绝。
- `/lrarmor list <armor_slot>`：列出已安装插件。
- `/lrarmor info <armor_slot>`：输出服务端实际读到的护甲定义。
- `/lrarmor plugininfo`：输出主手物品的插件定义。
- `/lrarmor dump`：输出物品、护甲定义和插件定义计数，可在专用服务器控制台执行。

## 安全边界

客户端只提供槽位参数；物品、数量、兼容性和背包空间全部由服务端读取和校验。提交前在副本上完成验证，失败时护甲和背包保持原状。未来容器菜单应复用同一套校验与提交逻辑，而不是让客户端发送物品副本。
