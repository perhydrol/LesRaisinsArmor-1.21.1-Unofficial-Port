# ScanFeedbackPayloadTest

覆盖 [ScanFeedbackPayload](../../../../../../main/java/me/xjqsh/lesraisinsarmor/network/ScanFeedbackPayload.md) 的往返、边界拒绝与协议冻结：固定 `Kind`/`Reason` 枚举顺序，并用改动前保存的十六进制字节样本同时验证新编码与旧包解码，防止枚举重排或字段顺序漂移。
