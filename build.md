# 客户端性能基准

[构建脚本](build.gradle) 新增独立的 `runBaseline` 客户端，工作目录为 `run-baseline/`。常规客户端、服务端、数据生成、GameTest 和发布包均不引入基准专用依赖。

## 环境边界

Minecraft、NeoForge、GeckoLib、JEI 和 EMI 版本沿用 [gradle.properties](gradle.properties)。即使日常开发通过 `recipe_viewers` 关闭某个查看器，基准也会单独补齐。Sodium、FerriteCore、ModernFix、ImmediatelyFast 和 spark 通过 [构建脚本](build.gradle) 中的 Modrinth 版本 ID 固定，仅在基准运行配置生效。

## 采集前核对

1. 使用 JDK 21，在仓库根目录执行 `.\gradlew.bat runBaseline`。保持独立目录的 `mods/` 为空，核对日志中八个模组均已加载。首次进入世界会自动开始 120 秒 detail 会话，预热结束后自动请求 spark 客户端采样。按 spark 提示核对本地文件。首轮若覆盖加载过程，仅用于预跑。后续手动会话也会[联动采样](src/main/java/me/xjqsh/lesraisinsarmor/client/profile/RenderProfiler.md)，无需另发 spark 命令。
2. 记录 Git 版本、硬件、驱动、JVM 参数、实际帧缓冲尺寸和画质设置。使用默认资源包、关闭光影与垂直同步，解除帧率上限。保持视距、模拟距离、GUI 缩放和模组配置一致。
3. 每轮恢复同一存档副本并固定视角。分别记录空载、可见的整套护甲实体、连续换装、矿石扫描和配方浏览。记录实体数量、装备和操作顺序。基准组与改动组只改变待评估代码。
4. 世界稳定后每个场景执行 `/lrarprofile start detail 120`，各重复三轮。保留 `lrarmor-profiles/` 下的原始报告，核对目标事件计数和样本量。没有触发目标路径的轮次不能用于该功能的比较。
5. 比较各轮帧间隔 p50、p95、p99 和目标测点耗时，报告轮间波动。客户端帧时间无法直接反映服务端 tick 成本。升级模组后重新采集对照组。
