# ClientEquipmentViewTest

校验 [ClientEquipmentView](../../../../../../../main/java/me/xjqsh/lesraisinsarmor/client/equipment/ClientEquipmentView.md) 的 `captureStamps` 指纹：同物品组件变化、空槽与有物品、替换后换回旧物品、同物品换槽位都会改变指纹，槽位数量不符时拒绝构造。

这些用例不依赖客户端事件或真实连接，只验证客户端刷新所用的比较函数。真实单人/远端服务器下的刷新时延仍属联机验收项。
