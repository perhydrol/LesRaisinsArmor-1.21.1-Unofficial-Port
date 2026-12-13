# MobEffectInstanceDurationAccessor

`MobEffectInstance.duration` 的最小访问器。

- 只暴露读/写 duration，不修改效果字段结构。
- 仅由 `EffectDurationRules` 使用；避免复制实例导致来源、粒子和隐藏效果丢失。
