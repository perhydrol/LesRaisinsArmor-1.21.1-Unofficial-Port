# ModDataComponents

本模组注册的数据组件。

## `lrarmor:installed_plugins`

- 值：`InstalledPlugins`，稳定槽位到插件快照的不可变映射。
- 持久化与网络同步分离 Codec；写入统一走 `PluginAccess`。

## `lrarmor:effect_states`

- 值：`EffectStates`，物品所属效果的冷却截止时间等有界状态。
- 持久化与网络同步；由 `EffectStateService` 在来源确认后写入。
- 不保存玩家独立状态，不保存护甲归属。

## 边界

- 组件值不可变；更新时替换整个值。
- 插件安装组件内部包含插件物品栈，因此禁止递归嵌套。
