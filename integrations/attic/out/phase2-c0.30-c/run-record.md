# Phase 2 锚 1 实跑记录 — c0.30-c（picker 原生复用，零织入）

> 验收对象：spec [phase2-l2-picker.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase2-l2-picker.md) §2 锚 1／§6
> 日期：2026-12-13 ｜ 结果：**通用四项＋原生面全 PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Classic c0.30-c（原始件；主类 `<init>` 即 new d/a→putfield a，官方构造点存活） |
| JAR SHA1 | `51bc951530207b538596941a6f353f87dfc24233`（＝案卷 §8 钉值） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix ＋ l10n 共存（**legacyfix 换代 26.12-attic.6**，见退出码观察项） |
| 启动通路 | `launch-smoke.cjs --version c0.30-c --sha 51bc9515… --launch-method ClassicMpWithSaving --out out/phase2-c0.30-c --timeout 900` |

## 识别与转换

- `MATCH c0.30-c` → **`zero-weave baseline (directCtor), no transformer`**——L1/L2 双面零织入，日志无任何 WROTE/异常行（spec §6 锚 1 判据：原生链存活＋零 CreativeRedo 织入日志 ✓）。
- 锚表装载行含本批新锚 c0.30-s（8 枚全载，registry 面正常）。

## 实机行为（用户实跑确认「验了，正常」）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | B 键开选择盘 | PASS | 原生 BlockSelectionScreen（e/d）全链存活，零织入 |
| 2 | 点击目标方块 | PASS | 42 枚硬编码盘（User.creativeTiles）交互正常 |
| 3 | 结果写入快捷栏当前格 | PASS | 原生 `Inventory.replaceSlot(I)V` 落格语义保留（plan §7 验收条款） |
| 4 | 供给不受生存库存限制 | PASS | 空手/无料照取 |
| 5 | 退出 | PASS | 自行退出无击杀；日志零 CreativeRedo 异常栈。**exit -1**（Phase 1 同锚为 exit 0＋`Shutting down...`——本窗 legacyfix 换代 attic.6 后退出路径变化，环境观察项，与本 agent 零织入锚无关） |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（MATCH／zero-weave 行齐全，零异常栈）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库（run-record 走 `add -f`）。

## 结论

锚 1（native）验收通过，证据分级 **A**。
下一步：锚 2 c0.30-s（allocate 纯切模式——切 d/a 后 B 键开原生盘＝模式与 picker 一体恢复）。
