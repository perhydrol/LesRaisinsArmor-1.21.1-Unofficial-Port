# BuildInfo（模板生成）

编译期写入模组版本与提交短哈希，用于在日志、崩溃报告和问题反馈里定位到具体构建。

## 来源

- 模板：`src/main/java-templates/me/xjqsh/lesraisinsarmor/BuildInfo.java.peb`，由 Gradle 插件 Blossom 处理。
- 变量：`version` 取 `gradle.properties` 的 `mod_version`；`gitCommit` 取 `git rev-parse --short=7 HEAD`，取不到 git 元数据时为 `unknown`。
- 生成路径：`build/generated/sources/blossom/...`，不进入 Git。

## 契约

- 两个字段都是编译期常量，可在客户端与服务端安全读取。
- 不含构建时间等每次构建都会变化的字段，否则会让编译缓存失效并造成无意义的字节码差异。
- 提交哈希同样是 `jar` 清单中的 `Git-Hash`，两者必须一致。

## 使用位置

- `LesRaisinsArmor` 构造时输出一行 `LesRaisinsArmor <version> (<commit>)`。

## 变更记录

- 2026-12-14：初次引入，替代只存在于 jar 清单中的版本信息。
