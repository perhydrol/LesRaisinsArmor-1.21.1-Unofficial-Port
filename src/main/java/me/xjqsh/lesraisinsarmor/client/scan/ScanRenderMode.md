# ScanRenderMode

客户端扫描显示策略，来自 `ClientConfig` 的 `scan.renderMode`。

## 取值

- `AUTO`（默认）：Iris 光影启用时只画彩色轮廓；无光影时画纹理表面和轮廓。
- `FULL`：始终请求纹理表面，同时保留轮廓。光影下表面在 Iris 最终合成之后用原版半透明 shader 绘制，因此不受光影包自发光后处理控制。
- `OUTLINE_ONLY`：只画彩色轮廓，包括穿墙轮廓。

## 选择规则

`effective(requested, shaderPackInUse)` 是纯函数：`AUTO` 在 `shaderPackInUse=true` 时退化为 `OUTLINE_ONLY`，其余情况按请求值执行。光影热切换只改变下一次调用的结果，不修改矿石颜色缓存或扫描结果。

## 边界

- 表面请求不等于光影包意义上的自发光；`FULL` 的契约是“最终合成后的原版全亮纹理”。
- 轮廓始终提交，保证光影下扫描仍然可辨识。
