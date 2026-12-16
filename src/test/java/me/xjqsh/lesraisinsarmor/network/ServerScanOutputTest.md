# ServerScanOutputTest

校验 [ServerScanOutput](../../../../../../main/java/me/xjqsh/lesraisinsarmor/network/ServerScanOutput.md) 将领域失败原因按含义映射到协议原因（不依赖枚举序号），并保留旧客户端动作栏的原有区分：无能力用 `no_helmet`，失效/超时/取消/维度/死亡/换装统一为 `invalidated`，其余沿用协议翻译键。
