# GameTestGroup

类级注解，把测试结构所在的子目录与命名空间从每个测试方法上移到测试类。

## 职责

- `path()`：`data/<namespace>/structure/gametest/<path>` 下的子目录名。
- `namespace()`：结构来源命名空间，默认 `lrarmor`。

## 契约

- 每个被 `ModTestFunction` 收集的测试类都必须标注本注解，否则注册阶段直接抛错。
- `path` 只写相对子目录，不写 `gametest/` 前缀，也不要写斜杠开头。

## 来源

Create 的 `GameTestGroup`（MIT），只改了默认命名空间与本项目注释。
