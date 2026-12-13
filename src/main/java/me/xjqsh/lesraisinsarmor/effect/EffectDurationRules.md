# EffectDurationRules

有限时长状态效果的一次性时长缩放。

- 仅在服务端、穿戴者、非无限、正时长时处理。
- 通过 `MobEffectInstanceDurationAccessor` 原地修改 duration，保留 amplifier、来源、粒子、图标、治愈和隐藏效果链。
- 用有界身份集合防止同一实例重复喂入导致倍率叠加；不按 `equals/hashCode` 记录，因为 duration 是可变哈希字段。
- 集合达到 4096 个实例后整体清空，避免长期持有旧状态实例。
- 与具体效果类型无关；倍率来自 `WearerAbilities.effectDuration` 的解析结果。
