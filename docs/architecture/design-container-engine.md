# design-container-engine — 通用创造容器引擎（4A-2b 批，b1.6.6 首靶）

> 状态：**批准 2026-12-14；引擎首靶实跑通＋4C 切引擎回归双靶通**（b1.6.6 r06：installed via rl＋engine shell opened
> items=197/maxOffset=16×3＋零 VerifyError 零绘制异常，见 [run-record](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4-b166-r06/run-record.md)；
> 实跑勘正＝du.a 四参面 (slotId,button,shift,player) 无 stateId——§3 containerClick 行按此读。
> 4C（2026-12-14）＝0130/0223 切 engine 键全表，无包装代形态首跑即中：engine shell opened
> items=43/maxOffset=0 双窗＋0223 二开二闭缓存路活证＋零 FAILED，见
> [phase4c-20100130](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4c-20100130/run-record.md)／
> [phase4c-20100223](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase4c-20100223/run-record.md)；
> b1.7.3 接入面静态对照表随 0223 窗落盘＝「引擎接入点＝当年手抄接入点」逐项命中）。
> **2026-12-15 语义改判注记**：本卷权威面收敛＝**创造盘 GUI 层**（b1.8 纯语义源不变）；各锚 wear 层
> 名义由「b1.8 语义」改判＝**12w17a/1.3.1 系增量**（b1.8 原生照常耗耐久，wiki History 对榫＋案卷 §9.2 勘正）；
> 飞行/放置不消耗回植面另见 [design-phase5.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-phase5.md)。
> 上位纪律＝AGENTS.md「织入纪律」「锚表纪律」「创造盘语义权威分层（戒律）」；
> 取证母本＝考古案卷 [minecraft-creative-mode-0.30-to-alpha-decay-analysis.md](file:///E:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md) §9.5；
> 语义真源＝b1.8 语料 [GuiContainerCreative.java](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/GuiContainerCreative.java) ＋ [ContainerCreative.java](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/ContainerCreative.java)；
> 接入面样本＝[CrGuiCreative.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrGuiCreative.java) ＋ [CrContainerCreative.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/CrContainerCreative.java)（移植面权威案例，非语义 oracle）。

## 0. 动机与形态裁定

现行容器盘＝逐版编译期桩树（src-0130／src-0223＋stubs 二批）：每加一版＝新源文件＋新桩树＋build.ps1 新段＋
AnchorSmokeTest 扩表。与 AGENTS.md 锚表纪律（「每版只产锚 JSON＋实跑」）相悖，且 b1.7.3 批已实证跨代形状级漂移
（drawScreen 参数数、canTake 签名、Slot ctor 形参表、槽表宿主类、光标宿主类皆变——改名不可填）。

**裁定（用户 2026-12-13，方案一）**：创造盘语义收敛进单一 `CreativeContainerCore`（纯 Java，零混淆名编译依赖）；
各代接入形状由锚表 `containerRefs` 全量声明；运行时 ASM 按表生成薄壳类挂载。新批次＝只产锚 JSON＋实跑。

## 1. 语义权威分层（戒律落点逐条抄锚）

Core 常数回 b1.8 真源（行号＝语料实物）；分页面按用户勘正语义（非 b1.8 原式——原式系真源在册缺陷，
Cr*/0130/0223 变体皆失真活例，AGENTS.md 戒律；r02 实跑用户截图定案）：

| 语义 | b1.8 真源锚 | Core 取值 |
|---|---|---|
| 窗体 176×208 | GCC L17 `ySize=208`；CC L50 槽面推 xSize=176 | 176/208 |
| 供给区 8 列×9 行 @(8+18c, 18+18r) | CC L48-52 `col+row*8` 双环 | COLS=8/ROWS=9 |
| 热键栏 9 槽 @(8+18i, 184) | CC L54-56 | 同 |
| 标题 "Item selection"@(8,6) 色 4210752 无阴影 | GCC L94 | 同（无阴影重载按代际表选） |
| 背景纹理全幅 (0,0,176,208) | GCC L162-168（allitems.png） | agent jar 内置 /gui/cr_creative.png 切片（资产豁免在册）；失败回落平涂 0xC0555555→0xC02A2A3A |
| 滑块纹理 (0,208,16,16)，绘位 (left+154, top+17+(int)(145·scroll)) | GCC L159（(i10-i8-17)=145） | 同 |
| 拖拽命中区 (left+155, top+17) 14×162；scroll=(my-(top+25))/146 钳 [0,1] | GCC L128-152 | 同 |
| 滚轮每格步长＝1/可滚行数，钳 [0,1] | GCC L99-119 | 步长＝1/maxOffset（勘正式） |
| 页填充行级 idx=col+(row+off)·8 | CC L74 | idx=slot+offset·COLS（同式） |
| **分页语义（用户勘正）** | CC L66 原式 `size/8-8+1`＝末 scroll 越界 1~2 空行；GCC L110 单页除零 | **maxOffset=ceil(size/COLS)-ROWS；≤0＝单页禁滚（滚轮/拖拽 no-op）；offset=round(scroll·maxOffset)** |
| 点击语义（供给槽）：空光标→copy 堆（shift→满堆）；同 id 左+1/右−1（≤1→null）；异 id→光标丢弃；空格→no-op | GCC L31-57 tmp 支 | 同；上限＝代际 maxStack 面（锚表声明） |
| 供给显示栈 count=1 | CC L33/38/43 | 同 |
| allowUserInput=true | GCC L15 | 同 |
| 非创造态关屏回落生存盘 | GCC L20-24 updateScreen 支 | 引擎侧＝ENTRY 换轨分路（盘内不覆写，差异在册） |
| 窗外点击丢弃光标 | GCC L63-80 | **不入本批验收面**（Cr* 先例＝窗内空点不丢弃防滚条误丢，差异记 run-record） |

## 2. 架构三层

```
CreativeContainerCore（新，com.creativeredo.agent，纯 Java＋反射，零混淆名编译依赖）
  ├─ 语义：布局/分页/点击/拖拽/滚轮/纹理/回落（§1 全表）
  ├─ 触面：全部经锚表 containerRefs 名表＋反射缓存（setAccessible，Java8 无模块封锁）
  └─ 状态：per-shell 实例（scroll/dragging/prevDown/pageOffset/b18Skin），Core 侧 IdentityHashMap 或壳字段
ShellFactory（新，运行时 ASM）
  ├─ 输入：Anchor.l2ContainerRefs 全量表；输出：4 型薄壳字节（按 mode 裁剪）
  ├─ 挂载：sun.misc.Unsafe.defineClass(bytes, guiContainer.getClassLoader(), null PD)
  │   ——单 loader 制（harness -cp 实证）；壳落 com.creativeredo.agent 包（签名域隔离，承 b1.7.3 CrRelocate 教训）
  └─ 纪律自检：只造新类，不动既有类结构（织入 2 无关）；壳体内**零直接链接**时代成员——
      默认包成员直接链接跨包不可达（tw.b 包私有先例），一切字段读写/方法调用走 Core 反射面。
既有织入面（AnchorTransformer 零新增种别）
  INSTALL/HURT/CLICK/TARGET/GATE/ENTRY/WHEEL 全复用；CSLOT 仅无包装 Container 代（0130/0223，无 doClick 覆写路）保留。
```

### 2.1 薄壳四型（生成规格）

| 壳型 | 父/接口（锚名） | 覆写面 | 转发 |
|---|---|---|---|
| Gui 壳 | extends `guiContainer`，implements `CreativeClickSink` | ctor(`containerCtorParam` 型)→super 或 super(null 占位)；`bgHook(F)V`；`fgHook()V`；`drawScreen(IIF)V` 仅当 `dragPoll="drawScreen"` | Core.onBackground/onForeground/onDrawScreen；creativeClick/creativeWheel→Core |
| Container 壳（有 `containerClass` 代） | extends `containerClass` | ctor()→super；`doClick` desc 全参→`Core.onClick` ARETURN；`canInteract`→iconst_1；`dragEvent`→RETURN 空体 | Core 反射面 |
| Slot 壳 | extends `slotClass` | ctor=slotCtorDesc 原参表→super；`canPlace`→iconst_0 IRETURN | 槽位/库存反射读 |
| Inventory 壳 | implements `invIface` | `invMethods` 表逐方法→Core 静态（size/get/getCount/set/name/limit/changed/useable，多余方法＝保守默认体） | 页偏移状态挂 Core |

生成器＝`ClassWriter(COMPUTE_MAXS)`＋`ClassWriter` 帧零插入（新类自产码，无 StackMapTable 债）；类名
`com.creativeredo.agent.CrShell_<verSan>` 系（`$Gui/$Container/$Slot/$Inv` 嵌套名）。缓存＝按 versionKey 记忆
Class 引用，重复开盘零重生成。

### 2.2 接入改造（PickerHooks/ContainerScreens）

- `containerRefs.engine:true` ⇒ `PickerHooks.doOpenScreen` container 支换道 `ShellFactory.open(mc, arg1, anchor)`：
  造 Container 壳（如需）→ 造 Inventory 壳 → Core.init 铺槽（addSlot 反射面）→ 造 Gui 壳（containerCtorParam
  实参＝`containerClass` 声明型反射 ctor）→ display。缺省（无 engine 键）＝现路（编译期盘类）不动＝天然回归对照。
- ENTRY/WHEEL 织入键制式不变（entryMethod/shapeHost/shapeNew/screenField/wheelCall）。
- 0130/0223 切引擎回归＝其锚表 containerRefs 补 engine 键＋§3 新键（编译器 --reconcile 产表），盘类保留为对照组。

## 3. containerRefs 引擎键表（schema 增量——全落 Map，Anchor.java 零改）

既有键（不动）：guiContainer, slotClass, slotCtorDesc, invIface, stackClass, blockClass, clickMethod,
carriedField, screenField, wheelCall, bgHook, fgHook, drawScreen, supplyList, pickerBase, displayMethod,
shapeHost, shapeNew, rebuildRefs{tmField, tmLoadMethod}。

新增键（b1.6.6 首用；0130/0223 切引擎时补登）：

| 键 | 语义 | b1.6.6 预钉（本窗 javap -p 实证，转正前 --reconcile 复跑） |
|---|---|---|
| `engine` | true＝换道 ShellFactory | true |
| `containerClass` | 槽表宿主 Container（缺＝无包装代，CSLOT 路；容器系自 indev 连续——用户裁定 2026-12-14） | `du`；`containerSlotsField:"e:Ljava/util/List;"`；`containerAddMethod:"a:(Lgn;)V"` |
| `containerCtorParam` | Gui ctor 形参型 | `"Ldu;"` |
| `guiFields` | Gui 字段名表 | `width:"a:I", height:"i:I", container:"j:Ldu;", screenW:"c:I", screenH:"d:I", mc:"b:Lnet/minecraft/client/Minecraft;", font:"g:Lse;", allowUserInput:"f:Z"` |
| `slotFields` | Slot 字段名表 | `x:"a:I", y:"b:I", slotNumber:"c:I", inventory:"e:Lls;"`（ctor 赋值序待 -c 终审） |
| `slotCanPlace` | 放置闸（覆写返 false） | `"b:(Liw;)Z"` |
| `invMethods` | IInventory 全表→语义映射（生成器按表覆写） | `size:"a:()I", get:"d_:(I)Liw;", getDec:"a:(II)Liw;", set:"a:(ILiw;)V", name:"c:()Ljava/lang/String;", limit:"d:()I", changed:"y_:()V", useable:"a_:(Lgq;)Z"` |
| `containerClick` | doClick（覆写＝创造全接管） | `"du|a|(IIZLgq;)Liw;"` |
| `containerCanInteract` | 交互门（覆写→true） | `"du|b|(Lgq;)Z"` |
| `containerDrag` | 拖分派（覆写→空体，b1.8 CC L85 空覆写同式） | `"du|a|(Liw;IIZ)V"` |
| `carriedGet`/`carriedSet` | 光标宿主（beta＝InventoryPlayer 方法面；indev/infdev＝GUI carriedField 反射面并存：0130 h.l／0630 hj.l 实证；a1.1.2＝GUI 无光标字段，切引擎时走影子光标形态） | `"iu|i|()Liw;"` / `"iu|b|(Liw;)V"` |
| `playerInventoryField` | EntityPlayer→InventoryPlayer | `"gq|c|Liu;"` |
| `stackCtorItem`/`stackCtorBlock` | ItemStack ctor 面 | `"(Lgk;)V"` / `"(Lun;I)V"`（count 字段 `a:I`、id 字段 `c:I`） |
| `stackMaxMethod`/`stackCopyMethod` | 满堆上限/复制 | `c:()I` / `k:()Liw;`（-c 终审） |
| `guiTexRect`/`guiGradient`/`guiDrawString` | Gui 绘制方法面（默认包不可直链＝反射名表） | `tw|b|(IIIIII)V` / `tw|a|(IIIII)V` / `se|b|(Ljava/lang/String;III)V`（重载语义 -c 终审） |
| `renderEngineField`/`texGetMethod` | 纹理通道（beta＝Minecraft.p:jf；Indev＝tmField/tmLoadMethod 路并存） | `"p:Ljf;"` / `b:(Ljava/lang/String;)I` |
| `supplyMode` | 供源形态 | `"itemsList"`（`gk.c:[Lgk;` 自遍历 1 起非空，承 b1.7.3 spec §3 条款 5）；0130/0223＝`"blockList"`（Session 谱 supplyList） |
| `dragPoll` | 拖拽轮询钩位 | 预钉 `"bgHook"`（0223 制式）；备选 `"drawScreen"`（Cr* 制式）——实跑窗定夺 |
| `mouseEventHook` | 屏级事件泵鼠标法覆写（beta `cy.e()V`＝`while(Mouse.next())f()` 先抽干队列＝runTick 吞轮换装死路，r07 勘正；dWheel≠0 分页消费＋吞事件，＝0 透传 super） | `"f:()V"`（本窗 -c cy.e/f 实证） |

## 4. b1.6.6 靶面（本窗实物核在，转正前逐槽终审）

- 实物三态＝原始（F1 索引行 [version-index.md L369](file:///E:/4k/github-projects/minecraft-verification-analysis/indexes/version-index.md)「有对应jar，为原始版本」；F2 本窗实算 SHA1=`F95FE05711D09553CA2A9089F981741C13D6B8C4` 对榫；F3 语料 src-minecraft-beta-1.6.6＋client.tiny 在册）。
- **L1**（承 b1.7.3 制式，字母全异独立钉）：`nx`=PlayerController（`b:Z` 旗标 public、`a:Lnet/minecraft/client/Minecraft;`）、`pf`=PlayerControllerTest（ctor `(Lnet/minecraft/client/Minecraft;)V` 活、`b(gq)V` 九格回填、`d()Z`——Creative 整删活证＝tiny 无 Creative 行）、`oo`=SP、`xb`=MP；主类 `c:Lnx;` 控制器字段、`h:Lda;` thePlayer、`r:Lcy;` currentScreen、`f:Lfb;` world、`k:Lgp;` session、`p:Ljf;` renderEngine、`W:I`（leftClickCounter 位待 -c 终审）；免伤链 `gq|a|(Lsi;I)Z`＋`lo|a|(Lsi;I)Z`（lo.Y=health 同 b1.7.3 字母）；injectMethods＝PUTFIELD `Minecraft.c` 全 jar 扫描（待产，b1.7.3 三件先例＝IntegratedServer/SP 世界流/NetClientHandler）；CLICK 早修（Test ctor b=true 短路支在否＝待 -c）；TARGET＝`pt.a(F)V` instanceof pf 门（待 -c 形核）。
- **L2（本批主靶＝引擎首验收）**：ENTRY＝`net/minecraft/client/Minecraft|k|()V` 键分支指令对 `NEW tz/DUP/ALOAD0/GETFIELD h:Lda;/INVOKESPECIAL tz.<init>:(Lgq;)V/INVOKEVIRTUAL a:(Lcy;)V`（本窗 -c @777-789 实证，hasF2 双跳无 F3＝0130/0223 同构）；WHEEL＝同法 @363 `Mouse.getEventDWheel` 读点换装 stealWheel（本窗实证，热键栏滚选＝吞轮活证）；盘类＝引擎薄壳（§3 表）；SP 回落＝原生 tz。
- **wear**：`iw` 耐久面（`d:I` private 本窗实证；damageItem 挂点字母待 -c 形核，b1.7.3 `iz.a(ILsn;)V` 代际漂移先例——beta 面疑 `(I)V` 或 `(Llo;Lgq;)V` 族）；damage-tag 窗 (20100130, 20100131-2244] 罩 b1.6.6＝适用（案 §9.2 必做条款）。
- 实跑验收面＝0223 制式全套：L1 特权六项＋造盘开屏＋72 槽布局＋取给（空光标/同 id 增减/异 id 丢弃/shift 满堆）＋分页（多页滚动＋单页 no-op）＋拖拽滑块＋关屏回落＋SP 不误伤＋wear 免耐久＋攻击（TARGET 形在则验）。

## 5. 回归矩阵

| 靶 | 路 | 判定 |
|---|---|---|
| b1.6.6 | 引擎（首靶） | §4 验收面全过＝引擎转正 |
| in-20100130 | 切引擎（containerRefs 补登） | 与现编译盘同屏同交互＝等价；CSLOT/WHEEL 织入面不变 |
| in-20100223 | 切引擎（同上） | 同上；r01-r03 验收面复跑 |
| b1.7.3 Cr* | 接入面静态对照（非实跑） | 引擎键表 vs Cr* 手抄面逐项 diff 表落 run-record：`id.a/i/j/f/c/d/g`＝本表同位、`ji.b(String)I`＝texGetMethod 先例、`sj.b`＝guiDrawString 先例、doClick 覆写＝containerClick 先例——验证「引擎接入点＝当年手抄接入点」 |

## 6. 不做与边界

- 不做全反射通用渲染重写（基类 drawScreen 循环槽表画堆/悬停/光标/tooltip＝白送面，Cr* 实证同于 ia）。
- 不动 AnchorTransformer 种别表（零新增织入种）；不新增 stub 树段（build.ps1 本批零改或仅资源行）。
- 不做 b1.7.3 切引擎实跑（其签名件＋L3 路制式不同，接入面对照即止）；不做窗外丢弃、shift 转背包（Cr* 增补支非 b1.8 真语义，Phase 5 议题）。
- 不分发官方 jar；纹理仅 /gui/cr_creative.png 豁免切片（AGENTS.md 资产条款）。

## 7. 风险登记

| 风险 | 缓解 |
|---|---|
| 反射热路径开销（每帧绘制入口） | 名表→Field/Method 缓存 per anchor 一次解析；绘制面每帧 ≤ 十余次反射调用，Java8 内联可受 |
| ia 基类 drawScreen 是否画光标堆（无 carried 字段代） | 基类经 iu.i() 读＝壳写 iu.b() 后天然可见；实跑窗光标跟手性入验收项 |
| beta 键分支门形（options 键位索引 `z.r.b:I`）与 0130/0223 hasF2 双跳差异 | entrySwap 形状断言按锚 shapeHost/shapeNew 复跑，不符整类作废（现机制零改） |
| Unsafe.defineClass 在 -cp 单 loader 形态 | 与 CrRelocate 同 loader 前提，harness 实证制式；失败回落＝日志＋原生 tz（Phase 0 纪律） |
| 0130/0223 切引擎回归破坏已验收面 | engine 键缺省＝现路，切与不切两锚表形态并存，逐锚开关 |
