# PresenceFootstepsMixin

客户端存在 Presence Footsteps 时，将地面步声交给[静步规则](../../../effect/StepSilenceRules.md)判断。以发声实体为准，适用于本地和附近穿戴者。监听端需要安装本兼容代码。

只拦截转向、迈步与植被摩擦的 playStep 调用，连同鞋子声一起跳过。保留步距、左右脚更新和水中音效。起跳、落地和静止由独立入口处理，即使复用相同的声音状态也不拦截。

NeoForge 仅在存在 presencefootsteps 时注册专用 Mixin 配置。目标类和签名使用字符串，外部参数由 Coerce 接收。Pseudo 允许目标类缺失。升级时检查上述三处方法中的四个调用点，签名变化时允许跳过注入。
