# OreColorCache

版本化矿石颜色持久缓存。

- 位置 `run/lrarmor/cache/ore-colors-v1.json`，schema=1，algorithm 必须匹配 [OreColorAlgorithm](OreColorAlgorithm.md).VERSION。
- 条目只保存方块 ID、模型指纹、背景 ID/指纹、ARGB、置信度、原因和 sprite 摘要。
- 读取失败或版本不匹配返回空表；写入使用单线程、临时文件原子替换，失败只告警一次。
- 不保存贴图、模型、资源包对象或玩家信息。
