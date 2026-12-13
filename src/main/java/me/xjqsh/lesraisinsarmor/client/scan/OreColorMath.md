# OreColorMath

纯颜色数学，无客户端依赖。

- `abgrToArgb` 处理 NativeImage 的 ABGR 字节序；`toOklab`/`fromOklab` 在 OKLab 与 sRGB 间转换。
- `distanceSquared` 用于背景与聚类比较；`displayColor` 对代表色做亮度下限和色度增强。
- `withAlpha`、`lerp`、`alpha/red/green/blue` 提供无副作用的打包操作。
- 所有函数可单元测试，不读游戏状态。
