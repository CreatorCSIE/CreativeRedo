# design-5f0f — 引擎吸收 0124-1（初代容器 profile：ghostSlot 光标＋Slot 非 final 旁门）

> 状态：**已实施关账（用户裁定 2026-12-19 立项；r01 窗发现盘内误丢坑（§2 坐标制式补录＝案卷 §3c
> 5F-0f 条⑤），r02 修复目验「通过」＝in-20100124-2119 引擎化转正；run-record 落
> integrations/attic/out/phase5f0f-in-20100124-2119-r01／-r02）**。
> 上位案卷＝[design-container-engine.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-container-engine.md)（本卷＝其 §3 键表＋§2.1 壳型的增量，不推翻既有两 profile）；
> 语义戒律＝AGENTS.md「盘严格语义一致」「代际盘语义」（0124 起＝container 语义）；
> 实物基线＝5F-0e 批本窗 javap 全案（[drafts/5g/PROGRESS.md](file:///e:/4k/github-projects/CreativeRedo/drafts/5g/PROGRESS.md)＋锚
> [in-20100124-2119.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100124-2119.json)）。

## 0 动机（数据化戒律兑现）

5F-0e 手盘叶 `PickerScreen0124`（src-5g）＝受控违例：盘语义住编译期叶子、体内硬编码混淆名
（b/s∥b.j∥a/b∥a/d/e），锚表只做选叶子分派——与 design-container-engine §0「新批次＝只产锚
JSON＋实跑」相悖。本批把初代容器形态吸收进引擎，此后 container 代（0124 起）新靶零手盘类。

## 1 0124-1 实物形基线（5F-0e 窗 javap 实证，勿重查）

- `b/s`＝GuiInventory extends `b/i`：`a`=xSize/`i`=ySize/`j`=List slots/`l`=**private Slot 光标（槽引用非栈！）**；
  `a(II)V` drawScreen public final、`a(III)V` 点击 protected final、`b()`/`b_()` protected 可覆写、
  `a(CI)V` key final（ESC 内建）；槽绘制 private `a(a.b,III)V`＝painter（含 count>1 角标＋@42
  「空栈且槽号>50→items.png 盔甲占位」支＝本代特有雷，见 §3）。
- `b.j`＝Slot **final 类**（引擎 Slot 壳不可生成）：`a`=slotNumber/`b`=xPos/`c`=yPos public；
  `a(II)Z`＝绝对坐标自减 isAtCursorPos；`a(b.j)V`＝双方 setInventorySlotContents 互换。
- `a/b`＝IInventory **五法**（无 limit/changed/useable）：`a()I`／`a(I)La.d.e;`／`a(II)La.d.e;`／
  `a(ILa.d.e;)V`／`b()Ljava/lang/String;`。
- `a/d/e`＝ItemStack：`a`=stackSize/`c`=itemID；ctor `(I)V`／`(II)V`。
- 宿主类 **major 52**（mod 件 Java 8 编译）＝CSLOT 改分支织入须 COMPUTE_FRAMES 版本门控
  （AGENTS.md StackMapTable 戒律，5F-0e r07/r08 活证，引擎路同受益——织入面在 AnchorTransformer 非壳内）。

## 2 引擎增量 A：`carriedBackend:"ghostSlot"`

现状引擎假设原生光标＝ItemStack 字段（beta＝carriedGet/Set 方法面；无包装代＝carriedField 反射面）。
0124-1 无栈型光标——`l` 是 Slot 引用 ⇒ 新增影子光标后端（design-container-engine §3 carriedGet 行
「a1.1.2＝GUI 无光标字段，切引擎时走影子光标形态」预记条款的首兑现）：

- Core.State 加影子光标面：`carriedId/carriedCount`（int 对，零新类字段依赖）。
- **ghost Slot**＝`new b/j(gui, cursorInv壳, 0, 0, 0)` 写入基类 `l` 字段——借基类 drawScreen 原生光标
  绘制路（位置/盖层/光照/count 角标全白送，5F-0e r10 ghost 制式实证）；cursorInv＝每格包装库存的
  1 槽形态（`a(0)`＝按影子态造新栈，`a(I,stack)` 吞）。
- **全拦截点击**（关键差异）：native 后端下 clickSink 热键栏/窗外返 false 透传基类态机——ghostSlot
  后端**不可透传**（基类态机＝槽引用互换语义，非 b1.8）：
  - 供给格命中＝现 clickSink infiniteClick 语义不变；
  - 热键栏命中＝Core 直读写玩家库存 IInventory 面（空落栈释放／同 id 合并余量留光标／异 id 换栈／
    右单个；5F-0e r12/r13 勘正链语义全收）；
  - 窗外＝丢弃光标（不丢地）；
  - 基类 `l` 恒由 ghost 占据＝原生互换路永不自触（CSLOT 守卫返 true 即达）。
- 关屏 onClose＝影子清零（既有键复用）。

## 3 引擎增量 B：`slotSubclassable:false`（Slot 壳旁门）

- 生成器跳过 Slot 壳型；供给槽＝**原生 `b.j` 实例＋每格 SupplyCell 包装库存**（生成 Inv 壳加
  `crIdx` 字段＋`(I)V` ctor，`invGet` 按 state+idx 取——母本拷贝制，**禁直返共享栈**＝
  0130 r02 增数 bug 根修教训，Core.invGet copyStack 同式）。
- **槽号恒 0**：绕 painter @42 盔甲占位支（空栈且槽号>50 触发，本代特有——0130 GuiContainer 无此支）；
  块索引走列表下标双通道（5F-0e r13 实证制式）。
- 热键栏 9 槽＝原生 `b.j`＋真实 InventoryPlayer（implements a/b）直挂，槽号 0-8 原义。

## 4 containerRefs 键增量（0124-1 预钉，转正前 --reconcile 复跑）

| 键 | 值/语义 |
|---|---|
| `engine` | true（换道，RETARGET 路见 §5） |
| `carriedBackend` | `"ghostSlot"`（缺省＝`"native"`＝现行为，b1.6.6/0130/0223 零回归） |
| `slotSubclassable` | `false`（缺省 true） |
| `guiContainer` | `net/minecraft/client/b/s`；guiFields：width `a:I`／height `i:I`／slots `j:Ljava/util/List;`／carried `l:Lnet/minecraft/client/b/j;`／screenW `c:I`／screenH `d:I`／mc `b`／font `g` |
| `slotClass`/`slotCtorDesc` | `net/minecraft/client/b/j`（final）／`(Lb/s;La/b;III)V` |
| `clickMethod` | `net/minecraft/client/b/s|a|(III)V`（CSLOT 宿主，rebuild 态注册条件已随 5F-0e 放宽） |
| `invIface`/`invMethods` | `net/minecraft/a/b` 五法表：`size:"a:()I", get:"a:(I)La/d/e;", getDec:"a:(II)La/d/e;", set:"a:(ILa/d/e;)V", name:"b()Ljava/lang/String;"`（无 limit/changed/useable＝表驱动裁剪既有机制） |
| `stackClass`/`stackCtorId`/`stackFields` | `net/minecraft/a/d/e`／`(I)V`／`count:"a:I", id:"c:I"` |
| `bgHook`/`fgHook` | `"b:()V"`／`"b_:()V"`（标题 "Item selection" 无阴影腿走 fgHook，5F-0e r11/r12 定版） |
| `supplyMode` | `"blockList"`（Session `k.a` 43 块） |
| `playerInventoryField` | `net/minecraft/a/b/c|b|(La/b/c/b;)V` 三跳既有锚面复用 |

## 5 接入改造（RETARGET 路换道——本批唯一引擎外改动）

0124-1 开屏路＝RETARGET（`c/c|a|()V` 织入→`PickerHooks.doOpen`），非 ENTRY 换轨。现 `doOpen`
只走 `Class.forName(l2NewScreen)` 硬叶——增：`containerRefs.engine==true` ⇒ 先 `ShellFactory.open(...)`，
失败返 null 才回落 `l2NewScreen` 叶（手盘 `PickerScreen0124` 保留＝对照组，同 0130 编译盘待遇）。
ShellFactory.open 需收 RETARGET 语境（无 ENTRY 实参 inventory——玩家库存自 Core.init 三跳取，
既有 playerInventory 反射面复用）。

## 6 回归矩阵

| 靶 | 判定 |
|---|---|
| b1.6.6／0130／0223 | 锚无 `carriedBackend`/`slotSubclassable` 键＝缺省行为逐字节等价（生成器分支只在键在位时开）；三窗实跑抽查 |
| 0124-1 | 引擎盘 vs 手盘 r13 同屏同交互对照（渲染一致＋功能一致双对齐＝AGENTS.md 盘戒律）；目验面＝5F-0e 全套（连点+1/shift 满堆/右−1/异 id 丢弃/热键栏三分/窗外丢弃/全 72 可点/标题无阴影无乱图） |
| AnchorSmokeTest | 新键断言入表；29 锚全 PASS 门不变 |

## 7 风险登记

| 风险 | 缓解 |
|---|---|
| ghost Slot 写基类 `l` 后，基类点击态机若仍被某路自触（CSLOT 守卫 miss） | 守卫＝方法首插恒 RETURN（final 法体不可再弯）；isAtCursorPos 命中制与 clickSink 换算同式（r13 实证） |
| SupplyCell 每帧新栈＝GC 压力（72 格×每帧） | 5F-0e 手盘同制实跑无感；引擎沿用，异常再议缓存 |
| RETARGET 路换道影响 0110/0111/0122/1231（同 doOpen 宿主） | 只在 `engine:true` 开新支——四叶锚无此键＝零变化 |
| v52 宿主织入 | 5F-0e 版本门控 COMPUTE_FRAMES 已在册，引擎不新增织入种别 |

## 8 边界

- 不做 picker 代吸收（另卷 [design-picker-engine.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-picker-engine.md)）。
- 不删手盘叶（对照组建制保留；AGENTS.md 数据化戒律＝**增量禁新增**，非清算存量）。
- 不动 b1.8 语义常数表（design-container-engine §1 权威不变）。
