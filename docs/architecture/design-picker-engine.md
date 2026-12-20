# design-picker-engine — picker 代选块屏表驱动化（5H 立项，吸收 0110/0111/0122/1231 四叶）

> 状态：**四靶关账（5H，2026-12-20：1231 r03 首靶转正；0110/0111/0122 对照窗全过＝engine:true 复跑关账，
> run-record 落 integrations/attic/out/phase5h-0122-r02/）。§2.2 识别面＋织入终审已定版。**
> 议题池（用户裁定 2026-12-20）：~~0110 两腿~~＝**已销账**（5H-i 两腿批，
> run-record 落 integrations/attic/out/phase5i-0110-legs-r01/：flyRefs/placeRefs 产线并入＋实跑目验通过）。
> 立项＝用户裁定 2026-12-19（「先吸收 0124-1 的两个选项，连 picker profile 一起立项」）；
> 开工前置＝design-5f0f-engine-indev.md 收口（2d7b17e 已闭环，容器引擎三层可作样板）。
> 上位戒律＝AGENTS.md「代际盘语义」（0.27～0124 前＝picker 语义）＋「盘严格语义一致」＋锚表纪律。

## 0 动机

picker 代四叶全为手盘类（`PickerScreen0110`／`PickerScreen0122`／`PickerScreen1231`，0111 复用 0110 叶）：
图标阵＋点击＝pickBlock 直写热键栏，**无光标、无槽态机、无 IInventory**——与容器引擎的
「槽表＋光标＋infiniteClick」壳模型从根上不同形，故 5F-0f 不吃它们。本卷立 **picker profile**：
四叶共同语义收敛进单一 `PickerCore`（零混淆名编译依赖），接入形状由锚表 `pickerRefs` 声明，
运行期 ShellFactory 生成屏壳。此后 picker 代新靶＝只产锚＋实跑。

## 1 picker 实物形普查（在册实证摘要）

| 面 | 0110／0111 | 0122 | 1231 |
|---|---|---|---|
| 屏基座 | `b/g`（shapeNew `b/q`） | `b/i` 壳 | `c/m` 壳 |
| 图标制式 | 等轴块立方（RenderBlocks＋terrain bind，GuiInventory 方块支同径） | 手绘立方（drawIcons 实证） | 立方（c/o 母形） |
| 供源 | `Session` static List（supplyList 锚键） | 同谱 | `Session.allowedBlocks` |
| 直写面 | `InventoryPlayer.mainInventory[id]`＋`selected` 槽号 | 同制 | `a/b/b/c` 栈系同制 |
| 点击泵 | 屏基座点击法（final 者＝CSLOT 式守卫织入；非 final 者＝壳覆写） | 同左 | 同左 |
| hover/标题 | "Select block"@(8,6) 4210752（picker 字面＝本代真语义，**勿与 container 代 "Item selection" 互抄**） | 同 | 同 |

共同语义常数（b1.8 前进口面，逐项回案卷 §1.6/§1.7 抄真源）：8×9 图标阵（各代行列/间距有差＝表键）、
点击＝把该块写进当前选中热键栏槽（复制新栈、无堆叠无光标）、数字键换选中槽随原生 HUD。

## 2 架构（复用容器引擎三层，新增一 profile）

```
PickerCore（新，com.creativeredo.agent，纯反射零混淆名）
  ├─ 语义：网格布局/滚动分页（各代 picker 分页制不同＝表键声明，0110 系滚轮支在册）/
  │        点击直写/图标渲染（立方支＝renderBlocks/terrain 既有反射面复用；2D 支＝items.png 备选）/
  │        标题/选中槽高亮
  ├─ 触面：锚表 pickerRefs 名表＋Field/Method 缓存（Core 同款 MC_FIELDS 制）
  └─ 状态：per-shell（scroll/selected/prevDown/skin 回落）IdentityHashMap
ShellFactory 扩展
  ├─ genPickerShell：extends `pickerBase`，覆写可覆面（draw/click/key 按 final 性裁剪）；
  │   final 面＝CSLOT 同式守卫织入复用——**终审＝零新种别，见 §2.2**（四靶覆写面全非 final）
  └─ 挂载/缓存/loader 制式＝容器引擎既规（Unsafe.defineClass＋单 loader＋versionKey 记忆）
PickerHooks.doOpen：`pickerRefs.engine:true` ⇒ ShellFactory.openPicker 优先，null 回落 l2NewScreen 硬叶
```

### 2.2 ASM 识别面（5H 终审定版，2026-12-20）

**两层识别分工**：

1. **版本识别（产锚）＝anchor_gen.py group_P 扩产 `pickerRefs` 键组**——判据与 group_P 母形同源
   （pickerBase 五形键识别已在产：屏基座＝字段区恰 1×main/2×int/1×List/1×Z/1×font＋四法面；
   pickerRefs 增量键＝基座字段名表＋基座/父链静态助手三元，逐键盲推，任一键多候选＝整层不登＝宁缺）。
   产线＝jar→draft→冒烟门→抽查窗→转正（AGENTS.md 锚登记双路②）；**存量四靶（0110/0111/0122/1231）
   ＝双路①人工回案卷抄锚**（键值＝stubs/stubs-5g javap 对齐面，本批在册）。
2. **织入识别（运行期）＝零新增种别**——picker 代屏基座 `a(II)V`（drawScreen）／`a(III)V`（mouseClicked）
   皆非 final 可覆写（四叶编译期直链覆写＝实物活证；stubs 成员面与 javap 逐项对齐在册），
   引擎薄壳＝extends 基座＋覆写转发 PickerCore，**不进 AnchorTransformer**（无新织入种别＝
   StackMapTable 戒律天然零涉——生成码直线无帧债，同容器薄壳制式）。入口换道复用既有 **RETARGET**
   种别（四锚 retargetMethod 在册已织），本批运行期唯一增量＝`PickerHooks.doOpen` 的
   `pickerRefs.engine` 换道支（同 5F-0f containerRefs.engine 制式）。

**pickerRefs 键表定版**（对 §2.1 草案的收敛：`grid`/`title`/`iconMode`/`fontFace`/`wheelPage`
不入表——四叶关账形逐常数同形（9 列×24px、(c/2−108,d/2−60)、面板/hover/标题/图标全常数），
语义常数收进 `PickerCore`（本代真源＝§1 普查表关账形）；表只留**接入形状面**，代差出现再表化）：

| 键 | 语义 |
|---|---|
| `engine` | true＝换道（缺省＝现硬叶＝天然对照/回退；生成器不产，转正批手工加） |
| `screenMc`／`screenWidth`／`screenHeight` | 基座字段面 `name:desc`（宽高＝声明序第一/第二 int） |
| `inputFlag`／`screenFont` | 基座 boolean／font 字段 `name:desc` |
| `drawHook`／`clickHook` | 基座覆写面 `name:desc`（＝a:(II)V ∥ a:(III)V，冒烟验在位） |
| `rectHook`／`textHook` | 绘图助手静态三元 `owner\|name:desc`（声明宿主＝基座父链 b/j ∥ b/l ∥ c/a） |
| `baseCtor` | 基座无参 ctor 形（薄壳 super 直链面，缺省 `()V`） |
| 复用键 | `pickerBase`/`displayMethod`/`supplyList`/`rebuildRefs` 全组（既有 L2 键零新抄） |

**1231 合并批（L1 instanceof 改造）**：flagField 灭失负事实在册（可读源 PlayerController 无旗标，
形态面＝类身份）→ `CreativeRedoHooks.allocate` 写旗面加 null 守卫（flagField 缺＝跳写，
install 幂等门 L47 `creative.isInstance(cur)` 本就是类身份制＝零额外改造）；CLICK 种别的
flagField 读面对 1231＝clickMethod 不登天然零触。放置腿负事实（placeRefs 不登）不变。

### 2.1 pickerRefs 键表（schema 草案，首靶 0110 预钉）

| 键 | 语义 |
|---|---|
| `engine` | true＝换道（缺省＝现硬叶＝天然对照/回退） |
| `pickerBase`／`pickerCtorDesc` | 屏壳父类与 ctor 形 |
| `grid` | `"cols:rows:ox:oy:pitch"` 网格常数（各代差异全表化） |
| `drawHook`／`clickHook`／`keyHook` | 覆写面名表；final 者改织入宿主 `weaveHost` 键 |
| `iconMode` | `"cube"`（RenderBlocks 路）∥ `"flat"`（items/allitems 2D 路） |
| `supplyList` | 供源（既有 L2 键复用） |
| `hotbarWrite` | 直写面：`inventoryField`＋`stackArrayField`＋`selectedField`（rebuildRefs 既有三键复用） |
| `title` | 字面/位/色（"Select block"@(8,6) 4210752＝本代真源，禁 container 字面进口） |
| `fontFace` | 无阴影腿名（guiDrawString 复用） |
| `wheelPage` | 分页制式键（0110 系滚轮支在册；无＝不织） |

## 3 验收与回归

- **等价对照制**：每叶切引擎＝引擎盘 vs 已关账手盘**同屏同交互逐项 diff**（渲染＋功能双对齐，
  AGENTS.md 盘戒律）；关账靶（0110/0111/0122）切引擎须复跑原验收面，**不切不重测＝存量例外在册**。
- 1231（待 instanceof 改造批）＝picker 引擎首靶候选——改造需求与本引擎建设合并排产，省一轮实跑窗。
- 四叶硬叶类全部转正后仍保留为对照组（同 0130/0223 编译盘待遇），下批再议清理。
  **5H-i 已执行清理（用户裁定 2026-12-20）**：七死叶（PickerScreen0110/0122/0124/1231/0130＋
  CreativeContainer0130/0223）＋隔离编译树＋孤儿 stubs 全删，七锚摘 newScreen，doOpen/doOpenScreen
  加 null 守卫＝引擎唯一路；清理后 build＋28 锚冒烟＋jar 零死叶类全绿（见 commit）。

## 4 边界与红线

- **第零形态两件（0.0.18a/0.0.19a）默认关不变**（AGENTS.md 红线）——picker 引擎不对两件产壳，
  除非用户口令激活＋裁定「游标→存储跨越线」名义。
- 不做跨代互抄：picker 形不得当 0124 后蓝本，container 形不回植 0124 前靶。
- 不动 b1.8 语义权威分层；picker 代盘面语义回各代原生实物（本代自造语义＝§1 普查表），
  **非 b1.8 进口**——与容器引擎的语义来源分层不同，案卷引用须分开。
- AnchorTransformer 若新增 PICK 织入种别＝织入纪律 1 帧制式逐宿主核（v50+ 件版本门控在册条款同样适用）。

## 5 排产

1. 5F-0f 收口后开工（引擎骨架 ghostSlot/slot 旁门两增量先闭环）。
2. 首靶＝1231（与 instanceof 改造批合并）→ 0110/0111 → 0122。
3. 每靶＝产 pickerRefs 锚键（anchor_gen 扩组）→ 冒烟 → 实跑对照窗 → 转正。
