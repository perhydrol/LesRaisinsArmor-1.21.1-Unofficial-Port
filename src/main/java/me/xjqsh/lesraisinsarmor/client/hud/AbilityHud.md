# AbilityHud

## 职责

NeoForge 标准 GUI 图层中的主动能力 HUD。消费 `ClientEquipmentView`、`ScanRequestTracker` 与 `ScanClientState` 的已发布元数据，单图层绘制当前扫描能力。

## 契约

- 每 tick 至多一次状态/冷却读取；渲染帧不解析装备、不发包、不写组件。
- 状态分别来源：资格来自配装视图，请求来自 tracker，结果展示来自 `ScanClientState.Result`，冷却来自护甲/插件组件。
- 图标优先使用能力实际载体物品；冷却遮罩按剩余比例裁剪；文字同时表达状态，不仅依赖颜色。
- 布局按屏幕尺寸、锚点、偏移、缩放、状态栏高度与结果行存在性缓存；整数秒变化时才替换状态文字。
- 无能力、无世界、旁观、死亡、F1 或打开 Screen 时零绘制；关闭 HUD 不影响按键和世界高亮。
- `isVisibleNow` 是渲染层与动作栏降级共用的唯一可见性判定；HUD 实际不可见时不再压掉反馈文本。
- 空扫描同样等待组件冷却同步，避免结果包先于物品组件到达时短暂显示“就绪”。
- 默认面板在经验条上方居中，避开状态栏和动作栏。缩放只在绘制时应用一次。配置组在 `ClientConfig.abilityHud`，`/lrarmorhud reset` 恢复默认。
