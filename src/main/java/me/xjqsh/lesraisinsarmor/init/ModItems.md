# ModItems

物品注册。所有护甲物品使用 `LrArmorItem`；插件是独立注册的普通 `Item`。

## 已注册插件

- `lrarmor:test_plugin`：兼容样本，属性 `generic.armor` +2。
- `lrarmor:reinforced_plate`：新增真实插件，属性 `generic.armor` +4，仅可装入胸甲和护腿（由 `plugin.json` 的 `compatible_parts` 决定）。

## 护甲

- 16 个套装按注册名展开为 62 件护甲；`joker_armed` 只有头盔和胸甲。
- 物品不再接收套装效果引用；效果来自 Data Map 与套装注册表。

## 新增插件

注册物品、在 `plugin.json` 配置行为与兼容性，并添加模型、纹理、翻译和获得途径即可；通用解析器与事件处理器无需修改。
