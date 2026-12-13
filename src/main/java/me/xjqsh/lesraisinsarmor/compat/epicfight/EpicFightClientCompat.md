# EpicFightClientCompat

可选 Epic Fight 客户端适配，只在 `ModList` 报告 `epicfight` 存在且客户端初始化时加载。

## 契约

- 通过 `EpicFightClientEventHooks.Render.PREPARE_MODEL_TO_RENDER` 注册一次，资源重载不重复订阅。
- 只处理 `HumanoidMesh` 与可取得的原版实体；规则复用 [PlayerPartVisibility](../../client/renderer/PlayerPartVisibility.md)，只对需要隐藏的部位调用 `setHidden(true)`，不强制显示其他部位。
- 只接受发事件前保证 `mesh.initialize()` 的渲染路径：当前为 `PatchedLivingEntityRenderer` 及其子类，以及 `PresetRenderer`。`PCustomEntityRenderer` 既不初始化网格也不渲染护甲层，明确排除，避免共享网格跨帧残留隐藏状态。
- 已初始化路径不保留跨帧恢复状态；不修改第三方层的隐藏决定。
- 回调内的 `RuntimeException` 或 `LinkageError` 只记录一次并禁用本兼容，避免未来 Epic Fight 版本漂移导致每帧渲染崩溃。
- 不注册第二套 `GeoModelTransformer`，模型转换与纹理查询继续使用 Epic Fight 内置实现。
- 第一人称身体可见性由 Epic Fight 的 POV 设置和 FirstPersonRenderer 处理，不触发本回调；本模组不改写这些状态。
- 公共类、自动扫描订阅器和静态字段不暴露 Epic Fight 类型；无 Epic Fight 的客户端与独立服务器不会加载本类。
- 回调自身耗时记入 `ef_prepare`，不代表 Epic Fight 全渲染耗时。
