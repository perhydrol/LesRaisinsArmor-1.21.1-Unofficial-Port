# Optional sources (not compiled)

`src/optional/java` 存放尚未具备 1.21.1 目标的兼容代码。当前只有 Epic Fight 适配：

- 原实现依赖 Forge 事件总线和旧 Epic Fight 包名；
- 1.21.1 对应版本与 `PrepareModelEvent`/网格可见性 API 尚未验证；
- 该目录不在 Gradle source set 中，不参与编译和打包。

恢复方式：确认依赖坐标后，为它建立独立 source set 或可选子项目，并补齐 `neoforge.mods.toml` 的可选依赖元数据。不要直接把文件移回 `src/main/java`。
