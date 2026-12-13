# ArmorPartRenderConfig

- Gson 字段名保持 `hideParts`，JSON 结构不变。
- 字段缺失时默认空集合，读取方无需再依赖 null 判断；显式 `null` 仍由读取方跳过。
- 迁移背景见 [doc/api-migration.md](../../../../../../../../../doc/api-migration.md)。
