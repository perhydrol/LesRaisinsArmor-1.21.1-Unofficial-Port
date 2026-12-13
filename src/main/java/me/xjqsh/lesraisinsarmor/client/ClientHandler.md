# ClientHandler

- 仅在物理客户端加载，监听 `RenderLivingEvent.Pre/Post`。
- Pre 只隐藏 `armor_display` 配置明确列出的模型部件；部件原本不可见时不记录、不修改，避免覆盖其他模组状态。
- 每次渲染把“被本模组改动的部件 + 原可见性”压入按实体隔离的栈，Post 按 LIFO 顺序恢复。
- Pre 开始时清理同一实体遗留的未恢复记录，用于覆盖渲染被取消、Post 未触发的情况；同实体递归渲染不在当前支持范围内。
- 记录表使用弱引用实体键，失衡帧不会长期滞留已卸载实体。
- 配置缺失或 `hideParts` 为 null 时直接跳过，不产生空指针。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
