# VisibilityTracker

静止可见性计时器。

- 只跟踪当前拥有静止可见性规则的穿戴者。
- 水平移动、姿态变化、跳跃、传送或失去能力会重置计时。
- 计时状态使用基础层的 [Stillness](../effect/Stillness.md) 记录，保存在实体的非持久附件 `VISIBILITY_STATE` 中，以实体实例为键，不持有物品或关卡引用。
- 服务端 tick 更新，供 `LivingVisibilityEvent` 读取。
