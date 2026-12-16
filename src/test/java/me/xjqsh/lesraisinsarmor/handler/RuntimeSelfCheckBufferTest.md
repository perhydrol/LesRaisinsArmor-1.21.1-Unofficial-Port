# RuntimeSelfCheckBufferTest

验证 [RuntimeSelfCheck](../../../../../../main/java/me/xjqsh/lesraisinsarmor/handler/RuntimeSelfCheck.md) 的网络缓冲区封装在动作抛异常时仍会释放缓冲区，避免自检和 GameTest 把引用泄漏带进后续用例。
