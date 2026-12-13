# OreColorExtractor

客户端贴图采样器。把图集像素和指纹复制成纯数组，交给后台聚类。

## 采样契约

- `TextureAtlasSprite.getPixelRGBA(frameIndex, x, y)` 的 1.21.1 参数顺序是帧、x、y；本类显式按该顺序调用，动画帧不会与坐标混淆。
- 采样网格按 `TARGET_SAMPLES=1024` 自适应步长；最多取 4 帧。
- `abgrToArgb` 处理 NativeImage 的 ABGR 顺序；透明像素保留给算法过滤。
- 指纹覆盖尺寸、帧数和 16×16 网格内容；资源包只改变 shader 不影响指纹。

## 背景库

- 从 `c:ore_bearing_ground/*` 标签、原版常见宿主方块和方块 ID 前缀构建。
- 宿主映射按 `deepslate_`、`nether_`、`end_`、`tuff_`、`blackstone_`、`basalt_` 等前缀；古代残骸没有宿主背景。
- 背景网格为 32×32 upsample；阈值使用非零相邻距离的上四分位，避免重复格点把阈值压到最小值。
- 背景候选只保存方块 ID、sprite 名、内容指纹和网格，不保留贴图对象。

## 线程

`prepare` 只在客户端线程执行；返回值可安全地跨线程交给聚类任务。
