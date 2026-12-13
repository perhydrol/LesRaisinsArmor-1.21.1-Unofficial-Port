# CommonConfig

- 保持 `general.enableArmorSetEffect` 与 `general.enableArmorAttribute` 两个键、默认值 `true` 和注释不变。
- 使用 `ModConfigSpec`，由入口以 `ModConfig.Type.COMMON` 注册。
- COMMON 配置不自动同步到客户端；服务端判定处仍读取同一份规格。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
