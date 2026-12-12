# Phase 1 锚 5 实跑记录 — a1.1.2（Alpha 形态 reflectNewInstance+putfield）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 5／§6
> 日期：2026-12-12 ｜ 结果：**六项全 PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Alpha v1.1.2（原始件；`il` ctor 活、全 jar 0 构造、仅 4 条 instanceof＝只留判定不留构造点） |
| JAR SHA1 | `f9b4b66f9c18bf4800d80f1c8865a837f92c6105`（＝案卷 §8 钉值） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version a1.1.2 --sha f9b4b66f… --out out/phase1-a1.1.2 --timeout 900` |

## 识别与转换

- `MATCH a1.1.2` → `transformer registered` → **`WROTE dm (1 method(s))`**（EP `dm.a(Lkh;I)Z` 免伤早退）＋ **`WROTE jq (1 method(s))`**（SP 控制器赋值点 `jq.c(I)V` 尾插）→ **`Creative installed (reflectNewInstance+putfield)`**。
- `gy.a(Lhp;)V`（MP 赋值点）类未加载不触发＝单人档正常形态（首载即改纪律下类装载时自动挂上）；命中面与冒烟预期（3 点＝jq＋gy＋dm）一致。
- 本锚 install 宿主为外围类（self=jq≠mc）——`resolveMc` **字段扫描路**首次实战走通（扫出 Minecraft 引用）。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)，用户六项全过）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 反射构造 `il` 实例承载 |
| 2 | 放置 | PASS（时代形态） | Alpha 伪创造扣料口径（spec §6 勘误条款），记差异非 FAIL |
| 3 | **免伤（HurtGuard 重建）** | **PASS** | EP=`dm.a(Lkh;I)Z` 早退；Alpha 有怪有摔落，免伤实感强于 Indev/Infdev——重建链第二锚复验 |
| 4 | HUD | PASS（时代形态） | 热键栏照画＋心/饥饿隐（调用侧勘误口径） |
| 5 | 背包键 | PASS | 无异常（挂点存活判据） |
| 6 | 退出 | PASS | 自行退出 exit -1（时代观察项）；日志零异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（MATCH／WROTE dm／WROTE jq／Creative installed 行齐全）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 5 验收通过，证据分级 **A**。
下一步：末锚 b1.7.3（`reflectDirect`，3 install 点 fj/rq/nb＋EP gs＝4 点；Beta 代 B 键开盘语义回归，验收加回 B 键无异常项）。
