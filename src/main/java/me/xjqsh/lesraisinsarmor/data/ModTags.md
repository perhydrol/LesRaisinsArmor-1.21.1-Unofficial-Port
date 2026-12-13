# ModTags

本模组拥有或使用的标签身份。

- `lrarmor:equipment_wearers`：允许装备被动效果的实体类型（玩家与可选女仆）。
- `lrarmor:bullets`：子弹伤害类型；嵌套 TaCZ 标签为可选。
- `lrarmor:contact`、`lrarmor:magic`：伤害分类扩展点。
- `lrarmor:ore_scan_blacklist`：主动扫描额外排除的方块。
- `c:ores`、`c:ore_bearing_ground/*`：使用 NeoForge 通用标签，数据包可扩展。

标签可重载；装备入口每次刷新重新读取，移除实体类型后下一次检查即失效。
