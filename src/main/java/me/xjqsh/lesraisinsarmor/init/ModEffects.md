# ModEffects

旧版本状态效果 ID 的兼容注册。

## 现状

- `tough`、`light_leg`、`heavy_armor`、`rescue`、`rescue_cooldown` 仍注册，保证旧存档中的效果 ID 可解析。
- 所有条目都是无属性修饰符的空 `MobEffect`，新系统不会再施加它们。
- 套装属性、减伤与救援改由 `lrarmor:suit` 定义和统一效果引擎提供。

## 兼容选择

旧存档里未结束的 `rescue_cooldown` 没有可证实的装备归属，迁移后不会转入新物品；旧效果自然到期。这是有意记录在案的兼容取舍。
