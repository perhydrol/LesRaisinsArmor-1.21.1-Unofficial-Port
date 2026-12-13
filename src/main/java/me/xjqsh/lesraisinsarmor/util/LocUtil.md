# LocUtil

- `fromFile(file, directory)` 只剥离给定目录的首段前缀和末尾一个 `.json`，命名空间原样保留。
- 路径不以该目录开头时返回 null；路径中间的同类目录片段不会被删除。
- 空结果路径交由 `ResourceLocation.tryBuild` 校验，非法字符返回 null。
- 可复现验证：用目标版本 classpath 编译本类与同包测试入口，断言上述路径转换；本次迁移已验证 `armor_display/nested/armor_display.json` 得到 `nested/armor_display`。
- 迁移背景见 [doc/api-migration.md](../../../../../../../doc/api-migration.md)。
