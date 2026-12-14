package com.creativeredo.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * 通用创造容器引擎·语义核（design-container-engine §1/§2，用户批准 2026-12-14）。
 * b1.8 真源常数逐条抄锚（GuiContainerCreative/ContainerCreative 行号见案卷 §1 表）：
 * 窗 176×208、供给 8×9 @(8+18c,18+18r)、热键栏 9 @(8+18i,184)、标题 "Item selection"
 * @(8,6) 4210752 无阴影、背景切片 (0,0,176,208)、滑块 (0,208,16,16) 位 (left+154,
 * top+17+(int)(145·scroll))、拖轨 (left+155,top+17) 14×162、scroll=(my-top-25)/146、
 * 行级页填充 idx=slot+offset·8、点击＝空光标 copy（shift 满堆）/同 id 左+1·右−1/异 id
 * 丢弃/空格 no-op、显示栈 count=1。分页＝用户勘正语义（maxOffset=ceil(size/8)-9，
 * ≤0 单页禁滚，滚轮每格 1/maxOffset——b1.8 原式 size/8-8+1 越界、Cr 系与 0130/0223 变体
 * 失真，AGENTS.md 戒律）。
 * 零混淆名编译依赖：时代成员一律经锚表 containerRefs 名表反射访问（解析缓存 Resolved，
 * 每版一次）；薄壳类由 ShellFactory 按本表生成，状态经 STATES 挂壳实例。
 * 任何异常只打日志＋保守回落，绝不炸游戏（Phase 0 纪律）。
 */
public final class CreativeContainerCore {

	static final int COLS = 8;
	static final int ROWS = 9;
	static final int GRID = COLS * ROWS;
	static final int TEX = 3553;

	/** 每版解析缓存（反射面）。 */
	static final class Resolved {
		final Anchor a;
		final ClassLoader loader;
		Class<?> guiCls, containerCls, slotCls, invCls, stackCls, itemCls, blockCls, playerCls;
		Constructor<?> slotCtor, stackCtorItem;
		Field fGuiWidth, fGuiHeight, fGuiAllow, fGuiScreenW, fGuiScreenH, fGuiMc, fGuiFont, fGuiContainer;
		Field fContSlots, fPlayerInv, fOpenCont, fCraftCont, fMcRender, fMcDispW, fMcDispH;
		Field fStackCount, fStackId;
		Field fSlotX, fSlotY, fSlotNum;
		Method mAddSlot, mCarriedGet, mCarriedSet, mStackMax, mStackCopy;
		Method mTexRect, mGradient, mDrawString, mGetTexture;
		String mcDispWName, mcDispHName, mcRenderName;
		String itemListOwner, itemListName;
		String supplyMode;
		volatile Field fItemList;
		volatile Object[] itemListCache;

		Resolved(Anchor a, ClassLoader loader) throws Exception {
			this.a = a;
			this.loader = loader;
			java.util.Map<String, Object> cr = a.l2ContainerRefs;
			guiCls = cls((String) cr.get("guiContainer"));
			containerCls = opt((String) cr.get("containerClass"));
			slotCls = cls((String) cr.get("slotClass"));
			invCls = cls((String) cr.get("invIface"));
			stackCls = cls((String) cr.get("stackClass"));
			itemCls = opt((String) cr.get("itemClass"));
			blockCls = cls((String) cr.get("blockClass"));
			playerCls = cls((String) cr.get("playerClass"));
			slotCtor = slotCls.getConstructor(ctorTypes((String) cr.get("slotCtorDesc")));
			stackCtorItem = itemCls == null ? null
					: stackCls.getConstructor(itemCls); // stackCtorItem "(Lgk;)V"
			java.util.Map<String, Object> gf = sub(cr, "guiFields");
			fGuiWidth = field(guiCls, Anchor.fieldName((String) gf.get("width")));
			fGuiHeight = field(guiCls, Anchor.fieldName((String) gf.get("height")));
			fGuiAllow = field(guiCls, Anchor.fieldName((String) gf.get("allowUserInput")));
			fGuiScreenW = field(guiCls, Anchor.fieldName((String) gf.get("screenW")));
			fGuiScreenH = field(guiCls, Anchor.fieldName((String) gf.get("screenH")));
			fGuiMc = field(guiCls, Anchor.fieldName((String) gf.get("mc")));
			fGuiFont = field(guiCls, Anchor.fieldName((String) gf.get("font")));
			fGuiContainer = containerCls == null ? null
					: field(guiCls, Anchor.fieldName((String) gf.get("container")));
			java.util.Map<String, Object> sf = sub(cr, "slotFields");
			fSlotX = field(slotCls, Anchor.fieldName((String) sf.get("x")));
			fSlotY = field(slotCls, Anchor.fieldName((String) sf.get("y")));
			fSlotNum = field(slotCls, Anchor.fieldName((String) sf.get("slotNumber")));
			if (containerCls != null) {
				fContSlots = field(containerCls, Anchor.fieldName(norm((String) cr.get("containerSlotsField"))));
				mAddSlot = method(containerCls, (String) cr.get("containerAddMethod"));
			}
			fPlayerInv = tripleField(cr, "playerInventoryField");
			fOpenCont = tripleField(cr, "openContainerField");
			fCraftCont = tripleField(cr, "craftContainerField");
			java.util.Map<String, Object> stk = sub(cr, "stackFields");
			fStackCount = field(stackCls, Anchor.fieldName((String) stk.get("count")));
			fStackId = field(stackCls, Anchor.fieldName((String) stk.get("id")));
			mStackMax = method(stackCls, (String) cr.get("stackMaxMethod"));
			mStackCopy = method(stackCls, (String) cr.get("stackCopyMethod"));
			mCarriedGet = tripleMethod(cr, "carriedGet");
			mCarriedSet = tripleMethod(cr, "carriedSet");
			mTexRect = tripleMethod(cr, "guiTexRect");
			mGradient = tripleMethod(cr, "guiGradient");
			mDrawString = tripleMethod(cr, "guiDrawString");
			mGetTexture = tripleMethod(cr, "texGetMethod");
			// 主类面字段（displayWidth/Height/renderEngine）按实例类在 open 期解析（名字取自锚）。
			mcDispWName = Anchor.fieldName((String) cr.get("mcDisplayWidth"));
			mcDispHName = Anchor.fieldName((String) cr.get("mcDisplayHeight"));
			mcRenderName = Anchor.fieldName((String) cr.get("renderEngineField"));
			String ref = norm((String) cr.get("itemListField")); // owner|name:desc
			int p = ref.indexOf('|');
			itemListOwner = ref.substring(0, p);
			itemListName = Anchor.fieldName(ref.substring(p + 1));
			supplyMode = (String) cr.get("supplyMode");
		}

		Class<?> cls(String internal) throws ClassNotFoundException {
			return Class.forName(internal.replace('/', '.'), false, loader);
		}

		Class<?> opt(String internal) throws ClassNotFoundException {
			return internal == null ? null : cls(internal);
		}

		static java.util.Map<String, Object> sub(java.util.Map<String, Object> cr, String key) {
			Object o = cr.get(key);
			return o instanceof java.util.Map ? (java.util.Map<String, Object>) o : new java.util.HashMap<String, Object>();
		}

		Field tripleField(java.util.Map<String, Object> cr, String key) throws Exception {
			String v = (String) cr.get(key);
			if (v == null) {
				return null;
			}
			v = norm(v);
			int p = v.indexOf('|');
			return field(cls(v.substring(0, p)), Anchor.fieldName(v.substring(p + 1)));
		}

		/** 锚值归一：owner|name|desc（MethodRef 三元）→ owner|name:desc。 */
		static String norm(String v) {
			int p = v.indexOf('|');
			int q = v.indexOf('|', p + 1);
			return q < 0 ? v : v.substring(0, q) + ":" + v.substring(q + 1);
		}

		Method tripleMethod(java.util.Map<String, Object> cr, String key) throws Exception {
			String v = (String) cr.get(key);
			if (v == null) {
				return null;
			}
			v = norm(v);
			return method(cls(v.substring(0, v.indexOf('|'))), v.substring(v.indexOf('|') + 1));
		}
	}

	private static Field field(Class<?> start, String name) throws NoSuchFieldException {
		if (name == null) {
			throw new NoSuchFieldException("null field name");
		}
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + start.getName());
	}

	static Method method(Class<?> start, String nameDesc) throws Exception {
		String name = Anchor.methodName(nameDesc);
		Class<?>[] ts = ctorTypes(Anchor.methodDesc(nameDesc));
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Method m = c.getDeclaredMethod(name, ts);
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException ignored) {
			}
		}
		throw new NoSuchMethodException(nameDesc + " not in " + start.getName());
	}

	/** 描述符→参数型表（L…; 逐参解析；基本类型 I/Z 占位 long.class 例外——本代触面无基本参型
	 *  除 I/Z：doClick(IIZ) 面由生成器直链 super，不经本反射）。 */
	static Class<?>[] ctorTypes(String desc) throws ClassNotFoundException {
		ClassLoader l = CreativeContainerCore.class.getClassLoader();
		List<Class<?>> out = new ArrayList<Class<?>>();
		int i = 1;
		while (desc.charAt(i) != ')') {
			char c = desc.charAt(i);
			if (c == 'L') {
				int e = desc.indexOf(';', i);
				out.add(Class.forName(desc.substring(i + 1, e).replace('/', '.'), false, l));
				i = e + 1;
			} else if (c == 'I') {
				out.add(int.class);
				i++;
			} else if (c == 'Z') {
				out.add(boolean.class);
				i++;
			} else {
				i++; // 防御推进（本代面不触）
			}
		}
		return out.toArray(new Class<?>[out.size()]);
	}

	/** 壳实例→盘状态（生成壳无编译期字段面依赖，身份映射即可）。 */
	static final class State {
		final Resolved r;
		final List<Object> items = new ArrayList<Object>();
		Object gui, container, inv, player, mc, iu;
		int offset;
		float scroll;
		boolean dragging, prevDown, b18Skin = true;
		int maxOffset;

		State(Resolved r) {
			this.r = r;
		}

		int pageOffset() {
			int off = (int) (scroll * maxOffset + 0.5D);
			return off < 0 ? 0 : off;
		}

		Object shown(int slot) {
			int idx = slot + offset * COLS; // 行级页偏移（CC L74 同式）
			return idx >= 0 && idx < items.size() ? items.get(idx) : null;
		}
	}

	private static final IdentityHashMap<Object, State> STATES = new IdentityHashMap<Object, State>();
	private static final IdentityHashMap<Object, Object> MC_FIELDS = new IdentityHashMap<Object, Object>(); // mc→renderEngine Field 缓存

	static void bind(Object shell, State s) {
		synchronized (STATES) {
			STATES.put(shell, s);
		}
	}

	private static State state(Object shell) {
		synchronized (STATES) {
			return STATES.get(shell);
		}
	}

	// ---- 开盘装配（ShellFactory.open 调用序） ----

	static State newState(Resolved r) {
		State s = new State(r);
		try {
			Object list = null;
			if (s.r.itemListCache == null) {
				if (s.r.fItemList == null) {
					s.r.fItemList = field(s.r.cls(s.r.itemListOwner), s.r.itemListName);
				}
				s.r.itemListCache = (Object[]) s.r.fItemList.get(null);
			}
			list = s.r.itemListCache;
			Object[] items = (Object[]) list;
			for (int i = 1; i < items.length; i++) {
				if (items[i] != null) {
					s.items.add(s.r.stackCtorItem.newInstance(items[i])); // count=1 显示栈（CC L38 同式）
				}
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine supply FAILED: " + t);
		}
		s.maxOffset = Math.max(0, (s.items.size() + COLS - 1) / COLS - ROWS); // 用户勘正分页式
		return s;
	}

	static void addSlot(Resolved r, Object container, Object slot) throws Exception {
		r.mAddSlot.invoke(container, slot); // du.a(gn)V＝gn.a 全局号自派（本窗 -c）
	}

	static Object newSlot(Resolved r, Object inv, int slotIdx, int x, int y) throws Exception {
		return r.slotCtor.newInstance(inv, slotIdx, x, y);
	}

	static void finishOpen(State s, Object gui, Object container, Object inv, Object mc, Object player)
			throws Exception {
		s.gui = gui;
		s.container = container;
		s.inv = inv;
		s.mc = mc;
		s.player = player;
		s.iu = s.r.fPlayerInv.get(player);
		bind(gui, s);
		if (container != null) {
			bind(container, s);
		}
		bind(inv, s);
		s.r.fGuiWidth.setInt(gui, 176);
		s.r.fGuiHeight.setInt(gui, 208); // GCC L17
		s.r.fGuiAllow.setBoolean(gui, true); // GCC L15
		if (s.r.fOpenCont != null) {
			s.r.fOpenCont.set(player, container); // GCC L14 craftingInventory 同位
		}
	}

	// ---- 绘制钩（生成壳 bgHook/fgHook 转发） ----

	static void onBackground(Object gui) {
		State s = state(gui);
		if (s == null) {
			return;
		}
		try {
			Resolved r = s.r;
			if ("bgHook".equals((String) r.a.l2ContainerRefs.get("dragPoll"))) {
				pollDrag(gui, s);
			}
			int left = (r.fGuiScreenW.getInt(gui) - r.fGuiWidth.getInt(gui)) / 2;
			int top = (r.fGuiScreenH.getInt(gui) - r.fGuiHeight.getInt(gui)) / 2;
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			if (s.b18Skin) {
				try {
					Object mc = r.fGuiMc.get(gui);
					Field rf = renderField(r, mc);
					int tex = ((Integer) r.mGetTexture.invoke(rf.get(mc), "/gui/cr_creative.png")).intValue();
					GL11.glBindTexture(TEX, tex);
					r.mTexRect.invoke(gui, left, top, 0, 0, r.fGuiWidth.getInt(gui), r.fGuiHeight.getInt(gui));
					// 滑块随背景层绘（Cr* 尾段 GL 态压暗教训，b1.8 GCC L159 同位）。
					r.mTexRect.invoke(gui, left + 154, top + 17 + (int) (145.0F * s.scroll), 0, 208, 16, 16);
					return;
				} catch (Throwable t) {
					s.b18Skin = false;
					System.out.println("[CreativeRedo] engine b1.8 skin FAILED, era fallback: " + t);
				}
			}
			r.mGradient.invoke(gui, left, top, left + r.fGuiWidth.getInt(gui),
					top + r.fGuiHeight.getInt(gui), 0xC0555555, 0xC02A2A3A);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine onBackground FAILED: " + t);
		}
	}

	static void onForeground(Object gui) {
		State s = state(gui);
		if (s == null) {
			return;
		}
		try {
			Object font = s.r.fGuiFont.get(gui);
			s.r.mDrawString.invoke(font, "Item selection", 8, 6, 4210752); // GCC L94
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine onForeground FAILED: " + t);
		}
	}

	/** 拖拽轮询（GCC L124-152 同式；0223 pollDrag 制式平移，屏幕坐标）。 */
	static void pollDrag(Object gui, State s) {
		try {
			Resolved r = s.r;
			Object mc = r.fGuiMc.get(gui);
			int mx = Mouse.getX() * r.fGuiScreenW.getInt(gui) / dispW(r, mc);
			int my = r.fGuiScreenH.getInt(gui) - Mouse.getY() * r.fGuiScreenH.getInt(gui) / dispH(r, mc) - 1;
			int x0 = (r.fGuiScreenW.getInt(gui) - r.fGuiWidth.getInt(gui)) / 2 + 155;
			int y0 = (r.fGuiScreenH.getInt(gui) - r.fGuiHeight.getInt(gui)) / 2 + 17;
			boolean down = Mouse.isButtonDown(0);
			if (!s.prevDown && down && mx >= x0 && my >= y0 && mx < x0 + 14 && my < y0 + 162) {
				s.dragging = true;
			}
			if (!down) {
				s.dragging = false;
			}
			s.prevDown = down;
			if (s.dragging && s.maxOffset > 0) {
				s.scroll = clamp((my - (y0 + 8)) / (162.0F - 16.0F));
				s.offset = s.pageOffset();
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine pollDrag FAILED: " + t);
		}
	}

	private static int dispW(Resolved r, Object mc) throws Exception {
		Field f = (Field) MC_FIELDS.get("w:" + r.a.version);
		if (f == null) {
			f = field(mc.getClass(), r.mcDispWName);
			MC_FIELDS.put("w:" + r.a.version, f);
		}
		return f.getInt(mc);
	}

	private static int dispH(Resolved r, Object mc) throws Exception {
		Field f = (Field) MC_FIELDS.get("h:" + r.a.version);
		if (f == null) {
			f = field(mc.getClass(), r.mcDispHName);
			MC_FIELDS.put("h:" + r.a.version, f);
		}
		return f.getInt(mc);
	}

	private static Field renderField(Resolved r, Object mc) throws Exception {
		Field f = (Field) MC_FIELDS.get("r:" + r.a.version);
		if (f == null) {
			f = field(mc.getClass(), r.mcRenderName);
			MC_FIELDS.put("r:" + r.a.version, f);
		}
		return f;
	}

	// ---- 点击/滚轮 ----

	/** Container 壳 doClick 供给仲裁（beta 代四参面 slotId,button,shift,player——r04 校验器钉）：
	 *  接管返 true（生成体 ACONST_NULL/ARETURN），热键栏/外区返 false 透传 super（b1.8 GCC L59 同构）。 */
	static boolean supplyClick(Object container, int slotId, int button, boolean shift, Object player) {
		State s = state(container);
		if (s == null || slotId < 0 || slotId >= GRID) {
			return false;
		}
		try {
			Resolved r = s.r;
			Object cursor = r.mCarriedGet.invoke(s.iu);
			Object shown = s.shown(slotId);
			if (cursor != null && shown != null && r.fStackId.getInt(cursor) == r.fStackId.getInt(shown)) {
				int max = ((Integer) r.mStackMax.invoke(cursor)).intValue();
				int n = r.fStackCount.getInt(cursor);
				if (button == 0) {
					if (shift) {
						r.fStackCount.setInt(cursor, max);
					} else if (n < max) {
						r.fStackCount.setInt(cursor, n + 1);
					}
				} else if (n <= 1) {
					r.mCarriedSet.invoke(s.iu, new Object[] { null });
				} else {
					r.fStackCount.setInt(cursor, n - 1);
				}
			} else if (cursor != null) {
				r.mCarriedSet.invoke(s.iu, new Object[] { null }); // 异 id 丢弃（GCC L47-48）
			} else if (shown != null) {
				Object copy = r.mStackCopy.invoke(shown);
				if (shift) {
					r.fStackCount.setInt(copy, ((Integer) r.mStackMax.invoke(copy)).intValue());
				}
				r.mCarriedSet.invoke(s.iu, new Object[] { copy });
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine supplyClick FAILED: " + t);
		}
		return true;
	}

	/** WHEEL 转交（sink 路，stealWheel 已判）：单页禁滚（r02 勘正制式）。 */
	static void wheel(Object gui, int d) {
		State s = state(gui);
		if (s == null || s.maxOffset == 0) {
			return;
		}
		s.scroll = clamp(s.scroll + (d > 0 ? -1.0F : 1.0F) / s.maxOffset);
		s.offset = s.pageOffset();
	}

	/** CSLOT sink 路（无包装 Container 代切引擎时用；beta＝容器覆写路不触）。 */
	static boolean clickSink(Object gui, int x, int y, int button) {
		return false;
	}

	/** 关屏（GCC 尾段＋Cr* 教训）：光标归零、openContainer 复位，不走基类 h() 丢弃路。 */
	static void onClose(Object gui) {
		State s = state(gui);
		if (s == null) {
			return;
		}
		try {
			s.r.mCarriedSet.invoke(s.iu, new Object[] { null });
			if (s.r.fOpenCont != null && s.r.fCraftCont != null) {
				s.r.fOpenCont.set(s.player, s.r.fCraftCont.get(s.player));
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine onClose FAILED: " + t);
		}
	}

	// ---- Inventory 壳回调 ----

	static Object invGet(Object inv, int slot) {
		State s = state(inv);
		return s == null ? null : s.shown(slot);
	}

	static Object invGetDec(Object inv, int slot, int count) {
		State s = state(inv);
		if (s == null) {
			return null;
		}
		Object shown = s.shown(slot);
		if (shown == null) {
			return null;
		}
		try {
			Object copy = s.r.mStackCopy.invoke(shown);
			s.r.fStackCount.setInt(copy, count); // 无限取给（0223 SupplyInv.a(II) 同式）
			return copy;
		} catch (Throwable t) {
			return shown;
		}
	}

	static void invSet(Object inv, int slot, Object stack) {
		// 供给不可写（放置/合并路已被 canPlace=false＋doClick 仲裁拦下，双保险）。
	}

	private static float clamp(float v) {
		if (v < 0.0F) {
			return 0.0F;
		}
		return v > 1.0F ? 1.0F : v;
	}
}
