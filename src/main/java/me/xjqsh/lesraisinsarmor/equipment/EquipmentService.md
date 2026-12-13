# EquipmentService

装备效果刷新的唯一入口。登录、重生、换维度、命令提交、数据包重载和每 10 tick 检查都调用同一套解析与提交逻辑。

## 刷新顺序

1. `LivingEquipmentReader` 读取四个类人护甲槽为 `RawArmor`。
2. `EquipmentResolver` 产出 `EquipmentSnapshot`。
3. `EffectResolver` 产出贡献与问题。
4. `AttributeEffectManager` 对动态属性做差量应用。

问题记录按文本去重，避免每 10 tick 刷屏；数据包重载时清空。

## 生命周期

- 能力、已应用属性和静止计时分别保存在实体的非持久附件中，不维护跨实体静态 map。
- `clear` 逐实体移除附件；`reloadAll` 先清理每个已加载实体，再修正原版基础属性并刷新动态效果。
- `clearAll` 只清问题日志；服务器停止或客户端断开时实体实例本身会被丢弃。

## 边界

- 不处理伤害事件；伤害适配器调用 `resolve` 读取实时装备。
- 不保存玩家独立装备状态；附件只保存可重建的派生结果。
