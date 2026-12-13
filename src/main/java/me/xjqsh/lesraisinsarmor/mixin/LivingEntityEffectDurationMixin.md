# LivingEntityEffectDurationMixin

在 `LivingEntity.addEffect` 返回新实例后交给 `EffectDurationRules`。

- 只处理新应用/替换的有限时长效果，不递归修改隐藏效果链。
- 通过 `MobEffectInstanceDurationAccessor` 原地写 duration。
- 服务端优先；客户端同步实例不会被再次缩放。
