# LrEmiPlugin

## 职责

EMI 可选适配器。通过 `@EmiEntrypoint` 发现，注册与 JEI 同 ID 的三个原生信息分类，内容来自共享 `EquipmentCatalog`。

## 契约

- 仅当 EMI 存在时加载；通用代码不引用任何 EMI 类型。
- 页面输入由记录候选物品构成，无输出、无工作站、无转移处理器，`supportsRecipeTree` 返回 false。
- 与 JEI 同装时使用同一分类 ID，JEMI 桥接可识别并跳过重复导入。
- 世界未就绪时不发布空目录；分类注册后，配方目录在当前数据代次构建。
