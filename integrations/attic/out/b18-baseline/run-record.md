# Phase 1 蓝本基线实跑记录 — b18-baseline

> 验收对象：spec [phase1-l1-anchors.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase1-l1-anchors.md) §5.5（b1.8 蓝本基线）
> 日期：2026-12-12 ｜ 结果：**六项全 PASS**（本记录＝六锚验收的行为对照源）

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | b1.8（原始件，官方创造模式蓝本） |
| JAR SHA1 | `3139e9c29b2c74f59ea04de760ac2af5bc21b410`（＝案卷 §8 钉值；本跑 legacyfix skin64 亦独立命中其在册 b1.8 同 SHA 行，双旁证） |
| Java 运行环境 | JDK 1.8.0_202（`C:\Program Files\Java\jdk1.8.0_202`） |
| Agent | **无 CreativeRedo**（`--no-agent`）；共存 legacyfix-26.12-attic.5 ＋ l10n-0.2.4（Attic 运行时自带，不参与验收判定） |
| 启动通路 | [launch-smoke.cjs](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/launch-smoke.cjs) `--version b1.8 --sha 3139e9c2… --no-agent --out out/b18-baseline`，jar 经 SHA1 闸门投放 `.attic\versions\` |

## 实机行为（b1.8 时代语义，逐项实录）

| # | 检查项 | 结果 | 实录 |
|---|---|---|---|
| 1 | 瞬破 | PASS | 创造模式方块即时破坏 |
| 2 | 放置不扣料 | PASS | 放置方块物品数量不减 |
| 3 | 免伤＋无心/饥饿条 | PASS | 受击无伤；HUD 无红心、无饥饿条 |
| 4 | 热键栏 | PASS | **照画**（b1.8 只隐心/饿条，热键栏保留——案卷 §0 第 11 条／L97 新机制形态；0110 实跑勘误：旧代热键栏同样照画，此项全时线无实质差异） |
| 5 | B 键开盘＋飞行 | PASS | B 键开 `GuiContainerCreative`；飞行可用 |
| 6 | 退出 | PASS | 正常退出，stdout 尾行 `Stopping!` ＋ SoundSystem 关停，进程 exit 0，无异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（stderr 仅 LWJGL 例行提示）。
- **入库纪律**：原始日志含账户名行（`profile=…`），commit 前须脱敏或不随日志入库，仅本记录为验收证据。

## 结论

b1.8 蓝本基线成立，证据分级 **A**（实物字节码＋legacyfix 独立旁证＋实跑六项闭环）。
六锚验收对照口径见 spec §6（0110 实跑勘误版）：HUD 项全时线热键栏照画、`shouldDrawHUD` 只门控心/气泡；
放置不扣料项 0110 起为时代性差异（伪创造扣料）。
