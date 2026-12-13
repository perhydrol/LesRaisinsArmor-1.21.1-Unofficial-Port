# OreScanRenderer

世界空间扫描渲染器，订阅 `RenderLevelStageEvent.Stage.AFTER_LEVEL`。

## 时序依据

- NeoForge 1.21.1 在 `GameRenderer.renderLevel` 调用 `LevelRenderer.renderLevel` 返回之后派发 `AFTER_LEVEL`。
- Iris 在 `LevelRenderer.renderLevel` 的 RETURN 注入中执行 `finalizeLevelRendering`（最终合成），并在 `GameRenderer.renderLevel` 的 TAIL 才做颜色空间处理。
- 因此 `AFTER_LEVEL` 是“光影最终合成之后、手部和 GUI 之前”的已核实阶段。渲染不依赖猜测的事件阶段。
- `AFTER_LEVEL` 时原版世界 model-view 已弹出；渲染器从事件取得相机旋转，压栈后恢复。

## 批次与缓冲

- 每种 RenderType 使用独立 `ByteBufferBuilder`，通过私有 `MultiBufferSource.immediateWithBuffers` 提交。
- 只结束自己的批次，从不调用公共 `renderBuffers().bufferSource()` 的 `endBatch`。
- 直接缓冲是持久、有界的；容量由 512 块上限约束，不保留 GPU 对象。

## 光影与阴影

- 阴影阶段入口立即返回并记录 `scan_shadow_skips`，不提交任何扫描几何。
- 常规护甲和玩家模型不在本渲染器内，继续由 Iris 阴影阶段正常绘制并投射阴影。
- `ScanRenderMode.AUTO` 在光影下只提交轮廓；`FULL` 在最终合成后提交原版全亮纹理表面。
- 穿墙层绘制完整方块轮廓，可见层再绘制深度测试的暴露边；线条 normal 使用边轴，避免线段加宽方向随朝向变化。
- 每帧对受限结果位置计算方块状态指纹，矿物被挖掉或替换后立即重建几何，不保留已消失的矿石轮廓。

## 性能

- `SCAN_GEOMETRY_BUILD` 只在新会话或资源变化后计时。
- `SCAN_RENDER_SUBMIT` 只覆盖主画面提交；阴影跳过不进入该探针。
- 通过 [RenderProfiler](../profile/RenderProfiler.md) 记录主画面/阴影跳过、表面/轮廓提交，避免重复统计。
