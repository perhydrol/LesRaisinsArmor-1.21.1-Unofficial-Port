# ArmorRecipeProvider

原版数据生成配方提供器，替代 63 份手写配方 JSON。

- 读取 `src/main/legacy/recipe_data` 的旧配方结构，解析 shaped 图案、key 和结果。
- 通过 `ShapedRecipeBuilder` 输出到 `src/generated/resources/data/lrarmor/recipe/`，同时生成 advancement。
- 支持物品、标签和带数量 key；未知 key 在数据生成阶段报错，不静默跳过。
- 旧目录由 `lrarmor.legacyRecipeDir` 系统属性指定，仅 data run 使用。
- 生成结果必须可通过第二次 `runData` 验证 `written: 0`。
