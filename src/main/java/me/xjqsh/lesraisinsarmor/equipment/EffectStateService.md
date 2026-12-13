# EffectStateService

效果实例状态的读写层。状态归属于提供效果的实物物品。

## 归属

- 单件效果：护甲栈的 `lrarmor:effect_states`。
- 套装效果：`SuitDefinition.carrier_slot` 指定护甲栈的同一组件。
- 插件效果：已安装插件快照的 `lrarmor:effect_states`，更新时复制整个 `installed_plugins` 外层组件。

## 读取

- `read(entity, source)` 重新定位载体。
- `read(entity, source, snapshot)` 只用于只读客户端展示：套装来源复用已解析快照，避免每 tick 再次解析完整装备；服务端写入仍使用实时快照。

## 写入安全

- 写入前重新读取当前位置的实物，核对护甲物品 ID；套装额外核对套装 ID，插件额外核对槽位与插件物品 ID。
- 同一物品的多项状态始终从最新组件合并；过期快照不会覆盖新装备。
- 状态键最长 64，最多 32 项；写入时清理已过期条目。
- 冷却保存服务器游戏时间截止值，物品被卸下、交易或重启后继续按世界时间倒计时。

## 边界

- 不缓存 ItemStack。
- 不决定效果是否应触发；调用方先确认来源仍有效。
