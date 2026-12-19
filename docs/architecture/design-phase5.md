# design-phase5 — 语义改判与回植扩展（批准制草案）

> 状态：**批准 2026-12-15（用户口令「批准 Phase 5 规划，按顺序开工」）——开工序＝5B→5C→5F→5G**。
> 批序增补（用户裁定 2026-12-19）：**5F-0f**（引擎吸收 0124-1＝ghostSlot＋slotSubclassable 两 profile 增量，
> [design-5f0f-engine-indev.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-5f0f-engine-indev.md)）
> → **5H**（picker 引擎＝表驱动吸收 0110/0111/0122/1231 四叶，[design-picker-engine.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-picker-engine.md)）；
> 上位戒律＝AGENTS.md「盘路数据化戒律」（增量禁新增手盘叶）。上位裁定＝AGENTS.md「创造语义权威分层（2026-12-15 改判）」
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
| 无限耐久 | 12w17a（1.3.1 系） | 引入窗实钉＝考古案 [§9.2 勘正①](file:///E:/4k/github-projects/minecraft-verification-analysis/minecraft-creative-mode-0.30-to-alpha-decay-analysis.md)（damage-tag 案 §2＝字段起源节）；闸形母本＝1.3.1 实物 `ri.a(ILjv;)V`@51-68 | 增量 | ✅ 已实现——名义改判（b1.8 原生照常耗）；**5F-1 落段（2026-12-16）＝b1.8～1.0.0 十一靶 nativeGate 锚在册（strategy=L1-native，GATE 织入 native/legacy 分派），逐靶实跑窗 13/13 随 5F-2 批同窗关账（2026-12-18）** |
| 怪物中立 | b1.9-pre5 | 实物钉形（2026-12-16，5F-2）＝可读源 [World.java L2577-2593](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/World.java#L2577-L2593) func_40473_b(DDDD)→EntityPlayer 圈体 `!capabilities.disableDamage` 过滤（实体版 func_40480_b L2573-2575 纯委托；EntityMob.findPlayerToAttack 调实体版＝单咽喉）；b1.8 同形无闸＝负证（[World.java L2438-2452](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/World.java#L2438-L2452)） | 增量 | ✅ 5F-2 落段（2026-12-16）＝NEUTRAL 织入实装、回扩 8 靶在册（§5）；逐靶实跑窗 13/13 全关账（2026-12-18） |
| 1.3.1 形态盘 GUI | 1.3.1 | 取证源在册（2026-12-15）：[minecraft-release-bug-analysis](file:///E:/4k/github-projects/minecraft-release-bug-analysis) 仓 `minecraft-client/1.3.1.jar`＋`temp/index/1.3.1/` 三表（classes/members/strings）；盘类坐实＝`aqm`（串面 `/gui/creative_inv/`＋`/gui/allitems.png`＋`inventory.binSlot`＋`getEventDWheel`＋Tab 列表遍历）＋**搜索同 jar 坐实（用户勘正 2026-12-15，我前判「无迹」撤回）**：`qf`＝ItemGroup 13 枚枚举含 `search`/`search.png` 条目，`aqm` 法面 `enableRepeatEvents`＋`ArrayList`＋`contains/remove/clear/append`＝搜索过滤机制——**形制＝Category 分页签＋搜索同体出生** | Addon 另立项；**搜索面裁定＝暂不移植，可行性待证据钉**（前置盘点：各代文本输入控件面〔种子/改名编辑框先例逐代〕＋物品名来源面〔getItemName/翻译键〕＋键泵 focus 制式——难度实证后再裁做否） |
| 瞬破 | 0.30 原生 | 案卷全时线 | 原生在位 | ✅ |

## 2 5B 放置不消耗（首靶之一）

- **机制定版**：b1.8 形＝控制器层 save/restore（非 Item 层加门）——回植按同形：各代
  「放置分派点」（`sendPlaceBlock`/`useItem` 调用位混淆名）注 save/restore 对（记
  stackSize＋damage→调 use→回写）。**副产品在册**：同罩 useItem 期损耗（b1.8 实物同形）；
  挖掘 clickBlock 路另册不动。
- **取证定版（本窗 2026-12-15 七锚 javap 实物，回植定性坐实）**：b1.6.6/b1.7.3 原生 Test 件
  **无 sendPlaceBlock 覆写**（tiny 全表负；save/restore 形系 b1.8 始见）＝对全七靶皆机制回植。
  分派面三代形：

| 靶 | placeHost | 调用形（callShape） | 被换 INVOKEVIRTUAL | 扣堆位 |
|---|---|---|---|---|
| b1.6.6 | `nx\|a\|(Lgq;Lfb;Liw;IIII)Z` | useItem（receiver=stack） | `iw\|a\|(Lgq;Lfb;IIII)Z` @45-59 法尾 | ItemBlock 本体（无创造门） |
| b1.7.3 | `ob\|a\|(Lgs;Lfd;Liz;IIII)Z` | useItem | `iz\|a\|(Lgs;Lfd;IIII)Z` @45-59 同偏移带 | 同形 |
| a1.1.2 | `hq\|a\|(Ldm;Lcn;Lev;IIII)Z` | useItem | `ev\|a\|(Ldm;Lcn;IIII)Z` @45-59 | 同形（il/ia 无覆写负活证） |
| inf-0630×2 | `aw\|a\|(I)V`（clickMouse，两版 aw.class 字节全等） | useItem | `hw\|a\|(Lgi;Lfe;IIII)Z` @308 全类唯一 | 同形（@285 原生 save stackSize 制式活证） |
| in-20100223 | `net/minecraft/client/d\|a\|(I)V` | onItemUseZ（receiver=Item） | `net/minecraft/a/b/i\|a\|(Lnet…k;Lnet…g;IIII)Z` @538 唯一 | ItemBlock `--stackSize` |
| in-20100130 | `net/minecraft/client/d\|a\|(I)V` | onItemUseV（0130 返 V） | `net/minecraft/a/c/h\|a\|(Lnet…i;Lnet…f;IIII)V` @394 唯一 | 同位；**无 itemDamage 字段**（damage-tag 0131 才生＝stackDamageField null） |

  覆写面负活证：beta 双靶 oo/pf（0130/0223 的 c/c・d/c Creative）无放置覆写；xb/xk MP 覆写
  仅委托 super（可读源 L141-144 活证）＝单宿主罩全链。
- **锚键定版**（layers 新表 `placeRefs`，七锚全登）：`placeHost:"类|法|desc"`、`callShape`
  （useItem/onItemUseV/onItemUseZ）、`useMethod:"类|法|desc"`、`stackSizeField`、
  `stackDamageField`（0130＝null，余 a/d 字段面）。
- **织入种定版**：新种 `PLACE`＝宿主法体内 placeUse 的 INVOKEVIRTUAL 换发
  `LDC version＋INVOKESTATIC PlaceHooks.<shape>`（栈效同衡；全 ASM 制式同工具链决策，
  AnchorTransformer placeWrap＋shape 不符整类作废）。钩面＝[PlaceHooks.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/PlaceHooks.java)
  三形：`creativeActive` 门（生存直通零回归）＋save/restore 罩（count/damage 字段反射面，
  混淆名全读锚表）。
- **验收面**：创造态连放同堆 N 次 count/damage 不变；生存态零回归（creativeActive 门）；
  七锚各一窗（织入面 WROTE＋零 VerifyError＋4C 验收面不退化；放置行为＝用户目验面）。
- **冒烟**：AnchorSmokeTest 扩 PLACE 断言（宿主法在＋体内 INVOKEVIRTUAL placeUse 健在），
  expect 表七锚各＋1；本窗 build＋11 锚全 PASS。
- **用户实测勘正批（本窗 2026-12-15，两案同根各表）**：
  1. **0130 放置无手臂动画**＝织入语义副作用（非钉位早）：0130 代形＝动画由调用侧
     `stackSize != i13` 变化检测驱动（Minecraft L435 ⇒ `q.a.g.b()V`＝entityRenderer.itemRenderer.
     equipAnimationSpeed），save/restore 罩后调用侧看无变化＝分支灭。0223 无此题（动画由
     onItemUse 返 Z 驱动＝钩透传返回值天然保留）。修复＝形 B 织入加 `ALOAD 0`（mc）透传＋
     placeRefs 三键 `swingMcField/swingIrField/swingMethod`（0130 锚在册），钩内「耗堆发生」
     时补触发同链——b1.8 语义（创造放置有动画且不耗）达成，代形差非语义差。
  2. **0223 盘拾取错块＋异块直替不删**＝clickSink 坐标系错配（CSLOT 引擎代通病，0130 同伏）：
     泵喂绝对坐标，原生 `Slot.isAtCursorPos` 体内先减 `(screenW-xSize)/2,(screenH-ySize)/2`
     再撞相对槽位（0130 b/a/e.a／0223 c/a/g.a 本窗 javap 实证）；引擎 clickSink 拿绝对坐标
     直撞相对槽表＝全体 miss⇒透传基类态机＝swap 语义泄漏（症状全对榫）。修复＝clickSink
     命中环前加同换算（guiFields 四键既有锚面，零新键）；beta 容器代不触（supplyClick 槽号制）。
  两案皆 5B 织入面缺陷，非锚表错钉；重跑窗＝phase5b-r02-<v>。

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
- **验收面**：创造态双击起飞/再双击降落/落地退飞；生存零回归。（r02 勘正：旧线「关屏（回生存）
  即禁飞坠落」系**编造验收**——本 agent `active` 仅 install 置真、会话内无回生存通道，用户指正
  移除；FlyHooks 的 !creativeActive 退飞闸保留为防御支（现不可达），若未来登回生存通道自动生效。）

### 3a 5C-1 定版锚表（本窗 2026-12-15 jar javap 实物收口）

b1.8 真源实物面本窗逐行对榫（可读源）：双击跳翻转＝[EntityPlayerSP L144-151](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/EntityPlayerSP.java#L144-L151)
（jump 边沿基线读在 updatePlayerMoveState **前**＝L112 z1）；操控＝L153-161（sneak −0.15D 先、
jump ＋0.15D 后，同按净零）；落地退飞＝L164-165（super 后 onGround 闸）；重力抵消物理＝
[EntityPlayer L928-937](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/EntityPlayer.java#L928-L937)
（save d9→jumpMovementFactor=0.05→super→motY=d9·0.6，悬停＝净零沉降）；计时递减＝
EntityPlayer L303-304（super 内＝本窗 flyTick 判后自减同窗宽）。调用点＝EntityLiving.onLivingUpdate
L735 INVOKEVIRTUAL（每 tick 单点，b1.6.6 @459／b1.7.3 @459 逐偏移对榫）。

| 键 | b1.6.6 | b1.7.3 | 面 |
|---|---|---|---|
| spTick | da\|o\|()V | dc\|o\|()V | FLYTICK 宿主（EPSP.onLivingUpdate） |
| updateCall | ui\|a\|(Lgq;)V | uo\|a\|(Lgs;)V | flyPre 插点（updatePlayerMoveState） |
| superTick | gq\|o\|()V | gs\|o\|()V | flyTick 前／flyPost 后（INVOKESPECIAL） |
| moveHost | lo\|o\|()V | ls\|o\|()V | FLYMOVE 宿主（EL.onLivingUpdate） |
| moveCall | a_:(FF)V | a_:(FF)V | 调用点（INVOKEVIRTUAL 前后罩） |
| moveMethod／factorCall | lo\|a_\|(FF)V／a:(FFF)V | ls\|a_\|(FF)V／a:(FFF)V | FLYFACTOR 宿主/moveFlying 换发点（r02） |
| movementInputField | a:Lui; | a:Luo; | SP 输入面字段 |
| jumpInputField／sneakInputField | d:Z／e:Z | d:Z／e:Z | MovementInput 旗标 |
| motYField／onGroundField | aQ:D／aX:Z | aQ:D／aX:Z | Entity 物理面 |

负证活证＝本代 da/dc.o 尾 invokespecial EP.o→return 直落（无双跳支、无 PlayerCapabilities 类、
无 jumpMovementFactor 字段——跳力 0.42 硬码）：**机制回植定性坐实**（对 b1.8 家族为回植非新增，
AGENTS.md 2026-12-15 改判条实物面）。

在册差异（b1.8 对照）：①（r02 撤销）旧「无 jumpMovementFactor 字段面＝机动不增强」经用户实测
否决——飞行水平偏慢系核心手感缺件，非可接受代形差。修复＝**FLYFACTOR 织入种**：lo/ls.a_(FF)V
体内 INVOKEVIRTUAL a:(FFF)V（moveFlying 三点＝水/岩浆/陆，本窗 -c 双靶 @21/@159/@376 同构）
系数换发 FlyHooks.flyFactor，飞行态⇒0.05F（b1.8 真源＝EntityPlayer L931 putfield bw=0.05f＋
EntityLiving L551 空支取字段），非飞行直通原值＝零回归；残留微差＝b1.8 水/岩浆支硬码 0.02
不走字段，本钩罩三点＝飞行入水机动 +2.5×（退化态，在册）；②allowFlying≡creativeActive()
（本仓无「禁飞创造」形态）；③虚空支/canPlace/disableDamage 旗标归免伤面（HURT 已在册），
飞行影子只承 isFlying＋计时。
影子旗标＝[FlyHooks](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/FlyHooks.java)
WeakHashMap per-player（织入纪律 2）；织入＝FLYTICK 三点＋FLYMOVE 罩点＋FLYFACTOR 系数换发（[AnchorTransformer](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/AnchorTransformer.java)
形状不符整类作废制式同 PLACE）。离线复核＝双靶四类 WROTE＋javap 四点插位全中
（flyPre@261→update@264／flyTick@474→super@477→flyPost@484／flyMovePre@463→a_@466→flyMovePost@473）。

### 3c 5C-2 定版锚表（本窗 2026-12-15 jar javap＋可读源双榫收口）

旧代形状级漂移逐靶钉表（禁借 b1.6.6 表制）：

| 键 | inf-20100630×2 | a1.1.2 | in-20100130 | in-20100223 |
|---|---|---|---|---|
| spTick | dd\|e\|()V | bi\|j\|()V | client/g/a\|e\|()V | client/g/a\|f\|()V |
| updateCall | gj\|a\|(Lgi;)V | lv\|a\|(Ldm;)V | g/b\|a\|()V（无参） | g/b\|a\|()V（无参） |
| superTick | gi\|e\|()V | dm\|j\|()V | a/b/c/a\|e\|()V | a/c/e/a\|f\|()V |
| moveHost／moveCall | ka\|e\|()V／d:(FF)V | ge\|j\|()V／b:(FF)V | **缺登**（endFix） | **缺登**（endFix） |
| moveMethod | ka\|d\|(FF)V | ge\|b\|(FF)V | a/b/b\|a\|(L…f;L…d;)V（AILiving） | a/c/e\|f\|()V |
| factorCall／owner／slot | a:(FFF)V／缺省 ka／0 | a:(FFF)V／缺省 ge／0 | d:(FFF)V／**a/b/d**／**3** | e:(FFF)V／缺省 a/c/e／**1** |
| jump／sneak | d:Z／**null** | d:Z／e:Z | c:Z／**null** | c:Z／**null** |
| motY／onGround | n:D／u:Z | ao:D／aV:Z | **k:F**／r:Z | **l:F**／s:Z |

代形裁定（本窗实物）：①**Infdev 0630＝beta 制式全同构**（dd.e()V＝@5 update＋@9 super 直落；
ka.e() 重力 n:D @185-211 在 d:(FF)V @270 前＝FLYMOVE 可用；ka.d 三点 @17/@148/@279 各前 ldc
0.02f；1835 逐偏移全对榫）。②**a1.1.2＝唯一 sneak 在位旧代**（lv.e:Z，gd 泵 @93/@103 双写点＝
b1.8 全制式 ±0.15D；bi.j 含 sneak/ySize 支不碍插位对榫）。③**Indev 双靶＝endFix 制式**：
0130 移动泵在 AILiving.a(World,EntityLiving)V（EL.e() @16 entityAI 委派；moveFlying 全 jar
零独立 moveEntityWithHeading 层），0223 收回 EntityLiving.f()V 三点 @271/@401/@530——两支
重力/阻尼线均在 moveEntity **之后**＝FLYMOVE 罩点写回必被覆写 ⇒ `endFix:true`＝flyPost 尾
写回 saved·0.6（saved＝flyTick 操控后 motY）；0130 receiver＝形参 slot3、0223＝this 别名
slot1（本窗三点同槽 javap 实证）⇒ `factorOwner`/`factorRecvSlot` 新锚键。④**sneak 缺件在册**
（0630×2/Indev×2 泵无 sneak 支＝下降操控缺件，双击复按退飞＝唯一沉降通道；禁自创语义，
不进口潜行键）。⑤**Indev 物理全 float**（motionY＝F）⇒ FlyHooks motY 双面分派
（Field.setDouble 对 float 抛 IllegalArgument，本窗 resolve 制式扩）。

冒烟＝11 锚 expect {0,1,0,2,7,8,11,11,12,12,12} 全 PASS（Indev＋2＝无 FLYMOVE 种）；实跑五窗
（[1340](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5c-inf-20100630-1340/run-record.md)／
[1835](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5c-inf-20100630-1835/run-record.md)／
[a1.1.2](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5c-a1.1.2/run-record.md)／
[0130](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5c-in-20100130/run-record.md)／
[0223](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5c-in-20100223/run-record.md)）
织入 WROTE 全中＋`fly backport armed`×5＋零 FAILED/VerifyError；**目验通过（用户活测 2026-12-15，
口令确认 2026-12-16）＝5C-2 闭环**——五靶飞行制式全过＋生存零回归。

## 3b 5F 覆盖扩段 b1.8～1.0.0＝只做特性回扩（用户裁定 2026-12-15 双条）

- **定性**：段内工作面＝**特性回扩 only**——把后代创造特性选择性前移进来，每项回扩须单独
  真源在册＋用户裁定，**不做整体看齐、不重构原生面**。
- 段内靶＝b1.8／b1.9-pre1～pre5／1.0.0：**盘＋飞行＋免伤原生在位＝零回植**；首批回扩候选＝
  **无限耐久（12w17a→全段）**（wear 织入制式直接沿用——damageItem 宿主各类自 0131 连续在册，
  锚表逐版登记）；**怪物中立（b1.9-pre5→pre1～pre4/b1.8）**＝5E 同面回扩候选；
  其余后代特性（1.3.1 分页盘／搜索栏等）＝议题池，逐项待裁。
- 新批锚产线＝只产锚 JSON＋实跑（引擎批已证路线），验收面加「原生盘不退化」一项（agent 织入
  不得触碰原生 creative 盘类）。
- **5F-0a 收口（2026-12-16）**：钉锚生成器 v2＝`tools/shape-matcher/anchor_gen.py` 对已登记
  11 金标准靶逐键回归全等 PASS（非盘面全键＝L1＋wear＋placeRefs＋flyRefs；L2/L3 盘键组留
  5F-0b）；对账留痕 `drafts/5f0a/<version>.md`。锚表纪律改判（生成器＋冒烟全键门＋族内抽查窗
  三件套视同实物取证）已随批落 AGENTS.md。b1.7.3 前全扩批与 b1.8～1.0.0 段产锚自此走生成器产线。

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
  1231/0111/0122/0124-1 逐版）；光标堆若无 ItemStack 类＝影子状态（纪律 2 先例）；
  ②Screen 基座绘制面盘点（字体/纹理/鼠标泵字母）。
- **取证① 收口（2026-12-19，全档 `drafts/5g/PROGRESS.md`）**：窗内全靶＝**ItemStack 制**
  （int[] 假说否决——1231 原件即 InventoryPlayer/ItemStack/GuiInventory/Slot 四件齐，
  可读源 118 类与 jar 1:1 对榫）；ItemStack 类各版皆在⇒**光标堆免影子**（纪律 2 不触发，
  原生光标本＝槽号 int 交换制，agent 盘直读写 mainInventory 数组）。形状两簇（产锚禁互借）＝
  簇 A 1231/0110/0111（屏基座 c/m→b/g，ItemStack 无序列化面；0111 mod 件与 0110 锚全同形＝榫合）
  ∥ 簇 B 0122/0124-1（Inventory implements 序列化接口＋ItemStack NBT 拷贝 ctor＋屏基座 b/i
  ＋屏 ctor 吃玩家；0122→0124-1 零字母漂移）。1231 picker 负证坐实（无 Select block/reative/
  allitems 串）＋供源 Session.allowedBlocks 在位（blockList 零新键前提成立）。
- 目标构建＝1231/0111/0122/0124-1（0110 已覆盖可补盘形选项；**0123 剔除＝用户裁定 2026-12-19
  「0123 不存在」**——索引无行＋betacraft 无件，非缺件而是无此构建）；呈现名义在册＝进口等价物
  （同第零形态 opt-in 门槛条款，红线禁的是未裁默认）。
- ~~待裁（取证①遗留）：0111/0122/0124-1 mod 件转正通道~~ **已裁（用户 2026-12-19＝转正，项目定位
  包含高仿件）**：三靶以 mod 还原件产锚转正＋实跑验收，三态结论入锚 notes；AGENTS.md 锚表纪律
  「mod 件/高仿件只作线索」条款同批改废（AGENTS.md 项目定位＋锚表纪律两处同步落）。
- **取证② 收口（2026-12-19，全档同 `drafts/5g/PROGRESS.md` §2b）**：三代 Screen 基座家族
  （1231＝`c/m`∥0110/0111＝`b/g`∥0122/0124-1＝`b/i`）**结构全同形、字母表代移**——基座白送
  drawScreen/mouseClicked/keyTyped/宽高/mc/字体＋助手（drawRect/gradient/texturedModal/
  centeredString）＋ESC 关屏在基类体；agent 盘子类只覆写三点＝制式同 PickerScreen0110 重建路，
  **第五壳型可行面坐实**。泵制分代＝1231 基类自带 handleInput∥0110 后泵拆主类直调
  handleMouse/KeyboardInput（agent 屏挂 currentScreen 即被 native 泵喂绝对屏幕坐标，零新织入）。
  主类/接入字母全表在册（currentScreen/displayGuiScreen/thePlayer/renderEngine/getTexture
  ＝`a(S)I`/GameSettings/KeyBinding/inventory 键/Session 供源）；0122 簇屏 ctor 吃玩家＝与簇 A
  唯一接入形差。本表即盘键组（5F-0b）产锚判据蓝本。
- **5F-0b 收口（2026-12-19，盘键组产锚批）**：生成器扩 `group_P`（rebuild 形制盘键组盲推导：
  pickerBase 五形键∧主类唯一 `(Lbase;)V`／控制器开屏法 NEW(base 子类)＋display 调用点／
  stackClass×blockClass 对偶（ctor `(LB;I)V` 恰读 B 一 int＝blockIdField）／库存链三跳
  （main→byte[] 世界类→EP 谱字段）／Session 供源 `<clinit>` List.add×blockClass／GuiInventory
  ctor 链 renderBlocks×icons／tm 通道／RenderHelper GL11 方向定光照明暗）——对 0110 金标准
  盘键组 **30 键逐键全等 PASS**（drafts/5g/anchors/gold-0110.md）。四靶转正件入
  [registry](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/)：
  [in-20091231-2255](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20091231-2255.json)
  ∥ [in-20100111-2210](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100111-2210.json)
  ∥ [in-20100122](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100122.json)
  ∥ [in-20100124-2119](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/in-20100124-2119.json)
  （均 L2 mode=rebuild 全键；0111 复用 PickerScreen0110 同壳族＝零新盘类即刻可实跑，
  1231→PickerScreen1231／0122∥0124-1→PickerScreen0122 新盘类＝织入实装批；
  `PickerHooks.doOpen` 硬编 0110 盘类→l2NewScreen 反射制式＝同批改造点，在册）。
  1231 L1 负事实＝控制器无 boolean 旗标面（可读源 PlayerController 只有 mc 字段，1223 b:Z
  灭失代；形态面＝类身份）⇒install 面实现批按 instanceof 制改造。AnchorSmokeTest 扩
  verifyPickerRefs（rebuildRefs 全键＋pickerBase 成员面断言）⇒**28 锚全 PASS**；0110 锚同批
  补登 playerClass/inventoryClass 声明主键（制式统一，冒烟锚键）。era 豁免同 0110 制式：
  TARGET/click/dmg 不登；placeRefs/flyRefs＝gen 推导留档 drafts/5g/anchors/，5B/5C 面后批扩登。
  族内实跑抽查窗（三件套末件）＝待用户实跑（0111 即刻可跑；余三靶待盘类实装批）。
- **5F-0c/0c2 收口（2026-12-19，补腿批＋动画坑产线化）**：四靶转正件并入 draft 两腿键
  （0111/0122/0124-1＝PLACE＋FLY 各 5 点；1231＝FLY 4 点，放置腿负事实不登＝控制器无
  clickMouse(int) 分派形）。实跑链 r02→r04（0111）：r02 抓 `onItemUseNoConsumeV` 8 参钩
  重载缺失（PlaceHooks 补 null-mc 委托）；r03 用户反馈「缺动画＝又踩同样坑」＝5B 0130 窗
  勘正的调用侧 stackSize 变检测动画坑复现——处置升级产线化：group_F 扩 **swing 链状态机
  盲推导**（onItemUseV 调用点后 main 字段→其类型字段→`()V` 成链），对 0130 金标准 swing
  三键逐键全等 PASS；三靶登键（0111＝`p.a.b()V` 本窗 javap 实证对榫；0122∥0124-1＝与 0130
  同字母）。**r04 用户目验「通过」＝in-20100111-2210 四链全齐关账**（盘＋飞行＋放置不消耗＋
  动画；run-record 落 [out/phase5f0c-in-20100111-2210-r04](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0c-in-20100111-2210-r04/run-record.md)）。
  全窗 MI 无 sneak 旗标负事实在册（0130 起才三旗标制＝FlyHooks null 容忍路）。
  后续＝盘类实装批（PickerScreen1231/0122＋doOpen l2NewScreen 反射制式）＋0122/0124-1
  腿面开窗（盘面待实装）＋1231 L1 类身份制 install 改造。
- **5F-0d 收口（2026-12-19，盘类实装批＋0122 关账）**：0122 r01 窗按 I 炸＝
  `VerifyError PickerScreen0110`（`doOpen` 硬编 0110 盘类落 `b/i` 壳族＝在册炸点兑现）→
  r02 降档止血（L2 解档，腿面先关）→ 本批实装：
  [PickerScreen0122](file:///e:/4k/github-projects/CreativeRedo/java/agent/src-5g/com/creativeredo/agent/PickerScreen0122.java)
  （b/i 壳族）∥
  [PickerScreen1231](file:///e:/4k/github-projects/CreativeRedo/java/agent/src-5g/com/creativeredo/agent/PickerScreen1231.java)
  （c/m 壳族：mc=c/宽高=d,e/输入旗=g/字体=h）入 `src-5g` 隔离编译树（`stubs-5g` 桩面＋
  build.ps1 接分支，官方混淆名只落桩不进主树）；`PickerHooks.doOpen` 换
  `Class.forName(a.l2NewScreen)` 反射制式（禁回退硬编）；三锚（1231/0122/0124-1）L2 解档
  重登（pendingRefs 撤下）。**r03 窗全绿**（四 WROTE＋`rebuilt picker opened
  (…PickerScreen0122)`＋零 FAILED/VerifyError）＋用户目验「通过」＝
  **in-20100122 四链全齐关账**（run-record 落
  [out/phase5f0d-in-20100122-r03](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0d-in-20100122-r03/run-record.md)）。
  余＝0124-1 开窗（同壳族即刻可跑）∥ 1231 install 面 instanceof 改造批（L1 flagField
  灭失在册，见上 5F-0b 条）。
- **5F-0e 收口（2026-12-19，0124-1 容器形盘＋三轮勘正链关账）**：本批＝5G 坑最密批，全程留痕——
  **误判撤回链**：r03 手绘混合形（用户：「没有 CreativeContainer 贴图、滑块，文字错位」）→
  r04「0130 形照搬」判死（用户：「0130 的 CreativeContainer 本身就是自造，无原生一说；0124 只是
  初代 container，自然也应该用 container 造盘」）→ 中途「原生库存屏＝0124-2 真源形」误判撤回 →
  r06 容器骨架自造盘交付（用户：「bug 还是很多（语义问题），看 CreativeContainer0130 怎么做的」）→
  r07-r16 六轮勘正定版。**坑族（皆实物证据，戒律已升 AGENTS.md）**：① **StackMapTable v52 大坑**＝
  mod 件 `b/s` 编到 major 52，首插守卫平移帧位＝VerifyError、剥帧同炸（r07/r08 活证）→
  AnchorTransformer 版本门控 COMPUTE_FRAMES（宿主≥50 且改分支织入种别）；② **代际语义**＝
  基类光标＝Slot 引用态机非 b1.8 取给→影子光标 infiniteClick（0130 移植）＋ghost Slot 喂基类
  原生光标绘制路（r09 自绘撞已关光照态＝r10 ghost 制式）；③ painter **@42 盔甲占位支**（空栈且
  槽号>50 乱入 items.png 门/桶图）→ 槽号恒 0＋SupplyCell 每格包装库存双通道（r11/r13）；
  ④ **标题字面/腿**＝container 代 "Item selection" 无阴影腿 `b()`（借 picker 字面＋阴影腿皆炸，
  r11/r12）；⑤ **热键栏三分**＝空格落栈释放／同 id 合并余量留光标／异 id 换栈（「保留连发」
  「覆盖」「同 id 交换」三版自创皆勘死，r10-r13）；⑥ **窗外＝生成掉落物**非凭空消失
  （b1.8 GCC L63-80＋本代原生 `player.a(stack)` 同式，`dropHostField`/`dropMethod` 锚键驱动，
  drop 法声明在父类 EntityPlayer＝继承链遍历，r15/r16）。附带 **0130 增数根修**（对比测试中
  用户发现「奇怪情况数量增加」）＝引擎 `Core.invGet` 直返共享 items 栈引用→基类态机按引用拾取
  写穿母本；改 copyStack 新拷贝＋clickSink 别名守卫（r03 窗零 ALIAS 命中）。**r16 用户目验
  「通过」＝in-20100124-2119 四链全齐关账**（run-record 落
  [out/phase5f0e-in-20100124-2119-r16](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0e-in-20100124-2119-r16/run-record.md)）。
  **批产出戒律三条**（AGENTS.md 已落）：代际盘语义（0.27~0124 前 picker／0124 起 container）＋
  盘严格语义一致（渲染＋功能双对齐，开工前先开真源对比窗）＋盘路数据化（增量禁新增手盘叶）。
  后续＝**5F-0f**（[design-5f0f-engine-indev.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-5f0f-engine-indev.md)
  引擎吸收 0124-1＝ghostSlot＋slotSubclassable）→ **5H**（[design-picker-engine.md](file:///e:/4k/github-projects/CreativeRedo/docs/architecture/design-picker-engine.md)
  picker 表驱动吸收四叶）；0122/0124-1 手盘叶转对照组。
- **5F-0f 收口（2026-12-19，引擎吸收 0124-1＝盘路数据化戒律首兑现）**：手盘叶语义全量入引擎，
  r02 目验「**通过**」关账（一轮勘正＝5F-0e 坑族戒律前置红利，主体零返工）——① **ghostSlot 后端**
  （`carriedBackend` 键）＝影子 (id,count)＋ghost Slot 喂基类 `l` 原生绘制路＋**全拦截点击**
  （native 后端热键栏/窗外返 false 透传制式不可用＝基类态机是槽引用互换语义非 b1.8）；
  ② **slotSubclassable:false 旁门**＝不产 Slot 壳（b/j final），原生槽直链＋每格 SupplyCell
  （genInv `crIdx` 字段＋(I)V ctor 变体，-1＝cursorInv）槽号恒 0 双通道；③ **RETARGET 路换道**＝
  `doOpen` engine:true 先行 ShellFactory（玩家库存 rebuildRefs 三跳自取，无 ENTRY 实参语境），
  失败回落硬叶＝手盘转对照；④ 附带根修＝`invGetDec` 旧直调 `mStackCopy`（无包装代缺面＝NPE→
  保守返共享母本）改 `copyStack` 复用；`allowUserInput`/`limit` 键改可选（初代容器无此面）；
  ⑤ **坐标制式混用坑（r01 用户实测「在 gui 内也可丢弃生成掉落物」活证）**＝引擎 clickSink
  入口已统一「绝对→面板相对」换算（indev 制式＝原生 isAtCursorPos 体内自减同式），ghostClick
  窗外判形又按绝对 `left/top` 界撞相对坐标＝双重减偏移 ⇒ 盘内恒误判窗外落地；正解＝同仲裁链
  **坐标空间单点换算、下游全用同一空间**（手盘叶无此患＝其判形用原始绝对坐标＋绝对界，两制
  各自自洽——混抄才炸）。缺省零扰动面＝b1.6.6/0130/0223 锚无新键＝native 后端逐字节等价
  （滑块门控只在 ghostSlot 单页开）；冒烟新增 rebuild ghostSlot 全键面断言分支，29 锚全 PASS。
  run-record 落 [out/phase5f0f-in-20100124-2119-r01](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0f-in-20100124-2119-r01/run-record.md)
  （bug 窗）＋ [out/phase5f0f-in-20100124-2119-r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f0f-in-20100124-2119-r02/run-record.md)
  （关账窗）。后续＝**5H**（picker 表驱动吸收 0110/0111/0122/1231 四叶）。

## 4 5D 议题池（在册不承诺）

供给补齐（1223 前 l.a 未覆盖面）／隐藏块剔除（Infdev+ 全表扫描路）／窗外点击丢弃光标／
shift 转背包／a1.1.2 影子光标形态／第零形态两件（0.0.18a/0.0.19a）opt-in 造盘——
末项门槛三条见 AGENTS.md 红线（default-off 非禁止；启动先裁贴哪件子形态＋进口名义，口令激活）。
**创造盘 27 格隐身面（用户裁定 2026-12-15＝暂不管；若做只按 1.3.1 语义）**：27 格主库存
不显示＝b1.8～1.2 真源同形（案卷 §9.5 布局＝网格＋热键栏行，引擎常数所本）；泄漏路本窗
盘点＝indev 盘内无 shift 支天然安全，beta 容器代盘热键栏 shift＝quickMove→隐身 27（原生
同缺陷），世界拾取进 27 全代际原生如此。「盘显 27 格」形制真源＝1.3.1（Addon 同源在册，
temp/index/1.3.1 三表可取证）——后代增量，启动须先钉 1.3.1 实物布局锚＋单独裁定，非 b1.8
基座面。

## 5 5E→5F-2 怪物中立（b1.9-pre5 增量回扩 b1.8 段，2026-12-16 收口）

旧 5E「待裁」已裁（用户口令「那就继续5F-2」2026-12-16，spec [phase5f §3](file:///e:/4k/github-projects/CreativeRedo/specs/phase5f.md) 同批批准）。

- **真源定版（2026-12-17 勘正改判，旧「单咽喉」论作废——见下缺陷批③）**＝b1.9-pre5 World
  **双方法并存**：无过滤 [getClosestPlayer(DDDD)LEP; L2557](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/World.java#L2557)
  ∥ 新增过滤法 [func_40473_b L2577-2593](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/World.java#L2577-L2593)
  （圈体 `!capabilities.disableDamage`＝创造玩家不入索敌候选集）；过滤法唯一调用面＝
  [func_40480_b L2573-2575](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/World.java#L2573-L2575)
  纯委托 ← [EntityMob.findPlayerToAttack L29](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/EntityMob.java#L28-L31)；
  [ChunkProvider L183](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/ChunkProvider.java#L183)
  ／音效／刷怪等旧调用方全走无过滤版。b1.8 同形无闸（L2438-2452＋EntityMob 负证）＝回扩定性。
- **织入制式（5F-2r＝双点，与真源「新增法＋调用点换轨」同构）**：新种 NEUTRAL＋NWRAP——
  NEUTRAL＝World 索敌咽喉法（锚键 `layers.neutral.anchor`）圈体 ASTORE 玩家后插
  「`CreativeRedoHooks.neutralActive() && cap.flag` ⇒ continue」守卫（continue 落点＝回跳 GOTO
  前紧邻 IINC 增量块，AnchorTransformer neutralSkip 缓冲态机）；NWRAP＝`mobAnchor`（EntityMob
  索敌宿主法）体内 `mobCall`（getClosestPlayerToEntity 委托）调用点 `neutralEnter/Exit` 包裹
  （neutralWrap，命中≠1＝透发）。旗标复用 wear.nativeGate 三键（disableDamage 同族）；
  四键不齐＝整层不织（保守作废）。
- **回扩对象＝8 靶**（含 b1.8-pre 补列勘正）：b1.8-pre1-091357／b1.8-pre2-131225／b1.8／b1.8.1／
  b1.9-pre1／pre2／pre3-1402／pre4-1434；b1.9-pre5／pre6／1.0.0-rc1／rc2-1656／1.0.0＝原生过滤在位＝不织。
- **产锚产线**＝生成器 group_N v3 判据（咽喉＝desc `(DDDD)L<EP>;`＋checkcast EP＋invokeinterface List＋
  (DDD)D 调用＋唯一 List getfield，体内已读 capField＝原生过滤在位＝不登；deleg＝咽喉类内
  `(LX;D)L<EP>;` 恰 1 INVOKEVIRTUAL 纯委托；mob 宿主＝`()LX;`＋恰 2 INVOKEVIRTUAL（deleg＋
  canEntityBeSeen(LX;)Z）＋16.0d；任一组候选≠1＝整层 miss 不登记）。
- **中立忠实面（pre4 实跑窗目验 2026-12-18 录）**：中立语义边界＝**基类 EntityMob.findPlayerToAttack
  主动索敌**（僵尸/骷髅/苦力怕等）。两类真源本就非中立、勿当缺陷——①子类覆写索敌（pre4 实物＝
  bp 蜘蛛／ig 末影人／oz 蠹虫／vw 狼直调无过滤 deleg；pre5 真源同形＝原生也索敌创造玩家，洞穴蜘蛛
  承蜘蛛）；②反击仇恨路 [EntityMob.attackEntityFrom L33-48](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.9-pre5/net/minecraft/src/EntityMob.java#L33-L48)
  `entityToAttack = 攻击者` 无旗标过滤＝创造打怪必被仇恨（免伤使伤害归零，苦力怕追爆同真源）。
  本织入面两者皆零触＝同构忠实。
- **冒烟**＝AnchorSmokeTest 扩 NEUTRAL 块＋containsMobHost（四键同面），24 锚全 PASS
  （weave 8×2 点／none 5×1 点）。**余＝逐靶实跑窗**（验收＝基类怪创造态不主动索敌＋
  生存态索敌零回归；子类覆写与反击仇恨＝忠实面不在验收面）。
- **样窗缺陷批（b1.8，2026-12-16）**——冒烟＝形状断言不覆盖栈效与循环落点，首跑窗方为真门：
  1. **r01＝GATE VerifyError**（`ul.a(ILkj;)V` 空栈 pop）：native 支 `IFEQ pass` 后栈已空却
     直接 CHECKCAST——1.3.1 母本 `ri.a(ILjv;)V@51-68` checkcast 前有第二 ALOAD，本仓漏写；
     修复＝IFEQ 后补 `ALOAD slot`（[run-record r01](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8/run-record.md)）。
  2. **r02＝游戏冻结**（用户实测）：neutralSkip `IFNE` 落点误取回跳 GOTO 目标＝条件块（@11），
     javac 条件前置 for 形增量 IINC（@95）在条件块后＝跳增死循环；修复＝落点改 GOTO 前紧邻
     IINC 增量块（新 Label），GOTO 前无 IINC＝透发作废（保守面扩）；冒烟同步强化
     「回跳 GOTO 前紧邻＝IINC」断言（8 靶全中＝形制统一）；离线复验＝DumpPlace＋javap
     `ifne→iinc` 落位在案（[run-record r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8-r02/run-record.md)）。
  r03＝双修复复跑窗（织入面净＝WROTE rv/ul＋零 VerifyError＋跑满；用户手验另报新缺陷③）。
  3. **r03 手验＝位移冻结**（用户实测「突然卡一下位置又能继续动」）：根因＝**单咽喉回植有害**——
     pre5 真源系双方法（无过滤 getClosestPlayer ∥ 新增过滤 func_40473_b，唯一调用点＝
     EntityMob.findPlayerToAttack），而本织把过滤落进 b1.8 咽喉全体调用方＝
     [ChunkProvider.unload100OldestChunks L183](file:///E:/4k/github-projects/minecraft-verification-analysis/src-minecraft/src-minecraft-beta-1.8/net/minecraft/src/ChunkProvider.java#L183)
     的 `getClosestPlayer(chunk中心,288.0)` 把创造玩家判「无玩家」→ 距 spawn>128 的 chunk
     （含玩家脚下）被周期 drop→再生成＝卡位复通。b1.8/pre5 实物同形已核（回植面＝真源只换
     索敌调用点，chunk 面原生零触）。修复＝5F-2r 双织点（NEUTRAL 守卫加 `neutralActive()` 门＋
     NWRAP 于 EntityMob 宿主法 enter/exit 包裹 deleg）；group_N v3 产 mobAnchor/mobCall 双键
     8/8 单候选全中、旧键零漂移；冒烟四键同面 24 锚全 PASS；离线复验＝DumpPlace b1.8
     `rv`（@41 invokestatic neutralActive→@44 ifeq pass→IFNE→@112 iinc 落位）＋`tb`
     （@8 enter→@11 deleg→@14 exit）＋pre4 抽查同形（drafts/5f2r/）。r04＝复验窗：三点
     WROTE（rv/tb/ul）零异常跑满 1800s，**用户目验通过（口令 2026-12-17）＝缺陷批③关账**
     （[run-record r04](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8-r04/run-record.md)）。
- **教训追加（冒烟门盲区②）**：形状断言不覆盖**调用方语义面**——「咽喉全走＝单织点」须先对
  真源逐调用方核方法身份（同名不同法＝双方法陷阱），首跑窗方为真门。
- **pre4 关账＋中立改钉议题（5F-2s，用户意向 2026-12-18）**：pre4 双窗全过（r01 形制＝三点
  WROTE 跨代对榫＋蜘蛛/激怒两项真源对读裁定忠实面；r02 目验通过＝基类怪中立＋生存零回归＋
  耐久，[run-record r01](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.9-pre4-r01/run-record.md)／
  [r02](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.9-pre4-r02/run-record.md)）。
  用户附注＝「仍可攻击激怒怪物」系 pre5 真源忠实面（attackEntityFrom 反击仇恨无旗标），但
  **产品语义意向收窄**：中立真源版本拟改钉 **1.3.1 语义**（1.3.1 起创造玩家对怪完全隐形＝
  被击亦不怒，待实物取证钉形）。启动前置＝考古仓 1.3.1 创造中立面取证（attackEntityFrom/
  仇恨路逐调用方核）＋改钉裁定（pre5 形维持 or 1.3.1 形替换 or 双档）——**未裁定前现织入面
  （pre5 形）维持在册有效**。
- **逐靶实跑窗关账（2026-12-18 起，用户裁定节奏＝逐枚开＋逐枚目验）**：
  **b1.8.1＝r01 关账**——三点 WROTE（rv/tb/ul＝b1.8 家族同名混淆，形制对榫）零异常，
  用户目验通过（基类怪中立＋生存零回归＋耐久，
  [run-record](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8.1-r01/run-record.md)）。
  余 **10 枚**＝weave 5（b1.8-pre1-091357／b1.8-pre2-131225／b1.9-pre1／pre2／pre3-1402）
  ＋none 5（b1.9-pre5／pre6／1.0.0-rc1／rc2-1656／1.0.0）。
  **b1.8-pre1-091357＝r01 关账**（三点 WROTE ru/tb/ul 零异常，用户目验通过，
  [run-record](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/out/phase5f-b1.8-pre1-091357-r01/run-record.md)）。
  **改判（用户 2026-12-18）＝余靶简化制**：逐窗目验取消，机器面核（weave＝三点 WROTE／
  none＝仅 GATE 一点，皆＋零异常）即关账——目验面已由 b1.8-r04／pre4-r02／b1.8.1-r01／
  pre1-r01 四窗覆盖达标。余 **9 枚**＝weave 4（b1.8-pre2-131225／b1.9-pre1／pre2／pre3-1402）
  ＋none 5。
- **5F-2 批全关账（2026-12-18，简化制批量窗）**：余 9 靶顺序实跑（各 240s）全过门＝
  MATCH 9/9；weave 4 枚各三点 WROTE、none 5 枚各仅 GATE 一点 WROTE（咽喉/宿主类零触＝
  原生过滤在位面自洽）；零异常 9/9；WROTE 类名与 registry 锚名逐靶对榫全中。
  run-record 各靶入库（`integrations/attic/out/phase5f-<靶>-r01/`）。
  **13 靶（weave 8＋none 5）＝5F-2 批收口**。遗留议题＝5F-2s（中立改钉 1.3.1 语义）在册待口令。
- **5F-2s 取证结论（2026-12-18，本窗）＝改钉 1.3.1 前提证伪，建议结案**：实物面＝
  minecraft-release-bug-analysis 仓 `minecraft-client/1.3.1.jar`（无读源码，三表＋javap 取证，
  工件＝`drafts/5f2s/jar/`）。坐实：`of`＝EntityPlayer（`bZ:Lod;`＝capabilities，`od` NBT 表
  invulnerable/flying/mayfly/instabuild/mayBuild 五旗标钉名）；`uo`＝World 双方法同 pre5 结构
  （`a(DDDD)Lof;` 无过滤／`b(DDDD)Lof;` 圈体过滤读 **od.a＝invulnerable**＝b1.8 系
  disableDamage 的更名旗标，同语义；实体版 `b(Ljm;D)` 纯委托）；`nt`＝EntityMob
  （`k()Ljm;`＝16.0d＋uo.b＋canEntityBeSeen＝pre5 同形）。**反击仇恨路 `nt.a(Ljd;I)Z` 零闸＝
  被击必怒 1.3.1 依旧**；全 jar `od.a:Z` 触碰类仅 6＝ux（GameType 写方）／of（免伤闸）／
  dd（能力同步）／md（控制器）／asu（GUI）／uo（索敌过滤）＝**mob 侧零读点**。
  结论：1.3.1 中立语义＝pre5 同义（仅旗标更名），「被击亦不怒」无 1.3.1 真源；该行为若坚持＝
  无真源自创特性（红线禁止，须用户破例裁定方可立项）。**建议＝维持 pre5 形织入面，5F-2s
  证伪关账**（待用户裁定）。
- **5F-2s 续案（2026-12-18/19，13w18a 改钉候选取证＝本窗闭环）**：用户再改判真源＝1.6.1 快照
  13w18a（被击不怒，蜘蛛除外；含蜘蛛＝1.7.2 预发布）。实物取证（13w16a/17a/18a＋1.6.4/13w36a/
  1.7.10/1.8 javap，工件＝`drafts/5f2s/`＋PROGRESS.md 终局节）坐实：
  ① wiki 两行原文核实（浏览器对榫）＝13w18a 名单（苦力怕/骷髅/僵尸/女巫/狼）恰＝13w18a **goal 化
  怪清单**、1.7.2 名单（蜘蛛/洞穴蜘蛛/猪灵/烈焰/末影人）恰＝彼时 **oldAi 怪清单**——「被击不怒」
  非显式旗标闸，系 **goal 迁移结构副产**（反击写 legacy target 字段 i 全版本零闸，goal 怪老 AI
  tick 不跑＝i 死字段；oldAi 怪 i 活＝被击必怒依旧；分派＝EntityLiving onUpdate newAi/oldAi
  字面段＋hasGoals 判据）。② 主动索敌闸 13w16a 起已在位（EntityAIAttack 抽象层 instanceof 玩家
  && invulnerable→reject ＋过滤版索敌双闸；oldAi 怪 findPlayerToAttack 全走过滤版）＝13w18a
  无新增。③ 1.7.2 含蜘蛛行在 13w36a/1.7.10 实物未见坐实（名单怪仍 oldAi＋反击零闸）。
  **结论＝13w18a 增量对全靶（Classic～1.0.0 无 goal 系＝全落「除外」侧）无可回植语义面；现
  pre5 形织入对全靶与 1.3.1～1.7.10 oldAi 实物功能同义。**用户裁定（2026-12-19）＝维持 pre5
  形、不再拓展——5F-2s 关账（改钉 1.3.1／13w18a 两案均证伪：前者＝pre5 同义仅旗标更名，
  后者＝goal 化结构副产无老 AI 宿主可织）。「被击不怒」登记为 1.6+ goal 时代结构副产在册，
  不设回植项；若未来须做＝无真源新特性，须另行破例裁定（红线）。goal 层闸形（13w16a 起
  EntityAIAttack 抽象层显式闸＋过滤版索敌双闸）已留档备 1.6+ Addon 线续用。

## 6 不做与边界

- 饥饿面（老时代空真）；虚空伤害旁路（b1.8 真语义差异登记不实现）。
- 无真源语义一律不自创（红线总纲）；1.3.1 形态盘 GUI 属另立项 Addon。
- 不分发官方 jar；资产豁免面不变（AGENTS.md）。

## 7 回归矩阵

| 批 | 靶 | 判定 |
|---|---|---|
| 5A | 文档批 | 本卷＋案卷勘正＋AGENTS/README 改判四处互链一致，链接核验 bad=0 |
| 5B | 六锚各一窗 | 放置不消耗＋生存零回归 |
| 5C-1/2 | 六锚分代 | 飞行制式全过＋生存零回归。**双批闭环**：5C-1（2026-12-15 用户口令「通过」）＝beta 双靶 r01 制式通＋r02 FLYFACTOR 机动勘正通；5C-2（用户活测通过 2026-12-15，口令确认 2026-12-16）＝0630×2／a1.1.2／0130／0223 五窗目验全过（run-record 九窗在册） |
| 既有面 | 每批实跑 | 4C 验收面（installed via/engine shell opened/零 VerifyError）不退化 |
