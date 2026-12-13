# PlayerPartVisibility

普通渲染与 Epic Fight 共用的可见性规则。

## 解析

- 只读头、胸、腿、脚四个槽位的实际物品；非 `LrArmorItem` 不贡献。
- 每个物品按当前 `getSuitIdf()` 查询 [ArmorRenderConfigManager](../resource/ArmorRenderConfigManager.md) 预编译的 4 槽位掩码，按位或合并。
- 不构造 `ResourceLocation`、集合或流；cold 模式才读取物品注册 ID 写入首次观察。
- 非人形模型不由调用方进入本路径，空装备返回 0。

## 应用与恢复

- 只隐藏当前可见且掩码要求的 `ModelPart`，返回实际改动掩码。
- `PlayerModel` 额外处理夹克、袖子、裤腿；非玩家 `HumanoidModel` 只处理七个标准部件。
- 恢复只把实际改动过的部件设回可见，不覆盖第三方在本模组之前设置的隐藏状态。
- 普通路径的隔离范围见 [LivingEntityRendererMixin](../../mixin/client/LivingEntityRendererMixin.md)；Epic Fight 路径见 [EpicFightClientCompat](../../compat/epicfight/EpicFightClientCompat.md)。
