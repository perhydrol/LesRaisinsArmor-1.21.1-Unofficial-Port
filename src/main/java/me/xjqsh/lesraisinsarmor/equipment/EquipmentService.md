# EquipmentService

装备效果刷新的唯一入口。登录、重生、换维度、命令提交、数据包重载和每 10 tick 检查都调用同一套解析与提交逻辑。

## 刷新顺序

1. `LivingEquipmentReader` 读取四个类人护甲槽为 `RawArmor`。
2. `EquipmentResolver` 产出 `EquipmentSnapshot`。
3. `EffectResolver` 产出贡献与问题。
4. `AttributeEffectManager` 对动态属性做差量应用。

问题记录按文本去重，避免每 10 tick 刷屏；数据包重载时清空。

## 提交与失效

- `commitEquipmentChange` 是本 Mod 主动写入装备后的入口：先清 `AbilityCache`，再同步 `refresh` 应用属性差量；不改动 `VisibilityTracker`，避免在后续换装事件之外新增第二次静止计时重置。
- `refresh` 保持周期刷新语义，不做额外清理。
- `invalidateDerived`（清 `AbilityCache` 与 `VisibilityTracker`）被 `EquipmentEventHandler` 的死亡与装备变化通知以及规则切换复用；换装事件到达时由 `VisibilityTracker.tick` 在同一 tick 后重新定锚。
- `refreshAfterRuleChange` 只针对 COMMON 效果开关变化：对所有穿戴者失效派生状态并按新规则差量刷新属性；仅当护甲属性开关变化时对穿戴者执行 `BaseAttributeSync.repair` 修复已穿戴护甲的基础属性，不清问题日志、不清理效果类型缓存，不等同于数据包重载。

## 生命周期

- 能力、已应用属性和静止计时分别保存在实体的非持久附件中，不维护跨实体静态 map。
- `clear` 与 `reloadAll` 共用同一份运行时清理清单；`reloadAll` 先清理每个已加载实体，再修正原版基础属性并刷新动态效果。
- `clearAll` 只清问题日志；服务器停止或客户端断开时实体实例本身会被丢弃。

## 边界

- 不处理伤害事件；伤害适配器调用 `resolve` 读取实时装备。
- 不保存玩家独立装备状态；附件只保存可重建的派生结果。
