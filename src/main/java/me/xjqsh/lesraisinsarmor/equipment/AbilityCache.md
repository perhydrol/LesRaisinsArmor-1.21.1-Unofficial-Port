# AbilityCache

按实体派生的能力缓存。

- 服务端刷新和客户端预测使用同一套纯解析规则。
- 缓存保存在实体的非持久附件 `ABILITY_CACHE` 中，以实体实例为键；内置服务端与客户端不会因实体 ID 相同而互相覆盖。
- 换装事件、死亡、离开世界和数据包重载显式清除；10 tick TTL 兜底捕获未触发事件的组件变化。
- 同一快照派生能力和[装备移动音量](GearVolume.md)，不保存 ItemStack、关卡或实体引用。
- 扫描字段由 [ScanAbility](ScanAbility.md).first 派生，与 `ScanService` 的首个贡献语义一致，不再选择最大半径。
- 非穿戴者直接移除附件。
