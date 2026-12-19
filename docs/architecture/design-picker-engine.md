# design-picker-engine — picker 代选块屏表驱动化（5H 立项，吸收 0110/0111/0122/1231 四叶）

> 状态：**立项草案（用户裁定 2026-12-19：「先吸收 0124-1 的两个选项，连 picker profile 一起立项」）**。
> 开工前置＝[design-5f0f-engine-indev.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-5f0f-engine-indev.md) 收口（引擎骨架先闭环）。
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
  │   final 面＝CSLOT 同式守卫织入复用（AnchorTransformer 新增 PICK 种别或复用 CSLOT 判据——设计终审）
  └─ 挂载/缓存/loader 制式＝容器引擎既规（Unsafe.defineClass＋单 loader＋versionKey 记忆）
PickerHooks.doOpen：`pickerRefs.engine:true` ⇒ ShellFactory.openPicker 优先，null 回落 l2NewScreen 硬叶
```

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
