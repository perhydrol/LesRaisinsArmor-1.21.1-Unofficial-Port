# ClientEquipmentView

## 职责

HUD 与动态 Tooltip 共用的客户端只读配装视图。每 10 client tick 比较四个护甲槽的 `ItemDataComponentsPatch`，变化时读取一次 `EquipmentService.snapshot` 并解析贡献；正常渲染帧只读取已发布值。

## 契约

- 只保存 `EquipmentSnapshot`、`EffectResolver.Resolution`、`ScanAbility` 与不可变 `DataComponentPatch` 指纹，不保存可变 `ItemStack` 引用。
- 同槽同款替换、嵌套插件组件变化、冷却/耐久组件变化都会使指纹不同；装备事件可提前 `invalidate`。
- 客户端收到服务端有效开关后使用服务端 `EffectResolver.Options`；未收到时降级为本地 COMMON。
- 冷却读取走 `EffectStateService.read(player, source, snapshot)`，避免套装来源在校验时再次解析装备；仍使用 `EffectSource.stateKey`。
- 世界切换、断线、死亡/重生、数据同步由客户端生命周期清理或标脏；不向服务端写状态。
