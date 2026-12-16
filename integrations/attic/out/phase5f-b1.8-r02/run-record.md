# phase5f-b1.8-r02 — 5F 样窗二跑（2026-12-16，**冻结缺陷窗**）

- 命令：`node integrations/attic/launch-smoke.cjs --version b1.8 --sha 3139E9C29B2C74F59EA04DE760AC2AF5BC21B410 --timeout 240 --out out/phase5f-b1.8-r02`
- 修复面＝r01 GATE 空栈 VerifyError（wearGuard native 支 IFEQ 后补 ALOAD）。

## 日志面结果

- `WROTE rv (1 method(s))`＝NEUTRAL；`WROTE ul (1 method(s))`＝GATE；
  **零 VerifyError**（r01 崩溃灭，游戏过 `Minecraft.<init>` 达 LWJGL/OpenAL/皮肤加载＝启动面通）。
- 出窗＝timeout（exit 3489660927＝harness 强杀制式）；SSLHandshakeException＝外网噪声非 agent。

## 用户实测缺陷（本窗）

**游戏疑似冻结**＝NEUTRAL 织入死循环：neutralSkip 的 `IFNE cond` 落点取了回跳 GOTO 目标
（条件块 @11），而 javac 条件前置 for 形的增量 `IINC`（@95）在 GOTO 前、条件块后——跳条件块
＝var12 永不增＝`getClosestPlayer` 死循环（服务端线程每 tick 调用＝冻结；创造 disableDamage=true
必中，生存有怪索敌亦中）。

## 修复

- [AnchorTransformer.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/AnchorTransformer.java)
  neutralSkip：回跳 GOTO 检出后向缓冲表回溯（跨 label/lineNumber）取**紧邻增量块首条 IINC**
  为新 Label 落点＝continue 语义正确形；GOTO 前无 IINC＝透发不标 shapeOk＝整类作废（保守面扩）。
- AnchorSmokeTest.containsNeutralLoop 强化：新增「回跳 GOTO 前紧邻＝IINC」断言（8 靶全中＝
  形制统一，离线门自此覆盖本缺陷面）。
- 离线复验＝DumpPlace b1.8 rv → javap：`@49 ifne 106`，@106＝`iinc 12,1`→@109 `goto 11` ✓；
  ul GATE 二次 ALOAD@7 在位 ✓。

重跑窗＝[phase5f-b1.8-r03](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8-r03/run-record.md)。
