# EquipmentCommitTests

[PluginService](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/plugin/PluginService.md) 提交路径的 GameTest 回归。测试期间向运行时插件数据表临时注入可见性插件定义，并在 `finally` 中恢复原值，不写入持久内容或存档。

- 安装、替换、拆卸成功后立即读取 `AbilityCache`，断言派生能力已经切换，而不是等待装备事件或 TTL。
- 失败路径断言主手数量、护甲栈、属性、静态冷却和静止计时都不变。
- 后续装备事件与周期刷新不改变当前能力，也不重复添加属性修饰；提交本身不重置静止计时，随后的装备事件只重新定锚一次。
- 非 wearer 实体（僵尸）穿着本模组护甲时，护甲属性开关往返也会修复其基础护甲属性。
