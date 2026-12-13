# Phase 2 锚 5 实跑记录 — in-20100130（Indev 试点：L2 入口换轨＋DMG 伤害闸旁路首织）

> 验收对象：design-0130.md（本窗取证案）§5 条款；spec [phase2-l2-picker.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase2-l2-picker.md) 盘语义沿用
> 日期：2026-12-13 ｜ 结果：**全项 PASS（r6 终版，用户口令「通过」）**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Indev 20100130（原始件 785518B＝考古仓登记值；三态核查过） |
| JAR SHA1 | `C871E820D5356B88B3AD854789162F8B9227C80C`（harness 闸门 `staged jar OK (SHA1 match)`） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix(26.12-attic.9) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version in-20100130 --sha c871e820… --out out/phase2-in-20100130-r6 --timeout 900` |

## 识别与转换（r6 终版四点）

- `MATCH in-20100130` → **`WROTE net/minecraft/client/d (2)`**＝INSTALL（构造器尾）＋ENTRY（runTick `d.f()V` 背包键分支 @633-648 指令对换发 `ContainerScreens.open`）；**`WROTE net/minecraft/client/a/d (1)`**＝TARGET（`a(F)V` @756 instanceof+IFNE 吞对换 POP，实体 MOP 解锁）；**`WROTE net/minecraft/a/b/d (1)`**＝DMG（`a(Entity,int)V` 早退 `return` 换发「受害者==World.w ? return : 进伤害段」）。
- 本锚＝**L2 入口换轨首例**：0110 的 RETARGET 现靶（控制器 `openInventory`）0128 起灭失⇒改织主类键分支，复用 3B/3C ENTRY 种别、匹配件 L3→L2 回退（[AnchorTransformer.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/AnchorTransformer.java) entrySwap 一次定源）。
- 新屏 [PickerScreen0130.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/PickerScreen0130.java) 抄 0110 盘（布局/常数/渲染序全同＝0.30 语义），基类＝0130 GuiScreen `b/j`（字体 `b/l`、渐变助手 `a(IIIIII)V` 沿超类 `b/m` 解析＝JVMS 5.4.3.3，stubs 合并形 [b/j](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/client/b/j.java)＋新 [b/m](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/client/b/m.java)/[b/l](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/client/b/l.java)）。
- SP 不误伤：`creativeActive=false` ⇒ ContainerScreens 回落原生 `b/a/d`（l2EntryGui 反射）。

## 实机行为（用户 r3～r6 逐轮实跑确认）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | I 键开重建盘 | PASS | 日志 `rebuilt picker opened (com.creativeredo.agent.PickerScreen0130)` |
| 2 | 点击落格＋供给不受限 | PASS | 名单读 `net/minecraft/client/l.a`；写 `mainInventory.a[selected]` |
| 3 | 普通方块左键瞬破 | PASS | 基类 `c/a.b(III)Z` 直删；基岩门疑点消解（见勘正③） |
| 4 | 打猪/羊掉血 | PASS | **TARGET＋DMG 成对**（见勘正②）；免伤保留（玩家受害者仍早退） |
| 5 | HUD 记形 | 形证 | 心/气泡隐、热键栏/准星/物品照常画（勘正①） |
| 6 | 退出 | PASS | r6 全量日志零 CreativeRedo 异常栈 |

## 勘正链（r1→r6，三案全钉回锚表 notes）

- **① HUD「全隐」误推（用户指认「结论又错」）**：树证 GuiIngame `shouldDrawHUD()` 闸只包心/气泡段（L53-98 闭合），热键栏框/物品/准星/版本号在闸外——与 0110 同款教训（只查门存在、未查闸覆盖）。0130 与 0110 差异仅＝本代调用侧健在（0110 零调用）。
- **② 攻击面两阶段误判（r4 摘 TARGET→r5 仍不行→r6 成对恢复）**：`EntityLiving(a/b/d).a(Entity,int)V` 实物早退形 `getfield c(worldObj)/getfield x(survivalWorld)/ifne 伤害段/return`——官方 `c/c.onWorldChange` 置 `survivalWorld=false` 关掉全世界伤害系统（免伤即此闸，案卷 §3.5 闸体新证）。r4 误判「解锁无调用方」摘 TARGET；r5 实证 DMG 单织无效（实体 MOP 永不写⇒clickMouse 不进攻击支）；r6 定案 **TARGET（写 MOP）＋DMG（放伤害）成对**。用户裁定＝0130 创造态实体应可打（b1.8 语义回移，同皮肤轴裁定族）。「实体挡身后方块」非缺陷：树 L219 `f8<f21` 仅实体更近才置 pointedEntity＝原版遮挡语义。
- **③ 基岩门方向误读（design §1 末行疑点消解）**：clickMouse @280 `if_acmpeq 446(return)`＝bedrock 跳过、普通方块→clickBlock，与树 L411 一致；`r.p` 实证＝bedrock（id7/硬度999/抗性6e6）。design 窗「实物方向相反」系误读 if_acmpeq 落点。
- **④ I 键失效（r1 VerifyError）**：`PickerHooks.gameLoader()` 引用 `PickerScreen0110.class` 常量在 0130 运行期触发其验证（0110 盘父 `b/g` 在 0130 jar 系无关 final 类）⇒`Cannot inherit from final class`，换轨路全哑。修复＝加载器改取 `PickerHooks` 自身（同系统类路径单加载器），换轨路对 0110 类零触碰。
- **⑤ 冒烟两处补形**：TARGET 宿主归属勘正（@530/@756 系 `a/d.a(F)V` 体内，`d(F)V` 止于 @144）；`fieldExists` 改沿超类链（`g/a.M` 系 EP 声明继承面，GETFIELD owner 可为子类）。

## 证据文件

- `game-stdout.log` / `game-stderr.log`：r6 终版全量输出（MATCH／三处 WROTE／rebuilt picker opened 行齐全，零异常栈）。
- 逐轮目录 `phase2-in-20100130`（r1）`-r2 … -r6`（同级）保留迭代现场；r1＝VerifyError 现场，r4＝摘 TARGET 反证，r5＝DMG 单织反证。
- 原始日志含账户名行，不随日志入库；本记录走 `git add -f`。

## 结论

锚 5（0130）验收通过，证据分级 **A**——重建路线仅引用在册件（`b/j`、`b/m`、`b/l`、`l.a`、`b/a/d`、ItemStack 链、RenderBlocks/TextureManager/RenderHelper）。
新资产两枚入谱：**L2 入口换轨（ENTRY-on-runTick）形状母本**＋**DMG 伤害闸旁路种别**（survivalWorld 闸族 0131～0223 同谱版本可复用）。
Phase 2 至此五锚（c0.30-c／c0.30-s／1223-1459／0110／0130）全过。

**r7 制式裁定（用户指认＋实证）**：0130 原生背包屏 `b/a/d extends b/a/h(GuiContainer) extends b/j`——0124-2 容器制已全面在位，本批盘形（抄 0110＝0.30 语义）系**工程便利试点非时代对齐**；用户裁定 0130 收口制式＝**容器形（0124+ 形制）**，容器批接续（b/a/h＋Slot 协议取证）。本记录与锚表保留 picker 批全链证据（换轨/DMG/勘正五案不因制式切换失效）。

---

# 容器批实跑记录 — in-20100130（r7～r8b：0124+ 容器形创造盘收口）

> 验收对象：design-0130c.md（容器协议取证案）；蓝本＝[CrGuiCreative](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrGuiCreative.java)／[CrContainerCreative](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrContainerCreative.java)
> 日期：2026-12-13 ｜ 结果：**c7 全项 PASS（用户口令「c7通过」）**

## 实装面

- 锚表 L2 `mode="container"`＋containerRefs 九件（五件盘直链＋r8 四件织入面）；新盘 [CreativeContainer0130](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/CreativeContainer0130.java)（176×208＋内置 b1.8 切片 `/gui/cr_creative.png` SHA1 钉 `db39eaa7…`＋8×9 供给@8,18＋热键栏@184＋标题/滚动条/滑块 Cr* 同位）；stubs 六件（[b/a/h](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/client/b/a/h.java)/[b/a/e](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/client/b/a/e.java)/[a/b](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/a/b.java)/[a/c/i](file:///e:/4k/github-projects/CreativeRedo/java/agent/stubs/net/minecraft/a/c/i.java)/r＋b/l、Mouse 扩面）。
- **CSLOT 织入**（新种别）：`h.a(III)V` 首插守卫 `PickerHooks.containerClick(this,x,y,button)⇒return`——供给槽点击由盘类 infiniteClick 仲裁（空光标 copy 1／同 id 左+1·右−1／shift 满堆／异 id 丢弃），热键栏/窗外透传基类态机；形状验证＝体内 GETFIELD 光标字段。
- **WHEEL 织入**（新种别）：`d.f()V` 的 `Mouse.getEventDWheel` 读点换装 `stealWheel(this.o, wheel)`——盘在位⇒分页消费＋热键栏不动；与 ENTRY 同宿主＝kind 逗号复合链式包装（AnchorTransformer 首现）。

## 迭代链（c1→c7）

| 窗 | 结果 | 勘正 |
|---|---|---|
| c1 | 开屏 OK 但盘形＝picker 渐变高窗盲抄 | 用户指认「盲抄」→重写贴 Cr* 母本（c1 形制作废） |
| c2/c3/c4 | 空转（无 I 键输入，零异常） | — |
| c5 | Cr* 形开屏 OK；左键整组 64 | 用户指认「一组不对」→**三判翻案**：①`h.a()V`＝关屏一次性回写非每帧 tick（b/a/d 同形＝关屏还合成料）；②鼠标泵＝`b/j.e()`（f() 系键盘泵）；③滚轮 runTick 全局吞为热键栏滚动。0130 态机实物钉死：合并支只「光标→槽」向，**无 +1 递增支**⇒CSLOT/WHEEL 两织入入表 |
| c6 | CSLOT 命中但 `IllegalAccessError: h.l` ×N | **h.l 实物＝private**（承前「皆 protected」误记翻案，javap 字段区钉死）⇒光标改反射按类型定位（h 声明面唯一非 static ItemStack 型字段） |
| c7 | **六点全过** | 连点递增/右键递减/shift 满堆/异 id 丢弃/滚轮分页热键栏不动/拖条翻页＋ESC 回写 |

## 裁定与后续

- **r8b（用户裁定）**：供给面维持 `l.a` 精选名单（static 初始化逐块手点，本窗 javap 实证）——「新加入块不自动入表」＝时代原生语义非缺陷；**补齐官方未覆盖面的新方块（1223 前）＝Phase 5 议题**，本批不做；用户追记：该议题与「剔除已有物品的方块形态」不冲突——剃＝Infdev＋Alpha＋Beta 三阶段全表扫描路列表中的隐藏方块（非本锚 l.a 精选名单面），补齐与剔除各管一代，Phase 5 并行处理。
- 显示栈 count=1 贴母本；SupplySlot.canTake=false 双保险（CSLOT 已拦，基类放置/合并路仍死）。
- 新资产入谱：**CSLOT 点击仲裁＋WHEEL 偷轮两种别**（0124+ GuiContainer 同谱版本可复用）＋同宿主复合种别织入机制。

## 证据

- 逐窗目录 `phase2-in-20100130-c1 … -c7`（同级）：c1＝盲抄现场，c5＝整组 64 现场，c6＝IllegalAccessError 现场，c7＝终版全量日志（MATCH＋四处 WROTE（d 计 3＝INSTALL/ENTRY/WHEEL 复合）＋container opened 行，零异常栈）。
- 原始日志含账户名行，不随日志入库；本记录走 `git add -f`。
