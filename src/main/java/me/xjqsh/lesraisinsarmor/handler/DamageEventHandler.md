# DamageEventHandler

NeoForge 伤害事件接口，也是唯一直接读取 `DamageContainer` 数值与写回伤害值的地方。

## 阶段

- `LivingIncomingDamageEvent`（`LOWEST`）：捕获伤害、当前生命与最大生命；解析装备并一次性计算全部救援候选。之后检查各来源冷却并逐项写入冷却，再把本次成功触发的来源合并为一次再生效果。合并规则为最长持续时间、最高等级加上额外来源数，避免依赖原版同类效果合并。保留原实现“格挡前仍可能达到阈值”的语义。
- `LivingDamageEvent.Pre`（`NORMAL`）：读取已过原版护甲/附魔/药水减免、尚未扣除吸收的伤害；调用 `DamageEffectEngine.reduce`，结果有变化时最多写回一次 `setNewDamage`。
- 未订阅 `Post`：当前没有需要在结算后修改伤害或扣血后触发的效果，避免空监听器。

## 约束

- 不把事件或 `DamageContainer` 传给效果实现。
- 不使用 `addReductionModifier` 修改原版减免量；现有重甲效果按计划在 Pre 处理吸收后的剩余伤害。
- 不在多次事件之间保存容器。
