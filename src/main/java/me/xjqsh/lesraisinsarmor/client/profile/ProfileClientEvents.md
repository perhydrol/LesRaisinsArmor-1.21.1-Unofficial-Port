# ProfileClientEvents

监控的客户端命令与生命周期接线。

## 命令

`/lrarprofile start frame|detail|cold <5..300>`、`status`、`stop`、`cancel`。

- 重复开始拒绝覆盖；写出期间拒绝新会话；非法时长和关闭时停止给出本地提示。
- 命令只操作客户端状态，不发包、不要求服务端安装扩展。
- 根命令冲突时修改此处与使用文档，不改监控入口。

## 生命周期

- `RenderFrameEvent.Pre/Post` 驱动帧边界。
- `ClientPlayerNetworkEvent.LoggingIn` 在本进程首次登录时自动开始一次 120 秒 `detail` 会话；同一进程再次登录不会重复开始。
- 自动会话受 `-Dlrarmor.profile.auto=false` 控制。未设置该属性时默认开启；属性只影响自动开始，手动命令不受影响。
- 自动开始发生在进入世界阶段，10 秒预热可能覆盖部分加载过程。需要干净的游戏内基线时，用 `/lrarprofile cancel` 丢弃自动会话后再手动开始。
- `ClientPlayerNetworkEvent.LoggingOut` 以 `disconnect` 结束会话。
- `ReloadListener` 在客户端资源重载后以 `resource_reload` 结束会话。

报告写入 `<gameDir>/lrarmor-profiles/<timestamp>-<mode>-<suffix>/summary.json` 与同目录 `frames.csv`。设计契约见 [RenderProfiler](RenderProfiler.md)。
