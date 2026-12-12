# Phase 1 锚 2 实跑记录 — in-20091223-1459（directCtor 全盛形态基线）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 2／§6
> 日期：2026-12-12 ｜ 结果：**六项全 PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Indev in-20091223-1459（原始件，官方构造 Creative＝全盛形态） |
| JAR SHA1 | `94ee2e7aa7d093fa8dfc684baa8bd8afe002580f`（＝案卷 §8 钉值；闸门投放 `.attic\versions\`） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix-26.12-attic.5 ＋ l10n-0.2.4 共存 |
| 启动通路 | `launch-smoke.cjs --version in-20091223-1459 --sha 94ee2e7a… --out out/phase1-in-20091223-1459 --timeout 900`（Indev 有原生 main，无需 launch-method 合成） |

## 识别与转换

- premain 挂点存活；`MATCH in-20091223-1459`。
- 实际命中：**零织入**——`zero-weave baseline (directCtor), no transformer`（官方已构造 Creative，agent 只验不注）。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 基类 `clickBlock` 直调 `sendBlockRemoved`（案卷 §2.2） |
| 2 | 放置不扣料 | PASS | 1223 基类 `canPlace(int)` 恒 true（树证 PlayerController L29-31）＝全盛形态成立 |
| 3 | 免伤（类体 `onWorldChange→survivalWorld=false` 链） | PASS | 锚 2～3 代际承载形态，零织入即存活 |
| 4 | HUD | PASS（时代形态） | **勘误口径（0110 调用侧取证）**：热键栏照画（1223 树 `GuiIngame` L45-46/L115+ 无条件），`shouldDrawHUD()=false` 只隐心/气泡；与 b1.8 此项无实质差异 |
| 5 | B 键挂点 | PASS | 无异常（本批只验存活；1223 创造盘=`GuiCreativeInventory`，案卷 §2.2） |
| 6 | 退出 | PASS | 用户确认正常退出（窗口自关，非超时击杀）；**exit code=-1**（c0.30/b1.8 为 0）。排查：全 jar 唯一 `System.exit` 调用点＝主类 `e` 的 `exit(0)`；游戏目录无 `hs_err_*` 崩溃转储；日志无任何异常栈——**与 CreativeRedo 无关**（本锚零织入），归因＝时代件＋共存补丁（legacyfix）退出路径观察项，记**时代性差异**留案 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（premain／七锚载入／MATCH／zero-weave 行齐全；stderr 仅 LWJGL 例行提示）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 2 验收通过，证据分级 **A**。
下一步：锚 3 in-20100110——**第一枚真注入锚**（剥构造器窗口，`allocateInstance+manualFields`，主类 `<init>` 尾插）。
