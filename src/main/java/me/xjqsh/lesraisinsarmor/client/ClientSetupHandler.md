# ClientSetupHandler

客户端 mod 总线监听器：

- 注册 `ArmorRenderConfigManager` 资源重载监听。
- 为每个 `LrArmorItem` 注册 `ArmorClientExtensions`，替代 1.21.1 中已标记待移除的 `Item#initializeClient`。

`ClientHandler` 仍在游戏总线按帧恢复模型部件可见性；两者职责分离，避免把资源注册混入渲染事件。
