# EffectSpec

数据包中的一条效果配置：效果类型、定义内稳定键与字符串参数。

## 契约

- `type` 必须指向 `EffectTypes` 注册的代码行为，不能写 Java 类名。
- `id` 缺省为类型路径；键只允许 `[a-z0-9_]{1,32}`，同一护甲/套装内不可重复。
- 参数最多 16 个，键最长 32，值最长 128；构造时复制为不可变有序 Map。
- 插件仍用旧的 `behavior` + `params` 字段，由 `PluginDefinition.effect()` 转成本类型。

## 边界

- 只负责结构校验，不解析参数语义。
- `EffectTypes` 缓存解码结果；数据包重载时由 `EquipmentService` 清空缓存。
