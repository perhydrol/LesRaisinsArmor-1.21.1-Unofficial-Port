# PluginService

服务端插件安装、替换、拆卸事务。

## 不变量

- 安装前完成护甲、槽位、插件定义、白名单、嵌套与背包空间校验。
- 安装先构造完整的新护甲栈，再提交到装备槽，最后消耗主手 1 件；失败不消耗。
- 拆卸先确认背包完全接收，再向背包添加插件，最后写回不含该槽的护甲组件。
- 替换先把旧插件放回背包，再提交新插件并消耗主手。
- 插件快照由 `InstalledPlugin.of` 复制，保留名称、损耗和其他持久组件。
- 三个成功分支在写完物品后调用 [EquipmentLifecycle](../handler/EquipmentLifecycle.md).commitEquipmentChange：先清派生能力缓存，再同步刷新属性，因此命令返回后立刻读取就是新装备；静止计时仍由后续换装通知重置一次。失败分支在写入前返回，不改动装备、背包或派生状态。
- 方法参数为 `Player`，仍只服务端调用；命令传入 `ServerPlayer`，GameTest 使用 mock `Player`。
- 客户端玩家调用安装、替换、拆卸直接返回失败，不修改客户端背包或装备。

## 边界

- 命令只解析参数并展示结果。
- 不提供客户端物品副本输入；调用方必须传服务器玩家。
- 失败时背包与护甲保持原状。
- 回归用例见 [EquipmentCommitTests](../../../../../../main/java/me/xjqsh/lesraisinsarmor/gametest/tests/EquipmentCommitTests.md)。
