# 配置指南 · Configuration

1. 首次启动游戏或服务器生成配置，然后退出。Start the game or server once to generate the files, then stop it.
2. 在实例的 `config` 目录下找到对应文件，修改已有分组中的值。Edit the existing section in the appropriate file under your instance’s `config` folder.
3. 保存并重启。进入世界后检查效果。Save, restart, and verify the change in a world.

## 客户端 · `lrarmor-client.toml`

只影响本机。These settings apply to the local player’s experience.

### `[audio]`

GitHub 发布的 0.1.4.6 使用固定音量。可调音量需要包含此功能的新构建。The published 0.1.4.6 JAR uses a fixed volume. Use a build with the volume control to change it.

| 键 / Key | 默认 / Default | 作用 / Effect |
| --- | --- | --- |
| `gearVolumePercent` | `80` | 整数 0 到 100。0 关闭装备声，100 恢复最初音量。Integer percentage from 0 (mute gear) to 100 (original volume). |

不改变脚步声，也不会解除愚者全套静音。Footsteps and full Joker set silence are unaffected.

### `[scan]`

| 键 / Key | 默认 / Default | 作用 / Effect |
| --- | --- | --- |
| `renderMode` | `"AUTO"` | 启用 Iris 光影时仅绘制轮廓，否则绘制纹理和轮廓。With Iris shaders active, AUTO draws outlines only. Otherwise it draws textures and outlines. Force either mode with `"OUTLINE_ONLY"`（仅轮廓）or `"FULL"`（纹理和轮廓）. |

### `[abilityHud]`

| 键 / Key | 默认 / Default | 作用 / Effect |
| --- | --- | --- |
| `enabled` | `true` | 设为 `false` 隐藏面板，扫描仍可用。Hide the HUD without disabling scans. |
| `anchor` | `"ABOVE_EXPERIENCE"` | 经验条上方，旧值 `"HOTBAR_RIGHT"` 也对应此位置。Above the experience bar, including the legacy alias. Other positions are `"HOTBAR_LEFT"`, `"TOP_LEFT"`, `"TOP_RIGHT"`, `"BOTTOM_LEFT"`, `"BOTTOM_RIGHT"`. |
| `offsetX` | `0` | 整数 −2000 到 2000，正值向右。Horizontal offset, positive moves right. |
| `offsetY` | `0` | 整数 −2000 到 2000，正值向下。Vertical offset, positive moves down. |
| `scale` | `1.0` | 面板缩放。HUD scale from 0.5 to 2.0. |
| `onlyWhenActive` | `false` | 设为 `true` 仅在等待、冷却、有结果或反馈时显示。Show only while pending, cooling down, or displaying results or feedback. |

用 `/lrarmorhud reset` 恢复面板默认值。This command resets only the HUD settings.

## 通用 · `lrarmor-common.toml` · `[general]`

单人游戏修改本机文件。多人游戏的前三项由服务器管理员设置，穿墙轮廓在客户端设置。In single-player, edit the local file. In multiplayer, edit the first three options on the server and the last on each client.

| 键 / Key | 默认 / Default | 设为 `false` 的效果 / When disabled |
| --- | --- | --- |
| `enableArmorSetEffect` | `true` | 停用套装加成，保留单件与插件效果。Disable set bonuses while retaining individual piece and plugin effects. |
| `enableArmorAttribute` | `true` | 停用护甲基础属性及单件、套装、插件的属性加成。Disable base armor attributes and attribute modifiers from pieces, sets, and plugins. |
| `enableActiveScan` | `true` | 关闭 IRS 主动矿物扫描。Disable IRS ore scans. |
| `enableScanXray` | `true` | 隐藏被方块遮挡的扫描轮廓。Hide scan outlines behind blocks. |

例如，关闭扫描后重启服务器，装备 IRS 套装按扫描键，确认不再出现新的扫描结果。To verify a server scan restriction, restart the server, equip the IRS set, and confirm the scan key produces no new results.
