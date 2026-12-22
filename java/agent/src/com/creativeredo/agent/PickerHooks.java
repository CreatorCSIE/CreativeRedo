package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Phase 2 重建路运行期挂载（spec §4）：AnchorTransformer RETARGET 把 0110 现靶
 * c/c.a()V 法体替换为 openPicker(controller, version)——本类反射取 mc、造
 * PickerScreen0110、经锚表 displayMethod 挂载；点击落格 pickBlock 同样全反射。
 * 混淆名一律来自锚表 layers.L2（rebuildRefs/supplyList），代码零硬编码分支（AGENTS.md 锚表纪律）。
 * 任何异常只打日志，绝不炸游戏（Phase 0 冒烟纪律）。
 */
public final class PickerHooks {

	private static volatile Anchor anchor;

	// ---- 5Q PANEL 原生盘面板底自适应（flagOnly 盘面，21a_01 溢出案，用户裁定 2026-12-22） ----
	private static volatile Anchor panelAnchor;
	private static volatile PanelResolved panelRes;

	static final class PanelResolved {
		Field height;
		Field list;
		Method fill;
		int cols = 8;
		int pitch = 24;
		int gyOff = -48;
		int margin = 12;
		int floor = 180;
	}

	/** install 侧登记（CreativeRedoHooks flagOnly 支）：panelRefs 缺位＝无操作。 */
	public static void armPanel(Anchor a) {
		panelAnchor = a;
		panelRes = null;
	}

	/** PANEL 换发挂点：原 fillGradient(x1,y1,x2,y2,c1,c2) 调用尾追加 ALOAD this 换发本法——
	 *  面板底＝max(floor, h/2 + rows*pitch + gyOff + margin)（rows＝ceil(供源数/cols)，5P 同制＝
	 *  扫描语义的布局推论；≤4 行＝floor 原形零变化）。任何缺件＝原 y2 直通，绝不炸游戏。 */
	public static void panelFill(int x1, int y1, int x2, int y2, int c1, int c2, Object screen) {
		try {
			PanelResolved p = panelRes;
			if (p == null) {
				p = resolvePanel(screen.getClass());
				panelRes = p;
			}
			if (p.fill == null) {
				return;
			}
			int n = 0;
			if (p.list != null && p.height != null) {
				Object l = p.list.get(null);
				n = l instanceof List ? ((List<?>) l).size() : 0;
			}
			if (n > 0) {
				int h = p.height.getInt(screen);
				int bot = h / 2 + ((n + p.cols - 1) / p.cols) * p.pitch + p.gyOff + p.margin;
				if (bot > p.floor) {
					y2 = Math.max(y2, bot);
				}
			}
			if (java.lang.reflect.Modifier.isStatic(p.fill.getModifiers())) {
				p.fill.invoke(null, x1, y1, x2, y2, c1, c2);
			} else {
				p.fill.invoke(screen, x1, y1, x2, y2, c1, c2);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] panelFill FAILED: " + t);
		}
	}

	private static PanelResolved resolvePanel(Class<?> cls) {
		PanelResolved p = new PanelResolved();
		Anchor a = panelAnchor;
		try {
			if (a == null || a.l2PanelRefs == null || a.l2PanelFill == null) {
				return p;
			}
			p.cols = Anchor.intRef(a.l2PanelRefs, "cols", p.cols);
			p.pitch = Anchor.intRef(a.l2PanelRefs, "pitch", p.pitch);
			p.gyOff = Anchor.intRef(a.l2PanelRefs, "gyOff", p.gyOff);
			p.margin = Anchor.intRef(a.l2PanelRefs, "margin", p.margin);
			p.floor = Anchor.intRef(a.l2PanelRefs, "floor", p.floor);
			String hf = Anchor.fieldName((String) a.l2PanelRefs.get("height"));
			String fn = a.l2PanelFill.name;
			for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
				if (p.height == null && hf != null) {
					try {
						Field f = c.getDeclaredField(hf);
						if (f.getType() == int.class) {
							f.setAccessible(true);
							p.height = f;
						}
					} catch (NoSuchFieldException ignored) {
					}
				}
				if (p.fill == null) {
					try {
						Method m = c.getDeclaredMethod(fn, Integer.TYPE, Integer.TYPE, Integer.TYPE,
								Integer.TYPE, Integer.TYPE, Integer.TYPE);
						m.setAccessible(true);
						p.fill = m;
					} catch (NoSuchMethodException ignored) {
					}
				}
			}
			String sl = a.l2SupplyList;
			if (sl != null) {
				String cf = sl.substring(0, sl.indexOf(':'));
				int d = cf.lastIndexOf('.');
				Class<?> lc = Class.forName(cf.substring(0, d).replace('/', '.'), false,
						cls.getClassLoader());
				Field f = lc.getDeclaredField(cf.substring(d + 1));
				f.setAccessible(true);
				p.list = f;
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] panel resolve FAILED: " + t);
		}
		return p;
	}

	private PickerHooks() {
	}

	/** RETARGET 注入体挂点（0110＝背包键 I 的 Creative 控制器路；SP 控制器在位时不被调用＝天然不误伤）。 */
	public static void openPicker(Object controller, String versionKey) {
		try {
			doOpen(controller, versionKey);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] openPicker FAILED " + versionKey + ": " + t);
			t.printStackTrace(System.out);
		}
	}

	/** CSLOT 织入守卫挂点（0130 r8，design-0130c §6）：GuiContainer 点击态机首查——
	 *  创造盘（CreativeClickSink）供给槽点击由盘类 infiniteClick 接管返 true（织入体即 RETURN），
	 *  其余（原生盘/热键栏/窗外）恒 false 透传基类状态机＝零影响。异常保守放行。 */
	public static boolean containerClick(Object gui, int x, int y, int button) {
		try {
			if (gui instanceof CreativeClickSink) {
				return ((CreativeClickSink) gui).creativeClick(x, y, button);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] containerClick FAILED: " + t);
		}
		return false;
	}

	/** WHEEL 织入挂点（0130 r8）：runTick 滚轮读点换装——创造盘在位⇒交盘类分页消费＋返 0
	 *  （热键栏不动，b1.8 语义）；否则原值透传（原生行为零变化）。 */
	public static int stealWheel(Object screen, int wheel) {
		try {
			if (wheel != 0 && screen instanceof CreativeClickSink) {
				((CreativeClickSink) screen).creativeWheel(wheel);
				return 0;
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] stealWheel FAILED: " + t);
		}
		return wheel;
	}

	private static void doOpen(Object controller, String versionKey) throws Exception {
		Anchor a = AnchorRegistry.byVersion(versionKey);
		if (a == null || !a.l2Available || !"rebuild".equals(a.l2Mode)) {
			return;
		}
		Object mc = get(controller, Anchor.fieldName(a.baseMcField));
		if (mc == null) {
			System.out.println("[CreativeRedo] " + versionKey + ": picker no Minecraft ref in controller");
			return;
		}
		anchor = a;
		// 5F-0f（design-5f0f §5）：containerRefs.engine==true＝RETARGET 路换道——ShellFactory
		// 运行时薄壳（盘语义全住引擎＋锚表，玩家库存＝rebuildRefs 三跳自取，无 ENTRY 实参语境）；
		// 失败返 null＝续走下方 l2NewScreen 路（5H-i 后已转正靶该键已删＝落 no-op 守卫）。
		if (a.l2ContainerRefs != null && Boolean.TRUE.equals(a.l2ContainerRefs.get("engine"))) {
			Object pInv = playerInventory(mc);
			if (pInv != null) {
				Object shell = ShellFactory.open(mc, pInv, a);
				if (shell != null) {
					display(mc, shell);
					System.out.println("[CreativeRedo] " + versionKey + ": engine container opened (RETARGET)");
					return;
				}
			}
			System.out.println("[CreativeRedo] " + versionKey + ": engine FAILED, leaf fallback");
		}
		// 5H（design-picker-engine §2.2）：pickerRefs.engine==true＝picker 引擎换道——
		// ShellFactory 薄壳（extends pickerBase 覆写 draw/click 转发 PickerCore，语义常数
		// 住 Core＋接入形状住表，零新织入种别）；失败返 null＝续走下方 l2NewScreen 路
		// （5H-i 后转正靶该键已删＝落 no-op 守卫；引擎＝唯一活路）。
		if (a.l2PickerRefs != null && Boolean.TRUE.equals(a.l2PickerRefs.get("engine"))) {
			Object shell = ShellFactory.openPicker(mc, a);
			if (shell != null) {
				display(mc, shell);
				System.out.println("[CreativeRedo] " + versionKey + ": engine picker opened (RETARGET)");
				return;
			}
			System.out.println("[CreativeRedo] " + versionKey + ": picker engine FAILED, leaf fallback");
		}
		// 5F-0d：盘类按锚表 l2NewScreen 反射装载（壳族制式＝0110 谱复用 PickerScreen0110／
		// b/i 壳＝PickerScreen0122／c/m 壳＝PickerScreen1231，src-5g 隔离编译树）。
		// 硬编 0110 系 0122 窗实证炸点（VerifyError＝背包顶死），禁回退。
		// 5F-0e 定版：0124-1＝初代容器骨架自造创造盘 PickerScreen0124（b/s 子类，b1.8 真源
		// 常数，案卷 §3c 5F-0e 条——中途「原生库存屏＝0124-2 真源形」误判已撤回）。
		// 5H-i（用户裁定 2026-12-20）：七死叶已删（全靶 engine 转正＝编译盘系死重＋插桩
		// 找错坑源），l2NewScreen 缺位＝引擎唯一路，保守不开屏（原生/SP 语义不误伤）。
		if (a.l2NewScreen == null) {
			System.out.println("[CreativeRedo] " + versionKey + ": no leaf (engine-only), leave screen alone");
			return;
		}
		Object screen = Class.forName(a.l2NewScreen).getConstructor().newInstance();
		display(mc, screen);
		System.out.println("[CreativeRedo] " + versionKey + ": rebuilt picker opened ("
				+ a.l2NewScreen + ")");
	}

	/** 0130 ENTRY 换轨挂点（design-0130 §2）：ContainerScreens 在 L3 缺位且 L2-rebuild/container 时
	 *  转入——创造控制器在位⇒按 mode 分路造盘（container＝ctor(La/b;)V 直链实例化，design-0130c §1；
	 *  rebuild＝无参 ctor 试点路；锚表驱动零硬编码）；否则回落原生盘
	 *  （l2EntryGui 反射 ctor，arg1=玩家库存＝ENTRY 换发已喂）＝SP 语义不误伤。异常只打日志。 */
	public static void openPickerScreen(Object mc, Object inventory, Object stacks, String versionKey) {
		try {
			doOpenScreen(mc, inventory, stacks, versionKey);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] openPickerScreen FAILED " + versionKey + ": " + t);
			t.printStackTrace(System.out);
		}
	}

	private static void doOpenScreen(Object mc, Object inventory, Object stacks, String versionKey) throws Exception {
		Anchor a = AnchorRegistry.byVersion(versionKey);
		if (a == null || !a.l2Available || a.l2EntryGui == null
				|| (!"rebuild".equals(a.l2Mode) && !"container".equals(a.l2Mode))) {
			return;
		}
		if (!CreativeRedoHooks.creativeActive()) {
			nativePicker(a, mc, inventory, stacks);
			return;
		}
		// volatile 渲染缓存（renderBlocks/blockById/tmLoad…）按当前锚惰性建——两锚不同跑，复用安全。
		anchor = a;
		if ("container".equals(a.l2Mode)) {
			// 引擎路（design-container-engine §2.2，b1.6.6 首靶）：engine:true＝换道 ShellFactory
			// 运行时薄壳（arg1＝ENTRY 换发实参，beta 代＝玩家）；失败返 null 续走现编译盘路。
			if (a.l2ContainerRefs != null && Boolean.TRUE.equals(a.l2ContainerRefs.get("engine"))) {
				Object shell = ShellFactory.open(mc, inventory, a);
				if (shell != null) {
					display(mc, shell);
					System.out.println("[CreativeRedo] " + versionKey + ": engine container opened");
					return;
				}
				// 引擎失败＝直落原生盘（生成壳 ctor 面与编译盘不同形，不回退 newScreen 路）。
				nativePicker(a, mc, inventory, stacks);
				return;
			}
			// r7 批（design-0130c §1）：容器形盘 ctor＝(Lnet/minecraft/a/b;)V 与原生 b/a/d 同形，
			// 参数型从 l2EntryCtorDesc 解析，实参＝ENTRY 换发的 arg1（玩家库存 M）。
			// 5H-i：编译盘已删靶（0130/0223 engine:true）此路不可达；新容器靶未开 engine＝
			// 须自登 newScreen，缺位＝保守不开屏。
			if (a.l2NewScreen == null) {
				System.out.println("[CreativeRedo] " + versionKey + ": no leaf (engine-only), leave screen alone");
				return;
			}
			String param = a.l2EntryCtorDesc.substring(2, a.l2EntryCtorDesc.indexOf(';'));
			Class<?> pCls = Class.forName(param.replace('/', '.'), false, gameLoader());
			Object screen = Class.forName(a.l2NewScreen.replace('/', '.'), false, gameLoader())
					.getConstructor(pCls).newInstance(inventory);
			display(mc, screen);
			System.out.println("[CreativeRedo] " + versionKey + ": creative container opened ("
					+ a.l2NewScreen + ")");
			return;
		}
		// 5H-i：rebuild 分路同守卫（在册 rebuild 靶全 engine:true＝此路死；防未来误配）。
		if (a.l2NewScreen == null) {
			System.out.println("[CreativeRedo] " + versionKey + ": no leaf (engine-only), leave screen alone");
			return;
		}
		Object screen = Class.forName(a.l2NewScreen.replace('/', '.'), false, gameLoader())
				.getDeclaredConstructor().newInstance();
		display(mc, screen);
		System.out.println("[CreativeRedo] " + versionKey + ": rebuilt picker opened ("
				+ a.l2NewScreen + ")");
	}

	/** 原生回落（SP 在位）：l2EntryGui ctor 参数表从 l2EntryCtorDesc 解析——单参照形
	 *  （0130 b/a/d(Lnet/minecraft/a/b;)V）实参＝arg1；5M 后 Alpha 代双参形
	 *  （(Lfy;[Leo;)V）arg1=玩家库存、arg2=栈数组（entrySwap F3 段换发）依位喂。 */
	private static void nativePicker(Anchor a, Object mc, Object inventory, Object stacks) throws Exception {
		if (a.l2EntryCtorDesc == null) {
			System.out.println("[CreativeRedo] " + a.version + ": no native picker ctor refs, leave screen alone");
			return;
		}
		anchor = a; // display() 读 l2DisplayMethod/l2PickerBase。
		ClassLoader loader = mc.getClass().getClassLoader();
		java.util.List<String> params = ContainerScreens.paramNames(a.l2EntryCtorDesc);
		Class<?>[] types = new Class<?>[params.size()];
		Object[] args = new Object[params.size()];
		for (int i = 0; i < types.length; i++) {
			types[i] = Class.forName(params.get(i), false, loader);
			args[i] = i == 0 ? inventory : stacks;
		}
		Object screen = Class.forName(a.l2EntryGui.replace('/', '.'), false, loader)
				.getConstructor(types).newInstance(args);
		display(mc, screen);
	}

	/** PickerScreen0110 构造期读名单（Session.registeredBlocksList 谱，锚表 supplyList 钉名）。 */	@SuppressWarnings("unchecked")
	static List<Object> supply() throws Exception {
		Anchor a = anchor;
		if (a == null || a.l2SupplyList == null) {
			return Collections.emptyList();
		}
		String ref = a.l2SupplyList; // owner.name:desc
		int colon = ref.indexOf(':');
		String left = ref.substring(0, colon);
		int dot = left.lastIndexOf('.');
		Class<?> owner = Class.forName(left.substring(0, dot).replace('/', '.'), false, gameLoader());
		Field f = owner.getDeclaredField(left.substring(dot + 1));
		f.setAccessible(true);
		Object v = f.get(null);
		return v instanceof List ? (List<Object>) v : Collections.emptyList();
	}

	/** 块 id＝rebuildRefs.blockIdField（0110=m.aj，public final I）。 */
	static int blockId(Object block) throws Exception {
		Object v = get(block, Anchor.fieldName(ref("blockIdField")));
		return v instanceof Integer ? ((Integer) v).intValue() : -1;
	}

	// ---- 0.30 语义图标渲染（v5 用户裁定：方块渲染非 ID 数字；配方＝0110 GuiInventory.b(III)V 方块支原样） ----

	private static volatile Object renderBlocks;
	private static volatile java.lang.reflect.Method iconMethod;
	private static volatile Object[] blockRegistry;
	private static volatile java.lang.reflect.Method tmLoad;

	/** new RenderBlocks(a.c.a)——GuiInventory 构造同款（本窗 javap 实证单参 ctor）。 */
	static Object renderBlocks() throws Exception {
		Object rb = renderBlocks;
		if (rb != null) {
			return rb;
		}
		ClassLoader loader = gameLoader();
		Class<?> icons = Class.forName(((String) ref("iconsClass")).replace('/', '.'), false, loader);
		Object inst = icons.getDeclaredField(Anchor.fieldName((String) ref("iconsField"))).get(null);
		Class<?> fCls = Class.forName(((String) ref("renderBlocksClass")).replace('/', '.'), false, loader);
		rb = fCls.getConstructor(icons).newInstance(inst);
		iconMethod = fCls.getDeclaredMethod(Anchor.methodName((String) ref("iconDrawMethod")),
				blockClass(loader));
		iconMethod.setAccessible(true); // f.a(m)V public final，a(III)V 宿主代际差异兜底
		renderBlocks = rb;
		return rb;
	}

	/** m.d[]＝public static final Block[] 注册表（id 索引，本窗 javap 实证）。 */
	static Object blockById(int id) throws Exception {
		Object[] reg = blockRegistry;
		if (reg == null) {
			Class<?> m = blockClass(gameLoader());
			java.lang.reflect.Field f = m.getDeclaredField(Anchor.fieldName((String) ref("blockArrayField")));
			f.setAccessible(true);
			reg = (Object[]) f.get(null);
			blockRegistry = reg;
		}
		return (id >= 0 && id < reg.length) ? reg[id] : null;
	}

	/** 方块注册表数组（5P picker blockScan 供源＝惰性装载与 blockById 同源；装载借道 blockById）。 */
	static Object[] blockArray() throws Exception {
		Object[] reg = blockRegistry;
		if (reg == null) {
			blockById(-1); // 仅触发惰性装载（-1＝越界返 null 不触碰元素）
			reg = blockRegistry;
		}
		return reg;
	}

	/** mc.l.a("/terrain.png")→GL 纹理号（TextureManager public final，GuiInventory 同径）。 */
	static int terrainTex(Object mc) throws Exception {
		return texture(mc, (String) ref("terrainPath"));
	}

	/** 通用纹理加载（r7 容器批）：mc.m.a(path)→GL 纹理号——agent jar 内置 /gui/cr_creative.png
	 *  与原生盘同径（系统类路径资源，TextureManager 直读）。 */
	static int texture(Object mc, String path) throws Exception {
		java.lang.reflect.Method m = tmLoad;
		ClassLoader loader = mc.getClass().getClassLoader();
		if (m == null) {
			Object tm = get(mc, Anchor.fieldName((String) ref("tmField")));
			m = tm.getClass().getDeclaredMethod(Anchor.methodName((String) ref("tmLoadMethod")), String.class);
			m.setAccessible(true);
			tmLoad = m;
		}
		Object tm = get(mc, Anchor.fieldName((String) ref("tmField")));
		return ((Integer) m.invoke(tm, path)).intValue();
	}

	/** f.a(Block)＝等轴方块图标（GL 矩阵由调用侧摆好，同 GuiInventory.b(III)V 方块支）。 */
	static void drawBlock(Object rb, Object block) throws Exception {
		iconMethod.invoke(rb, block);
	}

	/**
	 * RenderHelper.enable/disableStandardItemLighting（锚表 renderHelperClass＋lightOn/OffMethod，
	 * 本窗树证 c.b()V/c.a()V 静态）。v12 用户裁定：hover 框与图标须带物品光照绘制（1223 鲜蓝框
	 * ＋受光立方体的来源）；disable 收尾＝LIGHTING/LIGHT0/1/COLOR_MATERIAL 全关，与 GuiIngame
	 * 每帧收尾态一致＝零泄漏（v11 暗幕教训）。
	 */
	static void itemLighting(boolean on) throws Exception {
		java.lang.reflect.Method m = on ? lightOn : lightOff;
		if (m == null) {
			ClassLoader loader = gameLoader();
			Class<?> rh = Class.forName(((String) ref("renderHelperClass")).replace('/', '.'), false, loader);
			m = rh.getDeclaredMethod(Anchor.methodName((String) ref(on ? "lightOnMethod" : "lightOffMethod")));
			m.setAccessible(true);
			if (on) {
				lightOn = m;
			} else {
				lightOff = m;
			}
		}
		m.invoke(null);
	}

	private static volatile java.lang.reflect.Method lightOn;
	private static volatile java.lang.reflect.Method lightOff;

	private static Class<?> blockClass(ClassLoader loader) throws ClassNotFoundException {
		return Class.forName(((String) ref("blockClass")).replace('/', '.'), false, loader);
	}

	/** 0124-1 容器形盘挂点（5F-0e）：玩家库存对象——worldField→playerField→inventoryField
	 *  三跳反射（锚表驱动零硬编码，doPick 同链前段）；失败返 null＝盘退化为纯供给区。 */
	static Object playerInventory(Object mc) {
		try {
			Object world = get(mc, Anchor.fieldName(ref("worldField")));
			if (world == null) {
				return null;
			}
			Object player = get(world, Anchor.fieldName(ref("playerField")));
			if (player == null) {
				return null;
			}
			return get(player, Anchor.fieldName(ref("inventoryField")));
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] playerInventory FAILED: " + t);
			return null;
		}
	}

	/** 窗外丢弃（5F-0e r15 用户勘正：b1.8 GCC L63-80＋0124-1 原生 b/s 窗外支皆**生成掉落物实体**
	 *  （非凭空消失）＝盘严格语义一致戒律）。反射链同原生 @231-312：mc.f(=dropHostField，本窗
	 *  javap 实证 g/a extends a/b/c/a＝LocalPlayer，非控制器)→player.a(stack)(=dropMethod，
	 *  声明于父类 EntityPlayer.dropPlayerItem)，混淆名全锚表驱动零硬编码；异常只打日志不炸游戏。 */
	private static volatile java.lang.reflect.Method dropM;

	static void dropStack(Object mc, Object stack) {
		if (stack == null) {
			return;
		}
		try {
			Object controller = get(mc, Anchor.fieldName(ref("dropHostField")));
			if (controller == null) {
				return;
			}
			java.lang.reflect.Method m = dropM;
			if (m == null) {
				// drop 法可能声明在 controller 父类（invokevirtual 符号引用可指继承法，本窗
				// NoSuchMethodException 实证）＝沿继承链找，同 get() 字段制式。
				String name = Anchor.methodName((String) ref("dropMethod"));
				for (Class<?> c = controller.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
					try {
						m = c.getDeclaredMethod(name, stack.getClass());
						m.setAccessible(true);
						dropM = m;
						break;
					} catch (NoSuchMethodException ignored) {
					}
				}
			}
			if (m != null) {
				m.invoke(controller, stack);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] dropStack FAILED: " + t);
		}
	}

	/** 0124-1 ghost 光标挂载名（5F-0e r09：盘类把影子光标经基类光标字段走原生绘制路，
	 *  字段字母锚表 carriedField 驱动＝零硬编码；缺锚返 null＝盘不显光标，保守退化）。 */
	static String carriedFieldName() {
		Anchor a = anchor;
		if (a == null) {
			return null;
		}
		if (a.l2CarriedField != null) {
			return Anchor.fieldName(a.l2CarriedField);
		}
		// 5M 后 Alpha 代＝carriedInvField（owner|name:desc）去 owner 同制。
		return a.l2CarriedInvField == null ? null
				: Anchor.fieldName(Anchor.bareField(a.l2CarriedInvField));
	}

	/** 点击落格（0.30-c 语义）：mainInventory[selected]=new ItemStack(id)＋关屏；供给不受库存限制。 */
	static void pickBlock(Object mc, int id) {
		try {
			doPick(mc, id);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] pickBlock FAILED: " + t);
			t.printStackTrace(System.out);
		}
	}

	private static void doPick(Object mc, int id) throws Exception {
		Object world = get(mc, Anchor.fieldName(ref("worldField")));
		if (world == null) {
			return;
		}
		Object player = get(world, Anchor.fieldName(ref("playerField")));
		if (player == null) {
			return;
		}
		Object inv = get(player, Anchor.fieldName(ref("inventoryField")));
		Object[] stacks = (Object[]) get(inv, Anchor.fieldName(ref("stackArrayField")));
		Number sel = (Number) get(inv, Anchor.fieldName(ref("selectedField")));
		if (stacks == null || sel == null) {
			return;
		}
		int i = sel.intValue();
		if (i < 0 || i >= stacks.length) {
			return;
		}
		Class<?> stack = Class.forName(((String) rebuildRefs().get("stackClass")).replace('/', '.'),
				false, mc.getClass().getClassLoader());
		// 5H 勘正（1231 可读源双榫，本窗）：0.31-1231 代 `ItemStack(int)`＝只写 **iconIndex**
		// （itemID=-1＝假物品，官方 replaceSlot 形＝new ItemStack(Block.blocksList[id])），
		// 0110 代起 (I)V 才写 itemID＝制式代差。stackWriteMode:"blockCtor"＝走 (LBlock;)V
		// 构造（blockClass 声明型查 ctor，实例多匿名子类＝禁 getConstructor(inst.getClass())）；
		// 缺省＝(I)V 直写（0110/0122 关账路零回归）。
		Object written;
		if ("blockCtor".equals(rebuildRefs().get("stackWriteMode"))) {
			Object blk = blockById(id);
			if (blk == null) {
				return;
			}
			Class<?> blkCls = Class.forName(((String) ref("blockClass")).replace('/', '.'), false,
					mc.getClass().getClassLoader());
			written = stack.getConstructor(blkCls).newInstance(blk);
		} else {
			written = stack.getConstructor(int.class).newInstance(id);
		}
		stacks[i] = written;
		display(mc, null); // 关屏（0110 代际＝游戏原生关屏路，ESC 同径）
	}

	private static void display(Object mc, Object screen) throws Exception {
		Anchor a = anchor;
		Anchor.MethodRef dm = a.l2DisplayMethod;
		ClassLoader loader = mc.getClass().getClassLoader();
		Class<?> dCls = Class.forName(dm.owner.replace('/', '.'), false, loader);
		Class<?> base = Class.forName(a.l2PickerBase.replace('/', '.'), false, loader);
		Method m = dCls.getDeclaredMethod(dm.name, base);
		m.setAccessible(true);
		m.invoke(mc, screen);
	}

	private static String ref(String key) {
		return (String) rebuildRefs().get(key);
	}

	private static Map<String, Object> rebuildRefs() {
		Map<String, Object> m = anchor == null ? null : anchor.l2RebuildRefs;
		if (m == null) {
			throw new IllegalStateException("picker rebuildRefs absent");
		}
		return m;
	}

	/** 盘类与游戏类同系统一系统类路径（-cp 单加载器形态）。取 PickerHooks 自身 loader 而非
	 *  PickerScreen0110.class——0130 运行期引用 0110 盘类会触发其 VerifyError（b/g 谱系不同形，
	 *  本窗实跑实证），换轨路必须对 0110 类零触碰。 */
	private static ClassLoader gameLoader() {
		return PickerHooks.class.getClassLoader();
	}

	/** 层级遍历取字段（含 protected/包私有，同 CreativeRedo.fieldOf 取证口径）。 */
	private static Object get(Object o, String name) throws Exception {
		for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f.get(o);
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + o.getClass().getName() + " hierarchy");
	}
}
