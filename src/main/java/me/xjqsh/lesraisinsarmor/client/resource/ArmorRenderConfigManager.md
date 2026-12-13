# ArmorRenderConfigManager

把 `assets/<namespace>/armor_display/<suit>.json` 的 `hideParts` 预处理成每个套装、每个槽位的 32 位掩码。

## 契约

- 资源重载时先构建完整新表，再一次性替换旧表；删除的配置文件不会残留。
- 支持 `lrarmor:<path>` 与裸 `<path>` 两种套装键。裸键只在 `lrarmor` 命名空间下建立，保持 `SuitId` 的缺省命名空间语义。
- `hideParts` 仍为可读 JSON 字符串数组；未知部位、错误类型和非法文件记录文件、槽位与原因，只跳过对应项。
- `cloak` 保留在枚举中兼容旧 JSON，但没有可渲染的原版模型部件，解析时明确警告并忽略，不污染掩码和命中计数。
- 渲染时只做一次 map 查询和按位或，不解析 JSON、不构造资源标识符。
- 部件位映射见 [PlayerModelPart](data/PlayerModelPart.md)，规则使用方见 [PlayerPartVisibility](../renderer/PlayerPartVisibility.md)。
