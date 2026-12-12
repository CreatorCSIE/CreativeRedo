# Phase 1 锚 6 实跑记录 — b1.7.3（Beta 形态 reflectDirect＋CLICK 早修）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 6／§6
> 日期：2026-12-12 ｜ 结果：**七项全 PASS**（含 B 键开盘语义回归项）——本锚经两轮 FAIL 定位后修复关账

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Beta 1.7.3（原始件） |
| JAR SHA1 | `43DB9B498CB67058D2E12D394E6507722E71BB45`（＝案卷 §8 钉值，实测一致） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version b1.7.3 --sha 43db9b49… --out out/phase1-b1.7.3 --timeout 900` |

## 身份勘误（实跑取证，树证 src-minecraft-beta-1.7.3）

b1.6.6 起 Creative 控制器**整删**——本 jar 不存在 PlayerControllerCreative 件；可恢复的历史形态＝**Test 模式**。
锚表 notes 已改写：`pj`=PlayerControllerTest（ctor 置 `b=true`；`b(gs)V`＝九格回填；`d()Z→false`）、
`xk`=PlayerControllerMP（双参 ctor）、`nb`=NetClientHandler（MP 赋值点）、`fj`=IntegratedServer／`rq`=SP 世界加载流。
全 jar `PUTFIELD Minecraft.c` ASM 扫描＝恰三点无漏（tools/ScanPutC，中间件不落库）。

## 识别与转换（终轮日志）

- `MATCH b1.7.3` → **5 点 WROTE**：主类 `Minecraft`（CLICK 早修）＋`gs`（EP 免伤）＋`nb/rq/fj`（三赋值点尾插）——与冒烟预期 5 点一致。
- `Creative installed via rq (reflectDirect)` → 进世界后 **`controller drifted to os; reinstalling`** → `installed via kq`——
  看门狗首战立功：证实运行期存在服务端线程（kq＝fj 系运行时实例）二次覆写路径，单点 install 接不住、漂移自愈接住。
- 干净退出 **exit 0**（`SoundSystem shutting down...`），全程零 CreativeRedo 异常栈。

## FAIL→定位→修复链（本锚取证主线，全记录）

1. 首跑 FAIL：瞬破不生效＋重生无回填，但无心条＝行为与控制器身份矛盾。
2. 排除覆写假说：`resolveMc` 子类修复＋看门狗重跑——60s 零漂移，控制器确为 pj，仍 FAIL ⇒ 闸不在 os/pj 之分。
3. 树证定位真因（Minecraft.java L746/L770-772/L993-994）：Test ctor `b=true` 使 `func_6473_a`（松键清零 `leftClickCounter`）整门短路，而进世界/失焦置 **10000**、每 tick 仅减 1 ⇒ **左键全哑 ~8 分钟**。＝「只留判定不留构造点」 decay 的主类侧新断面（案卷 §9.2 L425 伪创造转真路线的 b1.7.3 实例）。
4. 修复＝**CLICK 早修**：`clickMouse a(I)V` 方法体首插「控制器 `b=true` ⇒ `W=0`」（只改方法体，AGENTS.md 织入 2 合规）；锚表新增 `clickMethod`/`leftClickField` 字段面（定稿条款 3 的扩展：可选字段，仅 b1.7.3 填）。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | **PASS**（CLICK 早修后） | 单击即破零哑区 |
| 2 | 放置 | PASS（时代形态） | 扣料——Test 无无限供给，记差异非 FAIL |
| 3 | 免伤（HurtGuard 重建） | PASS | EP=`gs.a(Lsn;I)Z` 早退；第三锚复验重建链稳定 |
| 4 | HUD | PASS（时代形态） | 热键栏照画＋心/饥饿隐 |
| 5 | B 键 | PASS | **Beta 代开盘语义回归**（背包界面正常）——挂点存活判据之上加验开屏 |
| 6 | 飞行 | 无（时代形态＋红线） | `pj` 类体本无飞行；不做注入（AGENTS.md 范围红线）；对照 b1.8 基线记时代性差异 |
| 7 | 退出 | PASS | exit 0 干净收尾，零异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：终轮全量输出（MATCH／5×WROTE／installed×2＋drift／exit 0 链齐全）。
- 原始日志含账户名行，不随日志入库；本记录为入库证据主体。

## 结论

锚 6 验收通过，证据分级 **A**（树证＋全 jar ASM 扫描＋实跑三层互证）。
**Phase 1 六锚批至此全部关账**：directCtor×2（c0.30-c／1223）、allocateInstance×1（0110）、
reflectNewInstance×2（0630-1340／a1.1.2）、reflectDirect×1（b1.7.3）——四策略全路线实跑贯通；
`-1835` 记同族未跑（spec §7 条款）。
