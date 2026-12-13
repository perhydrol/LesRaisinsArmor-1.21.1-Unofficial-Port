# WearerAbilities

单个穿戴者的派生能力快照，无副作用。

- 包含脚步静音模式、普通/无套装可见性倍率、静止可见性、暴露状态、扫描效果、饥饿倍率。
- `visibilityNormal`/`visibilityStillNormal` 包含套装潜行隐匿；`visibilityWithoutSuit`/`visibilityStillWithoutSuit` 只保留单件与插件贡献。
- 只有潜行且未暴露时使用套装隐匿；站立或暴露时自动退回无套装倍率。
- `NONE` 表示无装备贡献；缓存只保存本记录，不保存物品或实体。
