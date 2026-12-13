# Phase 2 锚 4 实跑记录 — in-20100110（picker 重建，RETARGET 首战）

> 验收对象：spec [phase2-l2-picker.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase2-l2-picker.md) §2 锚 4／§4／§6
> 日期：2026-12-13 ｜ 结果：**通用四项＋重建面全 PASS（r15 终版，用户裁定「观感不错，按这个收口」）**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Indev 20100110（原始件；选择盘类 1231 已死，案卷 §1.6/§3.1 → 重建路线） |
| JAR SHA1 | `A0B58472EBF12F7E562B09B8A51DCB4CACC57005`（＝案卷钉值；harness 闸门 `staged jar OK (SHA1 match)`） |
| Java 运行环境 | JDK 1.8.0_202 |
| Agent | CreativeRedo ＋ legacyfix(26.12-attic.6) ＋ l10n 共存 |
| 启动通路 | `launch-smoke.cjs --version in-20100110 --sha A0B58472… --out out/phase2-in-20100110-r15 --timeout 900` |

## 识别与转换

- `MATCH in-20100110` → transformer 注册 → **`WROTE net/minecraft/client/d`（L1 注入，1 法）＋ `WROTE net/minecraft/client/c/c`（L2 RETARGET，1 法）**；`Creative installed via net.minecraft.client.d (allocateInstance+manualFields)`。
- RETARGET 织入体＝`c/c.a()V` 法体整体替换为 `PickerHooks.openPicker(self, "in-20100110")`（只改方法体，织入 2 合规；形状验证＝体内 `new b/q` 指令健在后才改写）。
- 新屏 `PickerScreen0110 extends net/minecraft/client/b/g`（stubs 编译路线 a，spec §7 裁定）；混淆名全读锚表 `L2.rebuildRefs`，代码零硬编码分支。

## 实机行为（用户 r2～r15 逐轮实跑确认）

| # | 检查项 | 结果 | 备注 |
|---|---|---|---|
| 1 | 背包键（默认 KEY_I）开**重建盘** | PASS | 不再弹生存背包 GuiInventory；日志 `rebuilt picker opened (com.creativeredo.agent.PickerScreen0110)` |
| 2 | 点击落格＋关屏 | PASS | `mainInventory[selected]=new ItemStack(id)`＋原生关屏路（ESC 同径）；0110 已入 ItemStack 时代，写入即得 1 枚（堆叠语义归 Phase 3） |
| 3 | 供给不受生存库存限制 | PASS | 名单读 `net/minecraft/client/j.a`（Session.registeredBlocksList），空手照取 |
| 4 | SP 控制器在位不误伤 | PASS | 生存态 `c/c.a()V` 不被调用＝天然隔离，背包键行为不变 |
| 5 | 退出 | PASS | 日志零 CreativeRedo 异常栈（`picker icon/light-on/supply FAILED` 行零出现） |

## 视觉勘误链（r2～r15，全钉 [PickerScreen0110.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/PickerScreen0110.java) 注释）

- **v5** 用户裁定：图标＝0.30 语义方块渲染（terrain.png＋RenderBlocks），推翻「ID 数字」口径。
- **v6** 布局抄 0.30-c 盘类（9 列×24px、原点 c/2-108,d/2-60、命中区、hover 1.6 倍）。
- **v7** 图标配方照抄 1223 `GuiCreativeInventory` 循环体（translate 格原点直移＋scale10＋translate(1,0.5,8)＋rotX210/rotY45；绘制序 面板→hover→标题→图标）。
- **v8** 标题居中勘误（0110 `a(i,String,III)V` 法体居中，x 传 c/2）。
- **v9→v10** 全屏渐变遮罩被否（要 1223 亮世界形）→撤销。
- **v11 暗幕根因**：drawIcons 尾裸 `glEnable(GL_LIGHTING)` 而 LIGHT0 未开→下帧世界均匀变暗；修复＝收尾回 GuiIngame 每帧基线态。
- **v12** 图标物品光照（push/rotX180/`RenderHelper.b()V`/pop＋NORMALIZE；收尾 `c.a()V` 全关）＝三面明暗 OK。
- **v13** hover 框移出光照段（平面四边形法线背对固化光向＝漫反射 0 只剩环境光→发灰）。
- **v14 面板常数勘误**：v6 抄录 `0x90000000→0xC0000000` 系误读——c0.30-c 实物 jar `e/d.a(II)V` javap ldc 实证 **`-1878719232/-1070583712`＝`0x90050500→0xC0303060`（黑→深蓝）**，0.30 非混淆树同值互证；纯黑底实跑观感＝灰幕。
- **v15（终版）** hover 常数同 javap 实证 **`-1862270977/-1056964609`＝`0x90FFFFFF→0xC0FFFFFF`（半透明白）**——用户裁定鲜蓝改回原生白＝语义一致。

## 证据文件

- `game-stdout.log` / `game-stderr.log`：r15 终版全量输出（MATCH／两处 WROTE／rebuilt picker opened 行齐全，零异常栈）。
- 逐轮目录 `phase2-in-20100110-r2 … -r15`（同级目录）保留迭代现场。
- 原始日志含账户名行，不随日志入库；本记录走 `git add -f`。

## 结论

锚 4（rebuild）验收通过，证据分级 **A**——重建路线不依赖任何 1231 已死类（仅引用在册件：`b/g`、`j.a`、ItemStack 链、RenderBlocks/TextureManager/RenderHelper）。
Phase 2 四锚（c0.30-c／c0.30-s／1223-1459／0110）至此全过。
