# ClientConfig

客户端专用 NeoForge 配置，和玩法 `CommonConfig` 分离。

## 键

- `audio.gearVolumePercent` 控制本机听到的装备移动音量，整数范围 0 到 100。默认 80 延续 0.1.4.6 的音量，0 关闭装备声，100 恢复最初音量。每次播放读取，不改变脚步声或解除套装静音。

- `scan.renderMode`：`AUTO` / `FULL` / `OUTLINE_ONLY`，默认 `AUTO`。含义见 [ScanRenderMode](../client/scan/ScanRenderMode.md)。
- `abilityHud.enabled`：是否绘制主动能力 HUD，默认开启；关闭不影响按键、费用与世界高亮。
- `abilityHud.anchor`：默认位置见 [AbilityHud](../client/hud/AbilityHud.md)。旧 HOTBAR_RIGHT 随默认位置迁移，仍支持快捷栏左侧和屏幕四角。
- `abilityHud.offsetX` / `offsetY`：锚点后的 GUI 缩放坐标偏移。
- `abilityHud.scale`：0.5..2.0 的 HUD 缩放。
- `abilityHud.onlyWhenActive`：仅等待、冷却、结果或反馈时显示。

## 生命周期

- 只在物理客户端注册为 `ModConfig.Type.CLIENT`。
- 扫描渲染帧读取 `scan.renderMode`；HUD 每 tick 读取配置，布局键包含锚点、偏移、缩放和按键宽度。
- `/lrarmorhud reset` 恢复 HUD 默认值。
- 配置缺失或解析失败由 NeoForge 回退到默认值。
