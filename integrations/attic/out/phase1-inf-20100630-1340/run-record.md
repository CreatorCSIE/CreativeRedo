# Phase 1 锚 4 实跑记录 — inf-20100630-1340（reflectNewInstance+putfield＋HurtGuard 首验）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 4／§6
> 日期：2026-12-12 ｜ 结果：**六项全过（免伤＝重建链生效；放置扣料/热键栏＝时代形态）**
> 同族留案：`inf-20100630-1835`（SHA1 `88C19316…11E9`，锚表已落）＝**同族未跑**，本锚取 1340 关账（spec §7）。

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Infdev inf-20100630-1340（原始件；`bt` ctor 活但全 jar 0 构造＝只留判定不留构造点） |
| JAR SHA1 | `121fff417950ad72005ca4d882ca6269e874547b`（＝案卷 §8 钉值；legacyfix skin64 独立命中其在册 inf_20100630_1340 同 SHA 行，双旁证） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version inf-20100630-1340 --sha 121fff41… --out out/phase1-inf-20100630-1340 --timeout 900` |

## 识别与转换

- `MATCH` → `transformer registered` → **`WROTE aw (1 method(s))` ＋ `WROTE gi (1 method(s))`**（install 点＝主类 `<init>`；HURT 点＝EP `gi.a(Leq;I)Z` 首插早退），命中数与冒烟预期 2 点一致。
- **首轮 FAIL→修复**：`no Minecraft ref in r`——applet 子类 `r extends aw` 构造时 `this` 为子类实例，`resolveMc` 精确类名相等判定失配。修复＝改 `mcClass.isAssignableFrom(self.getClass())`；重建复跑 **`Creative installed (reflectNewInstance+putfield)`**。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)，用户六项均无异常）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 反射构造的 `bt` 实例基类形状承载 |
| 2 | 放置 | PASS（时代形态） | 0110+ 伪创造扣料口径（spec §6 勘误条款），记差异非 FAIL |
| 3 | **免伤（HurtGuard 重建）** | **PASS＝生效** | 0227 起 survivalWorld 灭失（案卷 §3.5），本项无伤由 agent 在 EP `gi.a(Leq;I)Z` 首插的早退提供——**特权层重建链首次实跑坐实**（锚 5/6 沿用） |
| 4 | HUD | PASS（时代形态） | 热键栏照画＋心/气泡隐（`bt.e()Z=false`，调用侧勘误口径） |
| 5 | 背包键 | PASS | 无异常（本批只验挂点存活） |
| 6 | 退出 | PASS | 自行退出 exit -1（时代观察项，同锚 2/3）；日志零异常栈；上轮 ~40s 自退未复现（首轮为注入失败会话，不再追） |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：两轮实跑（首轮含 `no Minecraft ref in r`＝resolveMc 修复必要性证据；尾轮 `Creative installed`）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 4 验收通过，证据分级 **A**（织入两点日志＋注入链自证＋实跑六项闭环，免伤重建为最强信号）。
连带产出：`resolveMc` 子类判定修复入源（待 commit）。
下一步：锚 5 a1.1.2（Alpha，两点 install `jq.c(I)V`＋`gy.a(Lhp;)V`＋EP `dm.a(Lkh;I)Z`，预期 3 点）。
