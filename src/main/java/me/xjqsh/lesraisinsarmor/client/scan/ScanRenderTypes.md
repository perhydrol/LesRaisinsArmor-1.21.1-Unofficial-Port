# ScanRenderTypes

扫描专用 RenderType。三种类型都输出到主 framebuffer，且不使用公共 `RenderType.translucent()` / `RenderType.lines()` 的缓冲。

## 类型

- `SURFACES`：`DefaultVertexFormat.BLOCK`、QUADS、`RENDERTYPE_TRANSLUCENT_SHADER`、方块图集 mipmap、半透明混合、`LEQUAL` 深度测试、`VIEW_OFFSET_Z_LAYERING`、`COLOR_WRITE`、`MAIN_TARGET`、无剔除、lightmap。用于最终合成后的全亮纹理表面。
- `VISIBLE_LINES`：`POSITION_COLOR_NORMAL`、LINES、线宽默认值、`LEQUAL` 深度测试、`COLOR_WRITE`、`MAIN_TARGET`。只测试世界深度，不写深度，避免影响后续手部或 GUI。
- `XRAY_LINES`：同线条格式，`NO_DEPTH_TEST`、`COLOR_WRITE`、`MAIN_TARGET`。穿墙轮廓的深度、颜色写入和输出目标都在此显式声明。

## Iris 行为

- Iris 仅在 `isRenderingWorld && isMainBound` 时替换 `RENDERTYPE_LINES_SHADER`。扫描在最终合成后提交，此时 `isRenderingWorld=false`，因此使用原版线条 shader；阴影阶段在入口已跳过。
- 不依赖 Iris 内部 RenderType 包装，也不主动结束其他模组的公共批次。
- 若未来 Iris 改变替换时机，线条仍写入主目标且不写深度，轮廓功能可独立退化。
