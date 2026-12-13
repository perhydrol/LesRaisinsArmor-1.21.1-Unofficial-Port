# OreColorEntry

矿石颜色缓存条目与 sprite 摘要的纯记录。

- `blockId`、`modelHash`、`sprites`、`backgroundId`、`backgroundHash`、`argb`、`confidence`、`reason`。
- `SpriteDigest` 记录 sprite 名、宽高、帧数和内容哈希；不持有 sprite。
- 只用于 [OreColorCache](OreColorCache.md) 与 [OreColorService](OreColorService.md) 的指纹比较。
