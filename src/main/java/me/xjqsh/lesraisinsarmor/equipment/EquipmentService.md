# EquipmentService

装备效果刷新的唯一入口。登录、重生、换维度、命令提交、数据包重载和每 10 tick 检查都调用同一套解析与提交逻辑。

## 刷新顺序

1. `PlayerEquipmentReader` 读取四槽为 `RawArmor`。
2. `EquipmentResolver` 产出 `EquipmentSnapshot`。
3. `EffectResolver` 产出贡献与问题。
4. `AttributeEffectManager` 对动态属性做差量应用。

问题记录按文本去重，避免每 10 tick 刷屏；数据包重载时清空。

## 边界

- 不处理伤害事件；伤害适配器调用 `resolve` 读取实时装备。
- 不保存玩家独立装备状态；仅 `AttributeEffectManager` 保存可重建的已应用修饰符缓存。
- `reloadAll` 先修正原版基础属性，再刷新动态效果。
