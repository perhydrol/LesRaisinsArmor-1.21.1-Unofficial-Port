# ScanReloadListener

资源包重载时清理扫描展示与客户端查询缓存。

- 清空当前矿物几何；会话水位由 `ScanClientState.clear` 保留，旧结果不会因重载复活。
- 标脏 `ClientEquipmentView`，使下一次客户端 tick 重新读取当前装备。
- 使 `OreColorService` 丢弃颜色样本。
- 不清理服务端扫描作业；服务端重载由 `ScanEventHandler` 的数据包同步事件单独取消。
