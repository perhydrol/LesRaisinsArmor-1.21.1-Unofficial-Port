# InstalledPlugin

一个已安装插件的不可变快照：稳定槽位 ID + 单件物品栈。

## 契约

- 构造器复制传入 ItemStack，内部字段私有；`copyStack()` 每次返回新副本。
- 数量必须为 1；不得为空；不得包含嵌套的 `installed_plugins` 组件。
- `of` 只复制并校验，不剥离非法组件；安装失败在消耗物品前报告。
- `equals`/`hashCode` 按槽位与 `ItemStack.isSameItemSameComponents` 计算，相同内容的两个快照相等。
- `effectStates()` / `withEffectStates()` 读写该插件自己的 `lrarmor:effect_states`，冷却随插件实物转移。

## 边界

- 不包含护甲归属；槽位 ID 由所属 `InstalledPlugins` 解释。
- 不判断兼容性或效果类型。
