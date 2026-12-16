# BaseAttributeSync

在数据包重载后修复原版基础护甲属性。

## 为什么需要

原版换装检测比较的是物品栈身份；`/reload` 改变 Data Map 时装备栈未变，原版不会重新计算 `getDefaultAttributeModifiers`。本类只在这个场景定向刷新。

## 做法

- 对每件已穿戴的本模组护甲，删除本模组三个基础属性 ID（护甲、韧性、击退抗性）。
- 重新读取当前 `LrArmorItem.getDefaultAttributeModifiers`，逐项与实际修饰符比较；不同才删除并添加。
- 不管理动态效果修饰符，也不按属性整组清空其他模组的修改。

## 边界

- 正常换装、登录与重生仍由原版装备系统负责；本类不是第二套常规属性路径。
- `enableArmorAttribute` 可在会话内重载：COMMON 重载检测到该开关变化时，由 [EquipmentLifecycle](../handler/EquipmentLifecycle.md).refreshAfterRuleChange(server, true) 对穿戴者调用本类修复已穿戴护甲的基础属性；只改套装效果或扫描开关不会走这里。
