# ArmorAnimationState

客户端资源重载监听器，用于判断共享护甲动画文件是否只包含静态元数据。

## 契约

- 读取当前资源栈中的 `lrarmor:animations/item/armor/default.animation.json`，不依赖 GeckoLib 的内部缓存，因此重载顺序不影响判定。
- 只要任一动画包含非空 `bones`、`particles`、`sound_effects` 或 `timeline`，静态资格为 false。
- 文件缺失、JSON 非法或结构未知时返回 false，`static` 模式自动走完整动画路径。
- 纯判定入口 `inspectAnimations(JsonObject)` 与资源读取分离，单元测试覆盖空元数据、`bones`、`particles`、`sound_effects`、`timeline` 和畸形结构。
- 仅在 `static` 模式生效；模式选择见 [ArmorRenderMode](ArmorRenderMode.md)。
