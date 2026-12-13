# ExhaustionRules

移动饥饿消耗缩放。

- 只缩放 `ServerPlayer.checkMovementStatistics` 中 `causeFoodExhaustion` 产生的消耗。
- 食物、自然恢复和其他模组的消耗调用不经过本规则。
- 通用倍率来自 `WearerAbilities.exhaustionGeneral`；冲刺时再乘 `exhaustionSprint`。
- 读取 `AbilityCache`，不在事件路径重复解析装备。
