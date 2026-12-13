# LrJeiPlugin

## 职责

JEI 可选适配器。通过 `@JeiPlugin` 发现，注册三个信息分类，内容来自共享 `EquipmentCatalog`。

## 契约

- 仅当 JEI 存在时加载；通用代码不引用任何 JEI 类型。
- 分类 ID 与 EMI 原生分类相同：`lrarmor:plugin_compatibility`、`lrarmor:suit_rules`、`lrarmor:ability_sources`。
- 可见输入槽用于查询用途。套装详情另将所有候选部件加入隐藏输出索引，供配方查询。没有可领取的产物或转移处理器。
- 滚动框显示 [ViewerText](../viewer/ViewerText.md) 提供的全部说明，静态索引不读取玩家配装。
- 若 JEI 在客户端尚未进入世界时调用配方注册，插件保留未发布状态，并在 `onRuntimeAvailable`、登录、配方更新或 `ClientViewerRefresh` 的界面打开事件中重试；运行时不可用时清除运行时引用和重试动作，允许下一次重建。
- 已知时序限制：若 JEI 的整个启动过程（包括登录与配方更新事件）都发生在客户端关卡建立之前，且玩家在本会话从未打开界面，则初始页面可能为空；打开界面会补发。
- 数据重载时先 `EquipmentCatalog.invalidate`，再比较新目录与已发布目录。JEI 以对象而不是 ID 保存配方，因此变化时先隐藏全部旧页面对象，再发布新对象；稳定 ID 保持不变，收藏/书签不因数值平衡改动失效。
