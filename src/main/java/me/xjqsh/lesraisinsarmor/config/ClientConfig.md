# ClientConfig

客户端专用 NeoForge 配置，和玩法 `CommonConfig` 分离。

## 键

- `scan.renderMode`：`AUTO` / `FULL` / `OUTLINE_ONLY`，默认 `AUTO`。含义见 [ScanRenderMode](../client/scan/ScanRenderMode.md)。

## 生命周期

- 只在物理客户端注册为 `ModConfig.Type.CLIENT`。
- 读取发生在扫描渲染帧内；值变化不触发颜色提取或扫描结果重建。
- 配置缺失或解析失败由 NeoForge 回退到默认值。
