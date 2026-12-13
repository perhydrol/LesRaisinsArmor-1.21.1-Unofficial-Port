# WearerTags

装备派生的玩法效果的实体类型门。

- 只有 `lrarmor:equipment_wearers` 中的 `LivingEntity` 才应用本模组的被动效果。
- 原版护甲属性仍走普通装备路径，不受该标签影响。
- 标签可重载；每次检查重新读取实体类型标签。
