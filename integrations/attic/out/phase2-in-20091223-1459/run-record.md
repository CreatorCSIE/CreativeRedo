# Phase 2 锚 3 实跑记录 — in-20091223-1459（picker 原生复用，零织入）

> 验收对象：spec [phase2-l2-picker.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase2-l2-picker.md) §2 锚 3／§6
> 日期：2026-12-13 ｜ 结果：**通用四项＋原生面全 PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Indev 20091223-1459（原始件；1223 全盛形态，官方构造点存活） |
| JAR SHA1 | `94ee2e7aa7d093fa8dfc684baa8bd8afe002580f`（＝案卷 §8 钉值；harness 闸门 `staged jar OK (SHA1 match)`） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix(26.12-attic.6) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version in-20091223-1459 --sha 94ee2e7a… --out out/phase2-in-20091223-1459 --timeout 900` |

## 识别与转换

- `MATCH in-20091223-1459` → **`zero-weave baseline (directCtor), no transformer`**——L1/L2 双面零织入，日志零 WROTE/异常行（spec §6 锚 3 判据 ✓）。

## 实机行为（用户实跑确认「正常，通过」）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | B 键开选择盘 | PASS | 原生 GuiCreativeInventory（`net/minecraft/client/d/o`）全链存活，等轴预览盘 |
| 2 | 点击目标方块→写当前格＋关屏 | PASS | 1223 落格语义＝`InventoryPlayer.replaceSlot(Block)` 只写 `slots[selected]` 不写 count＋关屏（树证 L74-86） |
| 3 | 供给不受生存库存限制 | PASS | 空手照取（42 枚 allowedBlocks 名单盘） |
| 4 | 退出 | PASS | 自行退出 **exit 0**（本枚与 Phase 1 同代际记录一致）；日志零 CreativeRedo 异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（MATCH／zero-weave 行齐全）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 3（native）验收通过，证据分级 **A**。
下一步：末锚 4 in-20100110（rebuild——RETARGET 新织入面＋PickerScreen0110 首战；验收加「SP 态背包键不误伤」项）。
