# ProfileClientEvents

监控的客户端命令与生命周期接线。

## 命令

`/lrarprofile start frame|detail|cold <5..300>`、`status`、`stop`、`cancel`。

- 重复开始拒绝覆盖；写出期间拒绝新会话；非法时长和关闭时停止给出本地提示。
- 命令只操作客户端状态，不发包、不要求服务端安装扩展。
- 根命令冲突时修改此处与使用文档，不改监控入口。

## 生命周期

- `RenderFrameEvent.Pre/Post` 驱动帧边界。
- `ClientPlayerNetworkEvent.LoggingOut` 以 `disconnect` 结束会话。
- `ReloadListener` 在客户端资源重载后以 `resource_reload` 结束会话。

设计契约见 [RenderProfiler](RenderProfiler.md)。
