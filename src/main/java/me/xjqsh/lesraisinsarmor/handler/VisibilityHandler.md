# VisibilityHandler

把装备的可见性倍率乘到原版 `LivingVisibilityEvent` 上。

- 使用事件文档化的乘法语义，不直接授予隐身、不隐藏模型、不清除仇恨。
- 只读取 `AbilityCache` 和 `VisibilityTracker`，事件路径不解析装备。
- 普通与暴露状态使用预计算倍率；非穿戴者不介入。
