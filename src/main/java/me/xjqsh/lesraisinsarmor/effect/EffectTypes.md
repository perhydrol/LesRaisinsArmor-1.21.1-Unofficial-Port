# EffectTypes

代码侧效果类型表与参数解码入口。数据包只能引用已注册类型。

## 已注册类型

| ID | 输出 |
| --- | --- |
| `lrarmor:attribute` | `ResolvedEffect.Attribute`，参数 `attribute`、`amount`、`operation` |
| `lrarmor:damage_reduction` | `ResolvedEffect.DamageReduction`，参数 `ratio`，可选 `damage_type` / `damage_type_tag` |
| `lrarmor:rescue` | `ResolvedEffect.Rescue`，参数 `threshold`、`cooldown_ticks`、`regeneration_duration`、`regeneration_amplifier` |

## 错误处理

- 未知类型、未知属性、非法数值或非法运算返回 `DataResult.error`，调用方只记录问题并跳过该贡献。
- 数值必须有限并受上限约束；减伤比例限定 `[0,1]`。
- 参数保持旧的字符串形式；数值和枚举转换集中在此类，避免每次刷新重复解析：`EffectSpec` 的解析结果带界缓存。
- 缺省开关只在此处解释（如 `step_silence.sneak_only`、`exposure.on_attack/on_hurt`），目录身份通过 [EffectIdentity](EffectIdentity.md) 读取类型化结果；效果列表去重并按 ID 排序，属性运算、标签前缀和伤害分类共用同一套规范化。

## 扩展

新增一种 Java 效果时在此注册一个解码函数，并在执行侧处理对应 `ResolvedEffect` 类型。数据包与安装组件无需改动。
