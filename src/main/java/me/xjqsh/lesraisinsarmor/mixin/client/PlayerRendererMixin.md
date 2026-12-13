# PlayerRendererMixin

在原版 renderHand 完成姿势计算和皮肤绘制后，用[套装投影](../../client/renderer/SleeveTexture.md)再绘制一次同一袖子。只处理本模组胸甲。皮肤设置关闭袖子时也显示护甲，退出时恢复原可见性。

其他模组若完全替代原版手臂绘制，此入口不会执行。
