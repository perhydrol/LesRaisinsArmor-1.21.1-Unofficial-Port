# ResolvedEffect

校验后的类型化效果值。每种类型拥有自己的聚合与执行语义。

## 类型

- `Attribute`：属性 ID、数值与运算；由 `AttributeEffectManager` 为每个来源建立独立修饰符。
- `DamageReduction`：比例与可选伤害类型/标签过滤；同一伤害阶段按稳定来源顺序依次作用于未吸收部分。
- `Rescue`：生命阈值、冷却、再生时长与等级；资格在同一次伤害开始时统一判定。

## 边界

- 不保存 ItemStack、玩家或世界引用。
- 不直接接收 `DamageContainer` 或可变事件。
- `DamageFilter` 同时设置精确类型和标签会被构造器拒绝。
