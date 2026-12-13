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
		Object screen = new PickerScreen0110();
		display(mc, screen);
		System.out.println("[CreativeRedo] " + versionKey + ": rebuilt picker opened ("
				+ a.l2NewScreen + ")");
	}

	/** PickerScreen0110 构造期读名单（Session.registeredBlocksList 谱，锚表 supplyList 钉名）。 */
	@SuppressWarnings("unchecked")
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

	/** mc.l.a("/terrain.png")→GL 纹理号（TextureManager public final，GuiInventory 同径）。 */
	static int terrainTex(Object mc) throws Exception {
		java.lang.reflect.Method m = tmLoad;
		ClassLoader loader = mc.getClass().getClassLoader();
		if (m == null) {
			Object tm = get(mc, Anchor.fieldName((String) ref("tmField")));
			m = tm.getClass().getDeclaredMethod(Anchor.methodName((String) ref("tmLoadMethod")), String.class);
			m.setAccessible(true);
			tmLoad = m;
		}
		Object tm = get(mc, Anchor.fieldName((String) ref("tmField")));
		return ((Integer) m.invoke(tm, ref("terrainPath"))).intValue();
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
		stacks[i] = stack.getConstructor(int.class).newInstance(id);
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

	private static ClassLoader gameLoader() {
		return PickerScreen0110.class.getClassLoader();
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
