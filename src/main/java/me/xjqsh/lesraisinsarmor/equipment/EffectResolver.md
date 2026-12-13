# EffectResolver

把装备快照中的单件、套装和已安装插件定义展开为同一组 `EffectContribution`。

## 来源

- 单件：部位 + 护甲物品 ID + 定义内效果键。
- 套装：套装 ID + 定义内效果键；套装完成时只贡献一次。
- 插件：部位 + 插件槽 ID + 护甲物品 ID + 插件物品 ID + 定义内效果键。

## 规则

- 每个 `EffectSpec` 通过 `EffectTypes` 解析为类型化效果；非法类型或参数只产生问题记录，不生成贡献。
- 以 `EffectSource.stableKey()` 去重；重复来源记录问题并保留第一次贡献。
- 输出按稳定键排序，保证同阶段计算顺序不依赖 Map 遍历。
- 配置开关在展开阶段生效：属性效果受 `enableArmorAttribute` 控制，套装效果还受 `enableArmorSetEffect` 控制；插件和单件的伤害/触发效果不受套装开关影响。
- 不写实体状态、不处理冷却、不订阅事件。
