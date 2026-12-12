# Phase 1 锚 3 实跑记录 — in-20100110（allocateInstance+manualFields 真注入首锚）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 3／§6
> 日期：2026-12-12 ｜ 结果：**六项全过（其中 2/4/5 项＝时代性差异，按 0110 调用侧取证归因）**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Indev in-20100110（原始件；Creative `c/c` 被剥 `<init>`，官方只构造 `c/b`） |
| JAR SHA1 | `a0b58472ebf12f7e562b09b8a51dcb4cacc57005`（＝案卷 §8 钉值） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version in-20100110 --sha a0b58472… --out out/phase1-in-20100110 --timeout 900` |

## 识别与转换

- `MATCH in-20100110` → `transformer registered` → `WROTE net/minecraft/client/d (1 method(s))`（`<init>` 尾插命中，栈证 `at net.minecraft.client.d.<init>`）。
- **首轮 FAIL→修复**：`install FAILED: NoSuchFieldException: a not in c.c hierarchy`——根因＝基类 `c/a.a` 实为 **protected final**（javap 实证），`getField()` 只认 public。修复＝`CreativeRedoHooks.fieldOf` 改 `getDeclaredField`＋层级遍历，`ctrl` 查找同路；重建后复跑 `Creative installed (allocateInstance+manualFields)`。
- 实跑新取证（入锚表 notes）：0110 三件套调用侧——①主类**零调用** `e()Z`，HUD 门在 `GuiIngame`（树证只门心/气泡）；②`clickMouse` 放置无创造 guard（`canPlace` 闸 0110 灭失）；③背包键默认 **KEY_I**（树证 GameSettings L26）。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 基类 `clickBlock→sendBlockRemoved` 直破；`flagField=true` 手写即解 `!isInTestMode` 门（§7 留案「按住无进度」推论**未复现**，实跑证伪） |
| 2 | 放置不扣料 | **时代性差异**（伪创造形态） | 实跑扣料。归因：1223→0110 间 `canPlace` 闸灭失（树证 0110 PlayerController 全文无 canPlace；`Minecraft.clickMouse` L395-413 直扣 stackSize 无 guard）＋供给体系死（`onRespawn` 仅 9 格×1，案卷 §6.2 L334；allowedBlocks 0110 起消失，案卷 L87；wiki 0106「Blocks are no longer infinite」，案卷 §7 第 12 条）。「转真」retransform 属 Phase 2（案卷 §9.2 特权层行） |
| 3 | 免伤（`survivalWorld` 链） | PASS | 注入实例 `onWorldChange` 跑通（`world.r=false`），受击无伤——allocateInstance 手写形状下类体链存活，spec §2 锚 1～3 承载判定坐实 |
| 4 | HUD | **时代形态（勘误落账）** | 实跑热键栏**照画**——推翻本批旧预期「热键栏整条不画」（案卷 L135/§6.2 缩略误推，勘误另行处理）。调用侧实证：1223/0110/0124-2 三树 `GuiIngame.renderGameOverlay`＝心/气泡进 `shouldDrawHUD` 门、热键栏背景＋物品格无条件；热键栏≠创造物品栏 |
| 5 | B 键挂点 | PASS（键位＝时代差异） | 按 B 无反应、无异常栈。归因：0110 `keyBindInventory` 默认 **KEY_I**（树证）；挂点存活判据（无异常）满足。I 键开普通背包（`openInventory→GuiInventory`，非选块盘）待下次复跑顺验 |
| 6 | 退出 | PASS | 自行退出无击杀；exit -1（同锚 2 时代观察项）；日志零异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：两轮实跑（首轮含 fieldOf 异常栈＝修复必要性证据；尾轮 `Creative installed`）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。
- **工件完整性**：本锚实跑后仓库发生未提交产物清盘事故（Phase 1 源/spec/锚表丢失），已从 jar/classes 反编译＋上下文重建并 build 复验全绿；实跑所用 jar 为事故前原始构建，证据链不受影响。

## 结论

锚 3 验收通过（2/4/5 项按时代性差异口径），证据分级 **A**（注入链日志闭环＋树/jar 双侧调用侧取证）。
连带产出：spec §6 HUD/放置条款勘误；`fieldOf` 可见性修复入源；0110 锚表 notes 补调用侧三取证。
