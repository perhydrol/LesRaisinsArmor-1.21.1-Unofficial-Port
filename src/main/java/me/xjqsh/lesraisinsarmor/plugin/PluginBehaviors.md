# PluginBehaviors

插件行为的代码侧注册点。数据包只引用行为 ID 和参数，不携带可执行逻辑。

## `lrarmor:attribute`

参数：

- `attribute`：属性 ID，例如 `minecraft:generic.armor`
- `amount`：有限且有界的双精度值
- `operation`：`add_value`、`add_multiplied_base` 或 `add_multiplied_total`

输出一条带稳定 ID 的 `AttributeContribution`。未知属性、非法数值或非法操作会记录一次警告并跳过该插件，不影响其他贡献。

## 扩展

新增行为只需在该类中分派并返回贡献；安装组件和网络协议不随行为变化。
