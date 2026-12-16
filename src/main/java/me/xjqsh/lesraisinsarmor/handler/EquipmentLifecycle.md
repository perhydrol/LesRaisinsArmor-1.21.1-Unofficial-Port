# EquipmentLifecycle

装备派生状态的运行时生命周期协调者。位于事件/适配层，组合属性清理、能力缓存清理和静止跟踪清理，低层只保留各自的原语。

## 入口

- `commitEquipmentChange`：本 Mod 主动提交装备后清 `AbilityCache` 再 `EquipmentService.refresh`；不动 `VisibilityTracker`，由后续换装通知重置一次静止计时。
- `invalidateDerived`：换装/死亡通知与规则切换共用，清 `AbilityCache` 与 `VisibilityTracker`。
- `clear`：清动态属性、能力缓存与静止状态，用于退出、`Clone`、离开世界。
- `reloadAll`：数据包重载/`/reload` 路径，清问题日志与效果类型缓存，逐实体清理运行时状态，再对穿戴者执行基础属性修复并刷新。
- `refreshAfterRuleChange`：COMMON 效果开关变化路径，只处理穿戴者；仅护甲属性开关变化时执行基础属性修复，不做数据包重载的日志/类型缓存清理。
- `clearAll`：服务器停止时委托 `EquipmentService.clearAll` 清问题日志。

## 依赖方向

本类依赖 `runtime` 规则与 `equipment` 服务；`equipment` 与效果模型不引用本类或运行时规则。真实客户端与专服启动都需要验证类加载边界。
