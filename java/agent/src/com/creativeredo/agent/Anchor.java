package com.creativeredo.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 锚表 JSON 的内存形状（Phase 1 spec §3 L1 字段面＋Phase 2 spec §3 L2 字段面
 * ＋Phase 3 spec §3 条款 4 wear 面；L3 容器面 3B/3C 批再读）。 */
public final class Anchor {

	public final String version;
	public final String jarSha1;
	public final String era;
	public final String strategy;
	public final String mainClass;
	public final String controllerBase;
	public final String creativeClass;
	public final boolean creativeCtor;
	public final String ctorDesc;
	/** 主类控制器字段 `name:desc`（0110=d.a:Lnet/minecraft/client/c/a;）。 */
	public final String mainControllerField;
	/** 控制器基类 Minecraft 字段 `name:desc`（0110=c/a.a）。 */
	public final String baseMcField;
	public final String flagField;
	public final List<String> manualFields;
	public final String hurtChain;
	/** 三元组 `owner|name|desc`：免伤重建挂点（EP 在前，只织 [0]）。 */
	public final List<MethodRef> hurtMethods;
	public final List<MethodRef> injectMethods;
	/** 可空：clickMouse 早修挂点（b1.7.3 取证：Test 件 b=true 使 leftClickCounter 永不归零）。 */
	public final MethodRef clickMethod;
	/** 可空：主类 leftClickCounter 字段 `name:desc`（b1.7.3=W:I）。 */
	public final String leftClickField;
	/** 可空：实体索敌门宿主法（TARGET 种别，3B 攻击缺陷批；b1.7.3=px|a|(F)V）。 */
	public final Anchor.MethodRef entityTargetMethod;
	/** 可空（0130 r5 批）：DMG 伤害闸旁路宿主法（EntityLiving|a|(Lentity;I)V）。 */
	public final Anchor.MethodRef dmgBypassMethod;
	/** DMG 三件套：worldObj 字段 `name:desc`（owner＝被织类隐式）、闸字段 `name:desc`、
	 *  World 玩家字段 `owner|name:desc`。 */
	public final String dmgWorldField;
	public final String dmgGateField;
	public final String dmgPlayerField;
	/** L2 picker 面（spec phase2 §3 定稿；缺层＝false）。 */
	public final boolean l2Available;
	public final String l2Mode;
	public final String l2PickerScreen;
	public final String l2PickerBase;
	public final String l2SupplyList;
	/** 5Q 早期盘 blockScan（0.0.20a～0.0.23a，案卷 §1.7 早期段）：L2 mode="native" 可选键组——
	 *  blockScan:true ⇒ install 尾把方块注册表数组（tileArray `owner.field:[Lowner;`，
	 *  0.0.20a＝level/a/a.a）非空枚追加进 supplyList（User.creativeTiles 静态表），原生盘
	 *  （InventoryScreen 渲染 creativeTiles.size() 全量）自动出全谱。追加制＝名单头 9 枚
	 *  不动＝Inventory 灌槽零行为差；过滤面延后＝5K 议题同轨。缺组＝不扩（0.28/0.30 零回归）。 */
	public final boolean l2BlockScan;
	public final String l2TileArray;
	public final Anchor.MethodRef l2EntryMethod;
	public final Anchor.MethodRef l2DisplayMethod;
	public final String l2SlotWrite;
	public final Anchor.MethodRef l2RetargetMethod;
	public final String l2NewScreen;
	public final Anchor.MethodRef l2ShapeHost;
	public final String l2ShapeNew;
	/** 可空（0130 design-0130 §2）：L2-rebuild 入口换轨匹配件（runTick 键分支 ENTRY 改写位，
	 *  L3 缺位时 entrySwap/冒烟回退读本组；L3 在位优先）。 */
	public final String l2EntryGui;
	public final String l2EntryCtorDesc;
	public final String l2EntryPlayerField;
	public final String l2EntryInventoryField;
	/** 5M 后 Alpha 代（a1.0.15+）：entry ctor＝(LI;[LK;)V 栈参定源（owner|name:desc，
	 *  同 l3EntryArmorField 制式）——entrySwap L2 路 F3 段＝arg2。缺＝单参形（早代零回归）。 */
	public final String l2EntryStacksField;
	public final Map<String, Object> l2RebuildRefs;
	/** 容器形盘面（0130 r7 批，design-0130c §2）：L2 mode="container" 必备字段组
	 *  （guiContainer/slotClass/slotCtorDesc/invIface/stackClass/blockClass）。 */
	public final Map<String, Object> l2ContainerRefs;
	/** picker 引擎面（5H，design-picker-engine §2.2）：L2 mode="rebuild" 可选键组
	 *  （engine/screenMc/screenWidth/screenHeight/inputFlag/screenFont/drawHook/clickHook/
	 *  rectHook/textHook/baseCtor）；engine:true＝doOpen 换道 ShellFactory 薄壳，缺组＝硬叶。 */
	public final Map<String, Object> l2PickerRefs;
	/** 可空（0130 r8 勘正批）：CSLOT 点击仲裁宿主＝GuiContainer.doClick（h|a|(III)V，final
	 *  法体首插守卫，供给槽点击由盘类 infiniteClick 接管——0130 终态机无光标递增支，本窗实证）。 */
	public final Anchor.MethodRef l2ClickMethod;
	/** CSLOT 形状验证位：GuiContainer 光标堆字段 `name:desc`（0130=l:Lnet/minecraft/a/c/i;）。 */
	public final String l2CarriedField;
	/** 5M 后 Alpha 代（a1.0.17+）：光标栈字段迁 InventoryPlayer＝`owner|name:desc`（carriedInvField，
	 *  读写走 iu 实例面；playerInventoryField 同锚必备）。与 l2CarriedField 互斥。 */
	public final String l2CarriedInvField;
	/** WHEEL 偷轮操作数：主类当前屏字段 `name:desc`（0130=o:Lnet/minecraft/client/b/j;）。 */
	public final String l2ScreenField;
	/** WHEEL 替换目标：runTick 轮询的滚轮读点（0130=org/lwjgl/input/Mouse|getEventDWheel|()I，
	 *  runTick 全局吞轮＝热键栏滚动，创造屏在位时经 stealWheel 转交分页）。 */
	public final Anchor.MethodRef l2WheelCall;
	/** 5I-3 勘正（四窗目验案）：WHEEL 织入宿主可异于 ENTRY 宿主（0128/0129 合成代 ENTRY 宿主＝
	 *  g/a 无轮读点，读点在主类 d.f()V）——containerRefs.wheelHost 在册即用，缺省回退
	 *  l2EntryMethod（0130 同宿主制式）。 */
	public final Anchor.MethodRef l2WheelHost;
	/** 5J 基岩门（0420-r02 案族）：containerRefs.bedrockField＝"name:Lowner;"——PLACE 宿主
	 *  clickMouse 体内 `block==基岩⇒跳过 clickBlock` 之基岩静态字段名；缺＝不织（0630 代
	 *  走原生 gameMode ARM 路）。5K 回退（用户裁定 2026-12-22）：containerRefs 缺位时读
	 *  placeRefs.bedrockField——Indev picker 代同形门（`a(I)V` 体 `getstatic 基岩+if_acmpeq`
	 *  瞬破跳过位，无原生 gameMode 豁免＝须织），owner 直取键值 desc 段。 */
	public final String l2BedrockField;
	/** 5Q PANEL 面板底自适应面（flagOnly 原生盘溢出案，21a_01 窗）：L2.panelRefs＝
	 *  {"host":"o|n|d"（盘 render 法）、"fill":"o|n|d"（Screen.fillGradient 静态法）、
	 *  "height":"x:I"（Screen 高度字段）、cols/pitch/gyOff/floor/margin 布局常数}；
	 *  缺组＝不织（存量锚零回归）。 */
	public final Anchor.MethodRef l2PanelHost;
	public final Anchor.MethodRef l2PanelFill;
	public final Map<String, Object> l2PanelRefs;
	/** wear 耐久抑制面（Phase 3 spec §3 条款 4；suppress=false 或缺层＝不织 GATE）。 */
	public final boolean wearSuppress;
	public final Anchor.MethodRef wearAnchor;
	public final String wearDamageField;
	/** 5F-1 native 段（layers.wear.nativeGate；缺组＝GATE 走旧靶 creativeActive() 影子路）。
	 *  playerClass＝EntityPlayer 混淆名；capField＝`name:desc`（desc＝LPlayerCapabilities;）；
	 *  capFlagField＝`name:Z`（EP hurt 法体首读闸形旗标＝b1.8 disableDamage 同族，
	 *  design-phase5 §2 真源实物取证：b1.8 aW:Lnb;→nb.a:Z；1.3.1 对榫＝ri.a(ILjv;)V@51-68）。 */
	public final String wearNativePlayer;
	public final String wearNativeCapField;
	public final String wearNativeCapFlag;
	/** 5F-2r 怪中立面（layers.neutral；缺组＝不织）。真源勘正（本窗，b1.9-pre5 World 双方法
	 *  实物）：过滤法 func_40473_b 仅 EntityMob.findPlayerToAttack 一个调用点，ChunkProvider
	 *  等旧调用方走无过滤版＝单咽喉无条件过滤回植有害（创造 chunk 周期 drop＝位移冻结）。
	 *  织入改双点：anchor＝World 咽喉法（getClosestPlayer(DDDD)LEP; 圈体母本，NEUTRAL 守卫
	 *  带调用方旗标门）；mobAnchor＝EntityMob 索敌宿主法（NWRAP＝enter/exit 包裹 mobCall
	 *  调用点）；mobCall＝World 的 getClosestPlayerToEntity 委托法（换发匹配键）。
	 *  四键（含 playerListField）不齐＝整层不织（保守作废）。playerListField＝
	 *  `name:Ljava/util/List;`（圈遍历玩家表，冒烟形状键）。旗标复用 wear.nativeGate 三键。 */
	public final Anchor.MethodRef neutralAnchor;
	public final String neutralListField;
	public final Anchor.MethodRef neutralMobAnchor;
	public final Anchor.MethodRef neutralMobCall;
	/** L3 容器面（Phase 3 spec §3 条款 2/3；available=false 或缺层＝不织 ENTRY）。 */
	public final boolean l3Available;
	public final String l3Gen;
	/** runTick 键分支宿主方法（ENTRY 改写位）。 */
	public final Anchor.MethodRef l3EntryMethod;
	/** 原生背包 GUI 类名（默认包，如 ue）。 */
	public final String l3EntryGui;
	/** 原生背包 ctor 描述符（形状验证位，b1.7.3=(Lgs;)V）。 */
	public final String l3EntryCtorDesc;
	/** 主类玩家字段 `name:desc`（b1.7.3=h:Ldc;）。 */
	public final String l3EntryPlayerField;
	/** displayGuiScreen `name:desc`（b1.7.3=a:(Lda;)V）。 */
	public final String l3DisplayMethod;
	/** agent 创造盘类名（默认包，如 CrGuiCreative）。 */
	public final String l3NewGui;
	/** 玩家类名（默认包，如 gs）。 */
	public final String l3PlayerClass;
	/** 主类渲染引擎字段 `name:desc`（b1.7.3=p:Lji;）。 */
	public final String l3RenderEngineField;
	/** 可空（3C）：GuiContainer 光标堆字段 `name:desc`（0630=l:Lhw;）。 */
	public final String l3CarriedStackField;
	/** 可空（3C）：F2 链字段 `owner|name:desc`（0630=dd|b:Lht;；a1.1.2=bi|b:Leu;）。 */
	public final String l3EntryInventoryField;
	/** 可空（3C）：F3 甲袋数组字段 `owner|name:desc`（a1.1.2=eu|c:[Lev;）。 */
	public final String l3EntryArmorField;
	/** 可空（3C）：供给方块表 `owner.field:[Lowner;`（0630=gs.n:[Lgs;；a1.1.2=ly.n:[Lly;）。 */
	public final String l3SupplyBlockField;
	/** 可空（3C）：供给物品表（0630=ge.c:[Lge;；a1.1.2=di.c:[Ldi;）。 */
	public final String l3SupplyItemField;
	/** 可空（3C-r07）：Infdev 原生 gameMode 创造字段（0630=gi.X:B——aw.a(I)V 基岩门
	 *  `dd.X<100→return` 宿主；r09 起由 ARM 织入在玩家构造器尾自动写 100）。 */
	public final String l3GameModeField;
	/** 可空（3C-r09）：玩家构造器 `owner|name|desc`（0630=dd|<init>|(Law;Lfe;Lgg;)V）——
	 *  ARM 织入宿主＝换世界玩家重建自动再武装，无守护线程超时窗。 */
	public final Anchor.MethodRef l3PlayerCtor;
	/** 可空（3C-r10）：GuiScreen 字体字段 `name:desc`（a1.1.2=g:Lkd;——kd 撞名三雷，
	 *  agent 侧反射读写，不声明 stub 成员）。 */
	public final String l3FontField;
	/** 可空（3C-r10）：字体绘制核心法 `name:desc`（a1.1.2=a:(Ljava/lang/String;IIIZ)V＝
	 *  drawString(x,y,color,shadow)；阴影版 a(String,III)＝x+1/y+1 双绘字节码实证，弃用）。 */
	public final String l3FontDrawMethod;
	/** 可空（3C-r11）：PlayerControllerCreative 残件类名（0630=bt／a1.1.2=il，tiny 实证）——
	 *  install 换发 mc.playerController＝原生创造四门（免攻击冷却/自由切换/无HUD/respawn铺块）。 */
	public final String l3ControllerClass;
	/** 可空（3C-r11）：主类 playerController 字段 `name:desc`（0630=a:Lbb; 声明SP型需
	 *  Unsafe 换发／a1.1.2=b:Lhq; 基类声明普通 set 即可）。 */
	public final String l3ControllerField;
	/** 可空（3C-r11）：PCC 构造器参数声明类型 internal name（a1.1.2=net/minecraft/client/Minecraft——
	 *  运行时 mc 系 legacyfix 子类 fm，getConstructor 必按声明型查，实证 NoSuchMethod il.<init>(fm)）。 */
	public final String l3ControllerCtorArg;
	/** 5B 放置不消耗面（layers.placeRefs；缺层＝不织 PLACE，design-phase5 §2）。
	 *  placeHost＝放置分派宿主法；callShape＝useItem（receiver=stack，返 Z）／
	 *  onItemUseV／onItemUseZ（receiver=Item，0130 返 V、0223 返 Z）；placeUse＝被换
	 *  INVOKEVIRTUAL 三元；stackSizeField/stackDamageField＝ItemStack 整型字段面
	 *  （damage 缺位＝0130 无 itemDamage，本窗 javap 实证）。 */
	public final Anchor.MethodRef placeHost;
	public final String placeShape;
	public final Anchor.MethodRef placeUse;
	public final String placeSizeField;
	public final String placeDamageField;
	/** 0130 时代形（本窗 2026-12-15 用户实测勘正）：手臂动画＝调用侧 stackSize 变化检测
	 *  （Minecraft L435 itemRenderer.equipAnimationSpeed）——save/restore 罩后调用侧看无变化
	 *  ＝动画灭；钩内需补触发同链（b1.8 真源 swing 在 Item 层内，本代＝主类泵局部分支，
	 *  代形差非语义差）。三键＝mc.q 实体渲染器字段名／.a 物品渲染器字段名／g.b()V 动画法。 */
	public final String placeSwingMc;
	public final String placeSwingIr;
	public final Anchor.MethodRef placeSwingMethod;
	/** 5C 飞行回植面（layers.flyRefs；缺层＝不织 FLY，design-phase5 §3）。
	 *  flySpTick＝EntityPlayerSP.onLivingUpdate 宿主（FLYTICK 三点：updateCall 前 flyPre＝
	 *  jump 边沿基线读，b1.8 L112 定位；superTick 前 flyTick＝双击翻转＋±0.15D 操控，
	 *  L144-161 定位；后 flyPost＝落地退飞，L164-165 定位）；flyMoveHost＝EntityLiving.
	 *  onLivingUpdate（FLYMOVE＝flyMoveCall 调用点前后罩 d9 保存／d9·0.6 沉降阻尼，
	 *  b1.8 EntityPlayer L928-937 物理形）；flyInputField＝SP 类 movementInput 字段面；
	 *  flyJumpField/flySneakField＝MovementInput 旗标；flyMotYField/flyOnGroundField＝
	 *  Entity 物理字段面（旗标宿主＝FlyHooks 影子表，织入纪律 2）。 */
	public final Anchor.MethodRef flySpTick;
	public final Anchor.MethodRef flyUpdateCall;
	public final Anchor.MethodRef flySuperTick;
	public final Anchor.MethodRef flyMoveHost;
	public final String flyMoveCall;
	/** 5C-r02（用户实测「飞行水平偏慢」勘正）：FLYFACTOR＝moveEntityWithHeading 法体
	 *  （flyMoveMethod）内 moveFlying 调用点（flyFactorCall `name:desc`）换发钩——飞行态
	 *  空支系数 0.02⇒0.05（b1.8 EntityPlayer L931 putfield bw=0.05f＋EntityLiving L551
	 *  f5=jumpMovementFactor 真源；本代无该字段＝系数硬码，钩即字段进口）。 */
	public final Anchor.MethodRef flyMoveMethod;
	public final String flyFactorCall;
	/** 5C-2（Indev 代形）：moveFlying 调用点 owner≠flyMoveMethod.owner 时显式声明
	 *  （0130＝宿主 AILiving.a 但调用 owner＝EntityLiving a/b/d）；缺省＝flyMoveMethod.owner。 */
	public final String flyFactorOwner;
	/** 5C-2：调用点 receiver 局部槽（0130＝slot3 entityLiving2 形参／0223＝slot1 this 别名；
	 *  缺省 0＝this。本窗 javap 逐点实证三点同槽）。 */
	public final int flyFactorRecvSlot;
	/** 5C-2：Indev 无 moveEntityWithHeading 罩层且重力在 moveEntity 之后（FLYMOVE 罩点写回
	 *  被后续重力线覆盖）＝改 flyPost 尾写回（saved·0.6，saved＝flyTick 操控后 motY）。 */
	public final boolean flyEndFix;
	public final String flyInputField;
	public final String flyJumpField;
	/** 5R（0.0.14a 前键态异形，本批三靶实证）：13a_03＝jump 键态住 Player boolean[] 数组元
	 *  （jumpKeysArray `name:[Z`＋jumpIndex＝tick 体 baload 常量）；12a_03＝无字段面，
	 *  tick 直询 Keyboard（jumpPollKeys `57|219`＝agent 侧同常量自泵）。两形皆
	 *  movementInputField/updateCall 缺位＝FLYTICK 入口制（flyTick 单钩落法体首＝r02 制式，
	 *  flyPost 落 RETURN＝AnchorTransformer 5R 支）。 */
	public final String flyJumpKeysArray;
	public final int flyJumpIndex;
	public final String flyJumpPollKeys;
	/** 可空（5C-2 在册缺件）：Indev/Infdev 无 sneak 输入面（泵不写该旗标）＝下降操控缺件，
	 *  双击复 toggling＝唯一升降通道（b1.8 制式子集，禁自创语义）。 */
	public final String flySneakField;
	public final String flyMotYField;
	public final String flyOnGroundField;

	Anchor(Map<String, Object> root) {
		version = str(root.get("version"));
		jarSha1 = str(root.get("jarSha1")).toUpperCase();
		era = str(root.get("era"));
		strategy = str(root.get("strategy"));
		Object l1o = map(root.get("layers")).get("L1");
		// 5F-1 native 段锚（strategy=L1-native）＝无 L1 层，容忍空表（只织 wear GATE）。
		Map<String, Object> l1 = l1o instanceof Map ? map(l1o) : new java.util.HashMap<String, Object>();
		mainClass = str(l1.get("mainClass"));
		controllerBase = str(l1.get("controllerBase"));
		creativeClass = str(l1.get("creativeClass"));
		creativeCtor = Boolean.TRUE.equals(l1.get("creativeCtor"));
		ctorDesc = str(l1.get("ctorDesc"));
		mainControllerField = str(l1.get("mainControllerField"));
		baseMcField = str(l1.get("baseMcField"));
		flagField = str(l1.get("flagField"));
		manualFields = strList(l1.get("manualFields"));
		hurtChain = str(l1.get("hurtChain"));
		hurtMethods = refs(l1.get("hurtMethods"));
		injectMethods = refs(l1.get("injectMethods"));
		Object cm = l1.get("clickMethod");
		clickMethod = cm == null ? null : new MethodRef((String) cm);
		leftClickField = str(l1.get("leftClickField"));
		Object et = l1.get("entityTargetMethod");
		entityTargetMethod = et == null ? null : new MethodRef((String) et);
		/** 可空（0130 用户裁定 r5 批）：DMG 伤害闸旁路——EntityLiving.attackEntityFrom 早退形
		 *  `GETFIELD worldObj; GETFIELD survivalWorld; IFNE 伤害段; RETURN`，织入把 RETURN 换发
		 *  「victim==world.playerEntity ? RETURN : 进伤害段」（创造可打实体＋玩家免伤保留）。 */
		Object db = l1.get("dmgBypassMethod");
		dmgBypassMethod = db == null ? null : new MethodRef((String) db);
		dmgWorldField = str(l1.get("dmgWorldField"));
		dmgGateField = str(l1.get("dmgGateField"));
		dmgPlayerField = str(l1.get("dmgPlayerField"));
		Object l2o = map(root.get("layers")).get("L2");
		Map<String, Object> l2 = l2o instanceof Map ? map(l2o) : null;
		l2Available = l2 != null && Boolean.TRUE.equals(l2.get("available"));
		l2Mode = l2 == null ? null : str(l2.get("mode"));
		l2PickerScreen = l2 == null ? null : str(l2.get("pickerScreen"));
		l2PickerBase = l2 == null ? null : str(l2.get("pickerBase"));
		l2SupplyList = l2 == null ? null : str(l2.get("supplyList"));
		l2BlockScan = l2 != null && Boolean.TRUE.equals(l2.get("blockScan"));
		l2TileArray = l2 == null ? null : str(l2.get("tileArray"));
		l2SlotWrite = l2 == null ? null : str(l2.get("slotWrite"));
		l2EntryMethod = l2 == null || l2.get("entryMethod") == null ? null : new MethodRef((String) l2.get("entryMethod"));
		l2DisplayMethod = l2 == null || l2.get("displayMethod") == null ? null : new MethodRef((String) l2.get("displayMethod"));
		l2RetargetMethod = l2 == null || l2.get("retargetMethod") == null ? null : new MethodRef((String) l2.get("retargetMethod"));
		l2NewScreen = l2 == null ? null : str(l2.get("newScreen"));
		l2ShapeHost = l2 == null || l2.get("shapeHost") == null ? null : new MethodRef((String) l2.get("shapeHost"));
		l2ShapeNew = l2 == null ? null : str(l2.get("shapeNew"));
		l2EntryGui = l2 == null ? null : str(l2.get("entryGui"));
		l2EntryCtorDesc = l2 == null ? null : str(l2.get("guiCtorDesc"));
		l2EntryPlayerField = l2 == null ? null : str(l2.get("entryPlayerField"));
		l2EntryInventoryField = l2 == null ? null : str(l2.get("entryInventoryField"));
		l2EntryStacksField = l2 == null ? null : str(l2.get("entryStacksField"));
		Object rr = l2 == null ? null : l2.get("rebuildRefs");
		l2RebuildRefs = rr instanceof Map ? map(rr) : null;
		Object cr = l2 == null ? null : l2.get("containerRefs");
		l2ContainerRefs = cr instanceof Map ? map(cr) : null;
		Object pk = l2 == null ? null : l2.get("pickerRefs");
		l2PickerRefs = pk instanceof Map ? map(pk) : null;
		Object pn = l2 == null ? null : l2.get("panelRefs");
		l2PanelRefs = pn instanceof Map ? map(pn) : null;
		l2PanelHost = l2PanelRefs == null || l2PanelRefs.get("host") == null ? null
				: new MethodRef((String) l2PanelRefs.get("host"));
		l2PanelFill = l2PanelRefs == null || l2PanelRefs.get("fill") == null ? null
				: new MethodRef((String) l2PanelRefs.get("fill"));
		Object cslot = l2ContainerRefs == null ? null : l2ContainerRefs.get("clickMethod");
		l2ClickMethod = cslot == null ? null : new MethodRef((String) cslot);
		l2CarriedField = l2ContainerRefs == null ? null : str(l2ContainerRefs.get("carriedField"));
		l2CarriedInvField = l2ContainerRefs == null ? null : str(l2ContainerRefs.get("carriedInvField"));
		l2ScreenField = l2ContainerRefs == null ? null : str(l2ContainerRefs.get("screenField"));
		Object wc = l2ContainerRefs == null ? null : l2ContainerRefs.get("wheelCall");
		l2WheelCall = wc == null ? null : new MethodRef((String) wc);
		Object wh = l2ContainerRefs == null ? null : l2ContainerRefs.get("wheelHost");
		l2WheelHost = wh == null ? null : new MethodRef((String) wh);

		Object wo = map(root.get("layers")).get("wear");
		Map<String, Object> wear = wo instanceof Map ? map(wo) : null;
		wearSuppress = wear != null && Boolean.TRUE.equals(wear.get("suppress"));
		Object wa = wear == null ? null : wear.get("anchor");
		wearAnchor = wa == null ? null : new MethodRef((String) wa);
		wearDamageField = wear == null ? null : str(wear.get("damageField"));
		Object ngo = wear == null ? null : wear.get("nativeGate");
		Map<String, Object> ngate = ngo instanceof Map ? map(ngo) : null;
		wearNativePlayer = ngate == null ? null : str(ngate.get("playerClass"));
		wearNativeCapField = ngate == null ? null : str(ngate.get("capField"));
		wearNativeCapFlag = ngate == null ? null : str(ngate.get("capFlagField"));
		Object no = map(root.get("layers")).get("neutral");
		Map<String, Object> neutral = no instanceof Map ? map(no) : null;
		Object na = neutral == null ? null : neutral.get("anchor");
		neutralAnchor = na == null ? null : new MethodRef((String) na);
		neutralListField = neutral == null ? null : str(neutral.get("playerListField"));
		Object nma = neutral == null ? null : neutral.get("mobAnchor");
		neutralMobAnchor = nma == null ? null : new MethodRef((String) nma);
		Object nmc = neutral == null ? null : neutral.get("mobCall");
		neutralMobCall = nmc == null ? null : new MethodRef((String) nmc);
		Object l3o = map(root.get("layers")).get("L3");
		Map<String, Object> l3 = l3o instanceof Map ? map(l3o) : null;
		l3Available = l3 != null && Boolean.TRUE.equals(l3.get("available"));
		l3Gen = l3 == null ? null : str(l3.get("gen"));
		l3EntryMethod = l3 == null || l3.get("entryMethod") == null ? null : new MethodRef((String) l3.get("entryMethod"));
		l3EntryGui = l3 == null ? null : str(l3.get("guiInventoryClass"));
		l3EntryCtorDesc = l3 == null ? null : str(l3.get("guiCtorDesc"));
		l3EntryPlayerField = l3 == null ? null : str(l3.get("entryPlayerField"));
		l3DisplayMethod = l3 == null ? null : str(l3.get("displayMethod"));
		l3NewGui = l3 == null ? null : str(l3.get("newGui"));
		l3PlayerClass = l3 == null ? null : str(l3.get("playerClass"));
		l3RenderEngineField = l3 == null ? null : str(l3.get("renderEngineField"));
		l3CarriedStackField = l3 == null ? null : str(l3.get("carriedStackField"));
		l3EntryInventoryField = l3 == null ? null : str(l3.get("entryInventoryField"));
		l3EntryArmorField = l3 == null ? null : str(l3.get("entryArmorField"));
		l3SupplyBlockField = l3 == null ? null : str(l3.get("supplyBlockField"));
		l3SupplyItemField = l3 == null ? null : str(l3.get("supplyItemField"));
		l3GameModeField = l3 == null ? null : str(l3.get("gameModeField"));
		Object pc = l3 == null ? null : l3.get("playerCtor");
		l3PlayerCtor = pc == null ? null : new MethodRef((String) pc);
		l3FontField = l3 == null ? null : str(l3.get("fontField"));
		l3FontDrawMethod = l3 == null ? null : str(l3.get("fontDrawMethod"));
		l3ControllerClass = l3 == null ? null : str(l3.get("controllerClass"));
		l3ControllerField = l3 == null ? null : str(l3.get("controllerField"));
		l3ControllerCtorArg = l3 == null ? null : str(l3.get("controllerCtorArg"));
		Object plo = map(root.get("layers")).get("placeRefs");
		Map<String, Object> place = plo instanceof Map ? map(plo) : null;
		// 5K：bedrockField 双源——containerRefs 优先（5J 容器代），缺位回退 placeRefs（Indev picker 代）。
		String bedrock = l2ContainerRefs == null ? null : str(l2ContainerRefs.get("bedrockField"));
		if (bedrock == null && place != null) {
			bedrock = str(place.get("bedrockField"));
		}
		l2BedrockField = bedrock;
		placeHost = place == null || place.get("placeHost") == null ? null
				: new MethodRef((String) place.get("placeHost"));
		placeShape = place == null ? null : str(place.get("callShape"));
		Object pu = place == null ? null : place.get("useMethod");
		placeUse = pu == null ? null : new MethodRef((String) pu);
		placeSizeField = place == null ? null : str(place.get("stackSizeField"));
		placeDamageField = place == null ? null : str(place.get("stackDamageField"));
		placeSwingMc = place == null ? null : str(place.get("swingMcField"));
		placeSwingIr = place == null ? null : str(place.get("swingIrField"));
		Object sw = place == null ? null : place.get("swingMethod");
		placeSwingMethod = sw == null ? null : new MethodRef((String) sw);
		Object flo = map(root.get("layers")).get("flyRefs");
		Map<String, Object> fly = flo instanceof Map ? map(flo) : null;
		flySpTick = fly == null || fly.get("spTick") == null ? null
				: new MethodRef((String) fly.get("spTick"));
		Object fu = fly == null ? null : fly.get("updateCall");
		flyUpdateCall = fu == null ? null : new MethodRef((String) fu);
		Object fs = fly == null ? null : fly.get("superTick");
		flySuperTick = fs == null ? null : new MethodRef((String) fs);
		Object fm = fly == null ? null : fly.get("moveHost");
		flyMoveHost = fm == null ? null : new MethodRef((String) fm);
		flyMoveCall = fly == null ? null : str(fly.get("moveCall"));
		Object fmm = fly == null ? null : fly.get("moveMethod");
		flyMoveMethod = fmm == null ? null : new MethodRef((String) fmm);
		flyFactorCall = fly == null ? null : str(fly.get("factorCall"));
		flyFactorOwner = fly == null ? null : str(fly.get("factorOwner"));
		Object frs = fly == null ? null : fly.get("factorRecvSlot");
		flyFactorRecvSlot = frs instanceof Number ? ((Number) frs).intValue() : 0;
		flyEndFix = fly != null && Boolean.TRUE.equals(fly.get("endFix"));
		flyInputField = fly == null ? null : str(fly.get("movementInputField"));
		flyJumpField = fly == null ? null : str(fly.get("jumpInputField"));
		flyJumpKeysArray = fly == null ? null : str(fly.get("jumpKeysArray"));
		Object jidx = fly == null ? null : fly.get("jumpIndex");
		flyJumpIndex = jidx instanceof Number ? ((Number) jidx).intValue() : -1;
		flyJumpPollKeys = fly == null ? null : str(fly.get("jumpPollKeys"));
		flySneakField = fly == null ? null : str(fly.get("sneakInputField"));
		flyMotYField = fly == null ? null : str(fly.get("motYField"));
		flyOnGroundField = fly == null ? null : str(fly.get("onGroundField"));
	}

	/** `owner|name:desc` → owner（3C 链字段三元面助手）。 */
	public static String refOwner(String ownerPipeNameDesc) {
		int p = ownerPipeNameDesc.indexOf('|');
		return p < 0 ? null : ownerPipeNameDesc.substring(0, p);
	}

	/** `owner|name:desc` → `name:desc`。 */
	public static String refField(String ownerPipeNameDesc) {
		int p = ownerPipeNameDesc.indexOf('|');
		return p < 0 ? null : ownerPipeNameDesc.substring(p + 1);
	}

	/** `name:desc` → name。 */
	/** 5Q PANEL 布局常数读键（缺键＝回退默认，非负裁定面）。 */
	public static int intRef(Map<String, Object> m, String k, int def) {
		Object o = m == null ? null : m.get(k);
		return o instanceof Number ? ((Number) o).intValue() : def;
	}

	public static String fieldName(String nameDesc) {
		int c = nameDesc.indexOf(':');
		return c < 0 ? nameDesc : nameDesc.substring(0, c);
	}

	/** `owner|name:desc` → `name:desc`（5M carriedInvField 形状对榫面＝CSLOT 守卫按名匹 GETFIELD）。 */
	public static String bareField(String ownerNameDesc) {
		int p = ownerNameDesc.indexOf('|');
		return p < 0 ? ownerNameDesc : ownerNameDesc.substring(p + 1);
	}

	/** `name:desc` → name（方法面同形助手）。 */
	public static String methodName(String nameDesc) {
		return fieldName(nameDesc);
	}

	/** `name:desc` → desc。 */
	public static String fieldDesc(String nameDesc) {
		int c = nameDesc.indexOf(':');
		return c < 0 ? null : nameDesc.substring(c + 1);
	}

	/** `name:desc` → desc（方法面同形助手）。 */
	public static String methodDesc(String nameDesc) {
		return fieldDesc(nameDesc);
	}

	static String str(Object o) {
		return o == null ? null : (String) o;
	}

	@SuppressWarnings("unchecked")
	static Map<String, Object> map(Object o) {
		if (!(o instanceof Map)) {
			throw new IllegalArgumentException("expected JSON object");
		}
		return (Map<String, Object>) o;
	}

	static List<String> strList(Object o) {
		List<String> l = new ArrayList<String>();
		if (o instanceof List) {
			for (Object e : (List<?>) o) {
				l.add((String) e);
			}
		}
		return l;
	}

	static List<MethodRef> refs(Object o) {
		List<MethodRef> l = new ArrayList<MethodRef>();
		if (o instanceof List) {
			for (Object e : (List<?>) o) {
				l.add(new MethodRef((String) e));
			}
		}
		return l;
	}

	public static final class MethodRef {
		public final String owner;
		public final String name;
		public final String desc;

		MethodRef(String triple) {
			String[] p = triple.split("\\|");
			if (p.length != 3) {
				throw new IllegalArgumentException("bad method triple: " + triple);
			}
			owner = p[0];
			name = p[1];
			desc = p[2];
		}
	}
}
