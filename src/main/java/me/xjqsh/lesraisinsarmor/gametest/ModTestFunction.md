# ModTestFunction

把 `@GameTest` 方法通过反射收集成原版 `TestFunction`，并注入 `@GameTestGroup` 与 `ModGameTestHelper` 支持。

## 职责

- 扫描 holder 类的全部声明方法，跳过没有 `@GameTest` 的方法。
- 校验签名：必须 `static`、返回 `void`、唯一的参数类型是 `ModGameTestHelper`；类必须有 `@GameTestGroup`；`template` 不能为空。违反者立即抛 `IllegalArgumentException`。
- 拼接结构路径：`<namespace>:gametest/<path>/<template>`。
- 把完整方法名写进测试结构方块的持久化数据 `LesRaisinsArmorTestFunction`，方便在游戏里定位正在运行的测试。
- 执行时以 INFO 级别输出 `Running GameTest <完整方法名>`，使通过测试的类名与方法名也出现在日志里。

## 契约

- 由 `ModGameTests.generateTests()` 调用，不要在其他地方重复收集，否则测试会被注册两次。
- 依赖原版 `GameTestHelper.testInfo` 是 public 字段；升级 Minecraft 版本时优先检查这一点。
- 结构方块必须位于相对坐标 `(0,0,0)`，这是原版框架的约定；模板第一层在相对 `y=1`。

## 来源

Create 的 `CreateTestFunction`（MIT），去掉了 Mixin accessor（`testInfo` 本来就是 public），并改了持久化键名。
