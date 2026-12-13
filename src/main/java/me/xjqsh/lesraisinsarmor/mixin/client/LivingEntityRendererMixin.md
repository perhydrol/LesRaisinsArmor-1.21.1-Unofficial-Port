# LivingEntityRendererMixin

客户端单点 Mixin，只包围 `LivingEntityRenderer.render` 内的基础模型 `renderToBuffer` 调用。

## 契约

- 目标固定为 `EntityModel.renderToBuffer(PoseStack, VertexConsumer, III)V`，使用 MixinExtras `@WrapOperation`，保留原调用次数、参数与链式兼容。
- 基础模型是 `HumanoidModel` 时解析合并掩码；掩码为 0 直接原样绘制。
- 隐藏和原方法调用位于同一个 `try`，`finally` 恢复本模组实际改动的部件；原方法异常退出也不会留下隐藏状态。
- 不取消实体渲染，不改旋转、位置或姿态，不包围后面的 `RenderLayer.render`；Curios、背包、皮肤外层和 Epic Fight 附加层仍看到原始可见性。
- Epic Fight 接管渲染时本 Mixin 不执行，EF 路径使用其 `PREPARE_MODEL_TO_RENDER` 回调。
- 配置与规则见 [PlayerPartVisibility](../../client/renderer/PlayerPartVisibility.md)。
