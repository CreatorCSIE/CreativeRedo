# design-phase5 — 语义改判与回植扩展（批准制草案）

> 状态：**批准 2026-12-15（用户口令「批准 Phase 5 规划，按顺序开工」）——开工序＝5B→5C→5F→5G**。上位裁定＝AGENTS.md「创造语义权威分层（2026-12-15 改判）」
> ＋「范围红线·真源准入」；案卷落点＝考古案 [§9.2 勘正块](file:///E:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md)；
> wiki 对榫＝minecraft.wiki/w/Creative History（浏览器抓取 2026-12-15：b1.8-pre＝飞行在位、
> 无中立/耐久行；b1.9-pre5＝怪中立；12w17a＝无限耐久）。

## 0 改判纪要（为何 Phase 5）

旧「恢复」自述与红线「不做飞行注入」自相矛盾：创造盘对 b1.6.6 前本就是 b1.8 进口件。
边界重立＝**每一处语义可溯源（真源版本＋类/法/行级实物锚），禁自创**；b1.8 基座回植＋
后代增量逐项在册。用户第一优先级裁定：**飞行＋放置不消耗＝Phase 5 首靶**。

## 1 权威层定版表

| 语义 | 真源 | 实物锚 | 对全靶性质 | 状态 |
|---|---|---|---|---|
| 创造盘 GUI | b1.8 | 案卷 §9.5 GCC/CC 全表 | 回植 | ✅ 引擎三代形闭环 |
| 免伤 | b1.8 | `EntityPlayer.attackEntityFrom` disableDamage 闸（虚空支旁路在册不实现） | 回植 | ✅ 六靶在位 |
| **飞行** | **b1.8** | [PlayerCapabilities](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/PlayerCapabilities.java) 四旗标＋[EntityPlayerSP L144-173](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/EntityPlayerSP.java#L144-L173) 双击跳；语料普查仅 b1.8 家族在位 | **机制回植** | 5C |
| **放置不消耗** | **b1.8（实物钉，wiki 无行）** | [PlayerControllerTest.sendPlaceBlock L49-53](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/PlayerControllerTest.java#L42-L56) save/restore 形（[ItemBlock L63](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/ItemBlock.java#L46-L70) 本体无创造门＝扣堆在 Item 层、抵消在控制器层；MP [L174-179](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/PlayerControllerMP.java#L166-L180) 旗标同形） | 回植 | 5B |
| 无限耐久 | 12w17a（1.3.1 系） | damage-tag 案 §2 引入窗 | 增量 | ✅ 已实现——名义改判（b1.8 原生照常耗） |
| 怪物中立 | b1.9-pre5 | wiki History 行 | 增量 | 5E 可选待裁 |
| 1.3.1 形态盘 GUI | 1.3.1 | 取证源在册（2026-12-15）：[minecraft-release-bug-analysis](file:///E:/4k/github-projects/minecraft-release-bug-analysis) 仓 `minecraft-client/1.3.1.jar`＋`temp/index/1.3.1/` 三表（classes/members/strings）；盘类坐实＝`aqm`（串面 `/gui/creative_inv/`＋`/gui/allitems.png`＋`inventory.binSlot`＋`getEventDWheel`＋Tab 列表遍历）＋**搜索同 jar 坐实（用户勘正 2026-12-15，我前判「无迹」撤回）**：`qf`＝ItemGroup 13 枚枚举含 `search`/`search.png` 条目，`aqm` 法面 `enableRepeatEvents`＋`ArrayList`＋`contains/remove/clear/append`＝搜索过滤机制——**形制＝Category 分页签＋搜索同体出生** | Addon 另立项；**搜索面裁定＝暂不移植，可行性待证据钉**（前置盘点：各代文本输入控件面〔种子/改名编辑框先例逐代〕＋物品名来源面〔getItemName/翻译键〕＋键泵 focus 制式——难度实证后再裁做否） |
| 瞬破 | 0.30 原生 | 案卷全时线 | 原生在位 | ✅ |

## 2 5B 放置不消耗（首靶之一）

- **机制定版**：b1.8 形＝控制器层 save/restore（非 Item 层加门）——回植按同形：各代
  「放置分派点」（`sendPlaceBlock`/`useItem` 调用位混淆名）注 save/restore 对（记
  stackSize＋damage→调 use→回写）。**副产品在册**：同罩 useItem 期损耗（b1.8 实物同形）；
  挖掘 clickBlock 路另册不动。
- **取证预案**（逐锚 javap -c）：钉各代放置分派宿主＋形参表（0130/0223＝controller 支或
  player 右键支，Infdev/Alpha＝ItemInWorldManager 谱前身，b1.6.6/b1.7.3＝Test 件覆写面）。
- **锚键预案**（containerRefs 外新表 `placeRefs`）：`placeHost:"类|法|desc"`、
  `stackSizeField`、`stackDamageGet/Set`（方法面或字段面，逐代声明）。
- **织入种**：候选新种 `PLACE`（法体 use 调用位前后包 save/restore）——AnchorTransformer
  种别表扩充，走织入纪律 1（ASM 识别＋Javassist 插入）。
- **验收面**：创造态连放同堆 N 次 count/damage 不变；生存态零回归（creativeActive 门）；
  六靶各一窗。

## 3 5C 飞行回植（首靶之二）

- **真源形制**（b1.8）：四旗标（disableDamage/isFlying/allowFlying/canPlace）＋
  EntityPlayerSP 双击跳翻转（jump 边沿＋tick 窗计时）、`allowFlying&&!jump` 沉降支、
  落地自动退飞（L164-165）。操控＝双击跳，无中键支（b1.8 制式）。
- **旗标宿主**：旧代无 PlayerCapabilities 类＝**agent 影子状态**（织入纪律 2 静态 Map，
  per-player）；creativeActive ⇒ allowFlying 恒真（本仓无「禁飞创造」形态，在册差异）。
- **注入面**（逐锚取证预案）：各代玩家 tick 宿主（onUpdate/onLivingUpdate 混淆名）＋
  输入 jump 位＋onGround/motY 字段面。**锚键预案** `flyRefs`：
  `flyHost:"类|法|desc"`、`jumpInputField`、`onGroundField`、`motYField`、`playerTickGate`。
- **分批**：5C-1＝beta（b1.6.6/b1.7.3，玩家类面最接近 b1.8，先通制式）；
  5C-2＝Infdev/Alpha/Indev（三代形状级漂移各自钉）。
- **验收面**：创造态双击起飞/再双击降落/落地退飞/关屏（回生存）即禁飞坠落；生存零回归。

## 3b 5F 覆盖扩段 b1.8～1.0.0＝只做特性回扩（用户裁定 2026-12-15 双条）

- **定性**：段内工作面＝**特性回扩 only**——把后代创造特性选择性前移进来，每项回扩须单独
  真源在册＋用户裁定，**不做整体看齐、不重构原生面**。
- 段内靶＝b1.8／b1.9-pre1～pre5／1.0.0：**盘＋飞行＋免伤原生在位＝零回植**；首批回扩候选＝
  **无限耐久（12w17a→全段）**（wear 织入制式直接沿用——damageItem 宿主各类自 0131 连续在册，
  锚表逐版登记）；**怪物中立（b1.9-pre5→pre1～pre4/b1.8）**＝5E 同面回扩候选；
  其余后代特性（1.3.1 分页盘／搜索栏等）＝议题池，逐项待裁。
- 新批锚产线＝只产锚 JSON＋实跑（引擎批已证路线），验收面加「原生盘不退化」一项（agent 织入
  不得触碰原生 creative 盘类）。

## 3c 5G 空窗覆盖批（1231～0124-1，picker｜unwrapped 盘二选一，用户动议 2026-12-15）

- **窗定性**：picker 1231 整类死（案卷 §1.6 L86）＋容器谱系 0124-2 生（§1.7 L116）⇒窗内
  **两形皆无原生承载＝双等价进口**（真源准入合法：picker 真源＝1223 GuiCreativeInventory，
  盘形真源＝Core 现有语义——用户裁定 2026-12-15：**0130 形与 b1.8 形操作无区别，不设形制议题**，
  差异只在引擎键面且已全在册）。
- **技术增量＝第五壳型（全 agent 盘）**：native guiContainer 缺位⇒Gui 壳父＝era Screen 基座，
  Core 自绘网格/光标/tooltip——design-container-engine §6「基类白送面」前提在此窗不成立，
  该条款按窗豁免（渲染原语复用 0110 重建路自绘面，Core 语义/布局/分页/点击零新写）。
- **供源零新键**：`supplyMode:"blockList"`（Session.allowedBlocks 谱，1223～0104 在册案卷 L426）。
- **开工前置取证两项**：①窗内库存形态钉形（int[] 制 vs ItemStack——0110 锚已钉面先对榫，
  1231/0111/0122/0123/0124-1 逐版）；光标堆若无 ItemStack 类＝影子状态（纪律 2 先例）；
  ②Screen 基座绘制面盘点（字体/纹理/鼠标泵字母）。
- 目标构建＝1231/0111/0122/0123/0124-1（0110 已覆盖可补盘形选项）；呈现名义在册＝进口等价物
  （同第零形态 opt-in 门槛条款，红线禁的是未裁默认）。

## 4 5D 议题池（在册不承诺）

供给补齐（1223 前 l.a 未覆盖面）／隐藏块剔除（Infdev+ 全表扫描路）／窗外点击丢弃光标／
shift 转背包／a1.1.2 影子光标形态／第零形态两件（0.0.18a/0.0.19a）opt-in 造盘——
末项门槛三条见 AGENTS.md 红线（default-off 非禁止；启动先裁贴哪件子形态＋进口名义，口令激活）。

## 5 5E 怪物中立（b1.9-pre5 增量，待裁）

现行「怪攻创造玩家但咬不动」＝b1.8 原生行为，真源自洽。若按 1.3.1 全对齐做中立化：
注入面＝各代 EntityCreature 索敌支（setTarget 跳创造玩家）＝新织入族；后代增量非 b1.8 基座，
**做与不做皆在册合法**，等用户裁。

## 6 不做与边界

- 饥饿面（老时代空真）；虚空伤害旁路（b1.8 真语义差异登记不实现）。
- 无真源语义一律不自创（红线总纲）；1.3.1 形态盘 GUI 属另立项 Addon。
- 不分发官方 jar；资产豁免面不变（AGENTS.md）。

## 7 回归矩阵

| 批 | 靶 | 判定 |
|---|---|---|
| 5A | 文档批 | 本卷＋案卷勘正＋AGENTS/README 改判四处互链一致，链接核验 bad=0 |
| 5B | 六锚各一窗 | 放置不消耗＋生存零回归 |
| 5C-1/2 | 六锚分代 | 飞行制式全过＋生存零回归 |
| 既有面 | 每批实跑 | 4C 验收面（installed via/engine shell opened/零 VerifyError）不退化 |
