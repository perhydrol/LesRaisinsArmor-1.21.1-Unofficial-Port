# PluginDefinition

`lrarmor:plugin` 的数据值，描述一种实体插件物品的行为与兼容范围。

## 契约

- `behavior` 是已注册的 Java 效果类型 ID，例如 `lrarmor:attribute`；不能指定 Java 类名。
- `params` 保持旧字符串映射，最多 16 项；由 `EffectTypes` 统一解析并缓存。
- `compatible_slots`、`compatible_suits`、`compatible_parts` 为空表示不限制；套装 ID 支持裸名与完整命名空间。
- 插件最终是否可安装还取决于护甲槽位、护甲白名单和容量，规则取交集。
- `effect()` 把旧字段转换为统一的 `EffectSpec`，使插件、单件和套装共用同一套效果解析。

## 边界

- 不保存任何安装实例状态；状态在插件物品栈的组件中。
- 定义缺失或参数非法时插件仍保留在护甲中，但暂停贡献并允许拆卸。
