# ArmorContentTests

护甲数值的内容回归。使用真实注册表与数据包断言 `medical_chestplate` 的耐久、附魔价值、可损坏标记与护甲定义均已加载，具体期望值位于 [RuntimeSelfCheck](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/handler/RuntimeSelfCheck.md) 的 `checkArmorContent`。

平衡调整只需更新该内容检查，不会连带破坏编解码回归。
