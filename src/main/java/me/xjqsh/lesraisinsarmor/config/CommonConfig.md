# CommonConfig

- 保持 `general.enableArmorSetEffect` 与 `general.enableArmorAttribute` 两个键、默认值 `true` 和注释不变。
- `enableArmorAttribute` 控制原版基础护甲属性以及所有属性类效果（单件、套装、插件）。
- `enableArmorSetEffect` 只控制套装来源；关闭它不会停用插件或单件的伤害/触发效果。
- 关闭任一开关都会在下一轮 10 tick 检查撤销对应贡献。
- 使用 `ModConfigSpec`，由入口以 `ModConfig.Type.COMMON` 注册。
- COMMON 配置不自动同步到客户端；服务端判定处仍读取同一份规格。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
