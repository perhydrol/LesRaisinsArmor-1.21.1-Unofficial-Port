# PluginDefinition

`lrarmor:plugin` 的数据值。按插件物品查询，与具体护甲实例无关。

## 契约

- `behavior` 是代码支持的行为 ID；当前实现 `lrarmor:attribute`。
- `params` 是行为私有参数，键和值都有长度上限，最多 16 项。
- `compatible_slots`、`compatible_suits`、`compatible_parts` 为空表示不限制。
- `BODY` 不是合法适配部位。
- 插件物品仍在注册表中是拆卸保证的前提；移除物品注册项需要独立的存档迁移。

## 兼容性

`appliesTo` 只做静态规则判断。客户端可用同一规则展示兼容性，服务端在安装时重新裁定。未知行为不会阻塞其他插件，只记录一次警告。
