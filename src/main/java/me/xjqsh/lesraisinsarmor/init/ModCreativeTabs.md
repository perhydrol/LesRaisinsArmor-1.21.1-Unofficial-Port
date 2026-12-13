# ModCreativeTabs

- 物品栏注册 ID 仍为 `lrarmor:other`，标题键仍为 `itemGroup.tab.lrarmor`。
- 图标固定指向 `lrarmor:chemical_protective_chestplate`；物品尚未注册时回退为空栈，避免注册顺序导致的空指针。
- 展示项按 `ModItems.REGISTER.getEntries()` 的插入顺序输出，不额外排序。
- 本文件依赖 `ModItems` 的 NeoForge 注册器类型；在 `ModItems` 完成迁移前属于预期的跨模块编译阻塞。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
