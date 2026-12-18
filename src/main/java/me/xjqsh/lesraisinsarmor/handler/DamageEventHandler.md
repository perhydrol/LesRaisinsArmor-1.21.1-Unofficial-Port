# DamageEventHandler

NeoForge 伤害事件接口，也是唯一直接读取伤害事件数值与写回伤害值的地方。

## 阶段

- `LivingDamageEvent.Pre`（`NORMAL`）：读取已过原版护甲/附魔/药水减免、尚未扣除吸收的伤害；调用 `DamageEffectEngine.reduce`，结果有变化时最多写回一次 `setNewDamage`。
- `LivingDamageEvent.Post`（`NORMAL`）：在真实生命损失之后处理。受害者的救援与受伤暴露只在其仍存活时执行；攻击者的攻击暴露不依赖受害者存活，因此击杀也能触发启用了 `on_attack` 的暴露效果。
- 攻击者通过弹射物 owner 优先解析，避免女仆射出的箭被记到错误实体。

## 约束

- 不把事件或伤害容器传给效果实现。
- 不在多次事件之间保存容器。
- 不把“受害者死亡”当成“没有造成伤害”；有效伤害仍会更新攻击者暴露状态。
