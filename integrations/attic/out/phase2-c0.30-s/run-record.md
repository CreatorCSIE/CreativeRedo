# Phase 2 锚 2 实跑记录 — c0.30-s（allocate 纯切模式，picker 随类体零织入）

> 验收对象：spec [phase2-l2-picker.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase2-l2-picker.md) §2 锚 2／§6
> 日期：2026-12-13 ｜ 结果：**全 PASS（含 HUD 项 v5 勘误口径）**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Classic c0.30-s（原始件；`d/a` 无 `<init>`、全 jar 0 构造、主类 `<init>` 只 new d/c＝剥构造器窗口对偶件） |
| JAR SHA1 | `619ea74c6d0ae5c0125d1e31e299105e100139ab`（＝案卷 §6 钉值，本窗实测一致） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix(26.12-attic.6) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version c0.30-s --sha 619ea74c… --launch-method ClassicMpWithSaving --out out/phase2-c0.30-s --timeout 900` |

## 识别与转换

- `MATCH c0.30-s` → `transformer registered` → **`WROTE com/mojang/minecraft/l (1 method(s))`**（主类 `<init>` 尾插 INSTALL）→ **`c0.30-s: Creative installed via com.mojang.minecraft.l (allocateInstance+manualFields)`**。
- 注入面＝Phase 1 现码复用（allocate d/a＋手写基类 a=mc/b=true，`d/b.a` protected final 经 fieldOf 层级遍历实证可写）；picker 侧零织入（spec §3 条款 2）。

## 实机行为（用户实跑确认「正常，s 正常切入创造」）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | B 键开选择盘 | PASS | 切 d/a 后原生 BlockSelectionScreen 即开＝模式与 picker 一体恢复 |
| 2 | 点击落格写当前格 | PASS | 原生 `Inventory.replaceSlot(I)V` 随类体 |
| 3 | 供给不受库存限制 | PASS | 空手照取；瞬破/免伤随类体（同 Phase 1 锚 1 口径） |
| 4 | HUD 时代形态 | PASS（勘误定稿） | 用户报「热键栏还在」→ 本窗实物复核：主类 l 零调用 `d/b.b()Z`；唯一调用侧 `e/m.a(FZII)V` offset 284 门 10 列心/气泡循环；`d/a.b()Z`＝false ⇒ **热键栏照画、心/气泡不画**＝官方原生创造同款形态。spec §6 原括注「热键栏不画」系旧误推残留，已改 v5 勘误（承 Phase 1 调用侧勘误口径） |
| 5 | 退出 | PASS | 自行退出无击杀；日志零 CreativeRedo 异常栈 |

## 证据文件

- `game-stdout.log` / `game-stderr.log`：全量输出（MATCH／WROTE l／installed via allocate 行齐全）。
- 原始日志含账户名行，commit 时脱敏或不随日志入库。

## 结论

锚 2（allocate 纯切模式）验收通过，证据分级 **A**；HUD 项产生 v5 勘误（spec §6 锚 2 行已改）。
下一步：锚 3 in-20091223-1459（native 复用，GuiCreativeInventory=d/o）。
