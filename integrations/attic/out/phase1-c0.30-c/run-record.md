# Phase 1 锚 1 实跑记录 — c0.30-c（directCtor 零织入基线）

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §2 锚 1／§6
> 日期：2026-12-12 ｜ 结果：**六项全 PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Classic c0.30-c（原始件，官方已构造 Creative） |
| JAR SHA1 | `51bc951530207b538596941a6f353f87dfc24233`（＝案卷 §8 钉值；legacyfix skin64 独立命中同 SHA 行双旁证） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo（Phase 1 实装批产物）＋ legacyfix-26.12-attic.5 ＋ l10n-0.2.4 共存 |
| 启动通路 | `launch-smoke.cjs --version c0.30-c --sha 51bc9515… --launch-method ClassicMpWithSaving --out out/phase1-c0.30-c --timeout 900` |

## 识别与转换

- premain 挂点存活（`retransform=true; redefine=false`）；七锚载入，`MATCH c0.30-c`。
- 实际命中：**零织入**——`c0.30-c: zero-weave baseline (directCtor), no transformer`（strategy=directCtor，官方已构造 Creative，agent 只验不注，spec §4 边界）。

## 实机行为（对照 [b18-baseline](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/b18-baseline/run-record.md)）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 原生创造特权随官方实例存活 |
| 2 | 放置不扣料 | PASS | 0.30 创造调色盘（`User.creativeTiles`）体系活着，不扣料成立 |
| 3 | 免伤（类体 `canHurtPlayer`） | PASS | 锚 1～3 代际＝类体自带免伤，零额外织入即存活 |
| 4 | HUD | PASS（时代形态） | **勘误口径（0110 调用侧取证）**：热键栏照画（0.30 树 `Gui.java` L43-46 无门控），心/气泡侧创造不画；`shouldDrawHUD` 概念 0.30 尚未出生（该代是 `canHurtPlayer`＋`instanceof CreativeGameMode` 散点门）。与 b1.8 此项无实质差异 |
| 5 | B 键挂点 | PASS | 按下无异常（0.30 无 B 键开盘语义，开屏＝Phase 2） |
| 6 | 退出 | PASS | `Shutting down...`，exit 0，全程无 CreativeRedo 异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（含 `[CreativeRedo] premain attached`／七锚载入／MATCH／zero-weave 行）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 1 验收通过，证据分级 **A**（SHA1 对钉值＋agent 日志织入态自证＋实跑六项闭环）。
下一步：锚 2 in-20091223-1459（同为 directCtor 全盛形态基线）。
