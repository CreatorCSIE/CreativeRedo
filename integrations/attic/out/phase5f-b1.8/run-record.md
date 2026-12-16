# phase5f-b1.8 — 5F 样窗首跑（r01，2026-12-16，**缺陷窗**）

- 命令：`node integrations/attic/launch-smoke.cjs --version b1.8 --sha 3139E9C29B2C74F59EA04DE760AC2AF5BC21B410 --timeout 240 --out out/phase5f-b1.8`
- 件＝b1.8 原始件 SHA1 对榫（MATCH）；registry 25 json 入 jar（5F-2 转正后首跑）。

## 日志面结果

- 锚装载全列（13 靶 L1-native）＋`MATCH b1.8`＋`transformer registered for b1.8`。
- `WROTE rv (1 method(s))`＝**NEUTRAL**（World 圈体跳闸）——无异常。
- `WROTE ul (1 method(s))`＝**GATE**（ItemStack.damageItem native 闸）→
  **`java.lang.VerifyError: (class: ul, method: a signature: (ILkj;)V) Unable to pop
  operand off an empty stack`**（Minecraft.<init> 即崩，游戏未出画面）。

## 根因（本窗定案）

wearGuard native 支织入序列 `ALOAD slot→INSTANCEOF→IFEQ pass→CHECKCAST→GETFIELD×2→IFEQ→RETURN`
＝**IFEQ 后栈已空，CHECKCAST 无操作数**（1.3.1 母本 `ri.a(ILjv;)V@51-68` checkcast 前有第二
ALOAD，本仓漏写）。冒烟＝形状断言（法在＋PUTFIELD/回跳形＋字段健在）不覆盖栈效合法性＝
首跑窗方为真门（教训在册 design-phase5 §5 余项）。

## 修复

[AnchorTransformer.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/AnchorTransformer.java)
wearGuard native 支 IFEQ 后补 `ALOAD slot`（注释含本窗活证）；余织入点栈效普查干净
（neutralSkip＝ASTORE 后 ALOAD 形；dmgBypass＝双 ALOAD 平衡；HurtGuard＝历史实跑在册）。
重跑窗＝[phase5f-b1.8-r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8-r02/run-record.md)。
