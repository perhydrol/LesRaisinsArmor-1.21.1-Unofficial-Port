# ArmorDataProvider

DataGen 生成器。读取 `src/main/legacy/armor_data/*.json`，按实际注册的 `LrArmorItem` 展开为 `data/lrarmor/data_maps/item/armor.json`。

## 校验

- 每个已注册护甲必须能找到套装文件和对应部位，否则生成失败并列出全部错误。
- 只生成实际注册的物品；`joker_armed` 的护腿和靴子属于旧数据多余项，生成时警告并跳过。
- 校验装备音效和修复原料的物品 ID。
- 旧数据中的 `minecraft:iron` 明确改写为 `minecraft:iron_ingot`，并逐个记录警告；这是旧数据修复，不是运行时容错。
- 旧部件可选 `pluginSlots`、`effects` 与 `pluginWhitelist`；未提供时保持 `["main"]`、无单件效果、无白名单。
- 每个部件根据 `BulletAllocation` 追加自己的子弹减伤份额；旧数据已声明 `bullet` 效果时不重复追加。

## 输入位置

DataGen 运行目录是 `run-data`，因此 Gradle 通过 `lrarmor.legacyArmorDir` 传入绝对路径。产物不手工修改。
