# ClientSetupHandler

- 仅在物理客户端加载，来源订阅限定为 `Dist.CLIENT`。
- 监听 `RegisterClientReloadListenersEvent`，把 `ArmorRenderConfigManager` 注册到客户端资源管理器。
- 不修改加载器、资源路径或重载顺序。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
