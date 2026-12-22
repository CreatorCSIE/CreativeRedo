package com.creativeredo.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import org.lwjgl.input.Keyboard;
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
		Constructor<?> slotCtor, stackCtorItem, stackCtorBlock, stackCtorId;
		Field fGuiWidth, fGuiHeight, fGuiAllow, fGuiScreenW, fGuiScreenH, fGuiMc, fGuiFont, fGuiContainer;
		Field fContSlots, fPlayerInv, fOpenCont, fCraftCont, fMcRender, fMcDispW, fMcDispH;
		Field fStackCount, fStackId, fCarried, fCarriedInv, fSupplyList;
		Field fSlotX, fSlotY, fSlotNum;
		Field fCrIdx; // ghostSlot 旁门（5F-0f）：SupplyCell 壳 crIdx 字段（-1＝光标库存）
		Method mAddSlot, mCarriedGet, mCarriedSet, mStackMax, mStackCopy, mContClick;
		Method mTexRect, mGradient, mDrawString, mGetTexture;
		Method mInvGet, mInvSet; // ghostSlot 热键栏＝真实库存 IInventory 面直读写（5F-0f）
		boolean ghostCursor; // containerRefs.carriedBackend=="ghostSlot"（缺省 false＝native 现行为）
		String mcDispWName, mcDispHName, mcRenderName;
		String tmFieldName, tmLoadName, tmLoadDesc;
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
			playerCls = opt((String) cr.get("playerClass"));
			slotCtor = slotCls.getConstructor(ctorTypes((String) cr.get("slotCtorDesc")));
			stackCtorItem = itemCls == null ? null
					: stackCls.getConstructor(itemCls); // stackCtorItem "(Lgk;)V"
			// 无包装代（0130/0223，本窗 javap）：方块栈 ctor＋id 单参复制面（无 copy/max 法面）。
			if (cr.get("stackCtorBlock") != null) {
				stackCtorBlock = stackCls.getConstructor(blockCls, int.class);
			}
			if (cr.get("stackCtorId") != null) {
				stackCtorId = stackCls.getConstructor(int.class);
			}
			java.util.Map<String, Object> gf = sub(cr, "guiFields");
			fGuiWidth = field(guiCls, Anchor.fieldName((String) gf.get("width")));
			fGuiHeight = field(guiCls, Anchor.fieldName((String) gf.get("height")));
			fGuiAllow = gf.get("allowUserInput") == null ? null
					: field(guiCls, Anchor.fieldName((String) gf.get("allowUserInput"))); // 初代容器无此面（5F-0f）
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
			} else if (cr.get("containerSlotsField") != null) {
				// 无包装代：槽表宿主＝GuiContainer 本身（0130 h.j／0223 c/a/j.j，本窗 javap 实证）；
				// mAddSlot 空＝raw List.add（编译盘 this.j.add 同制式）。
				fContSlots = field(guiCls, Anchor.fieldName((String) cr.get("containerSlotsField")));
			}
			if (containerCls != null && cr.get("containerClick") != null) {
				mContClick = tripleMethod(cr, "containerClick");
			}
			fPlayerInv = tripleField(cr, "playerInventoryField");
			fOpenCont = tripleField(cr, "openContainerField");
			fCraftCont = tripleField(cr, "craftContainerField");
			java.util.Map<String, Object> stk = sub(cr, "stackFields");
			fStackCount = field(stackCls, Anchor.fieldName((String) stk.get("count")));
			fStackId = field(stackCls, Anchor.fieldName((String) stk.get("id")));
			mStackMax = cr.get("stackMaxMethod") == null ? null
					: method(stackCls, (String) cr.get("stackMaxMethod"));
			mStackCopy = cr.get("stackCopyMethod") == null ? null
					: method(stackCls, (String) cr.get("stackCopyMethod"));
			mCarriedGet = tripleMethod(cr, "carriedGet");
			mCarriedSet = tripleMethod(cr, "carriedSet");
			if (mCarriedGet == null && cr.get("carriedField") != null) {
				// 无包装代光标面＝GuiContainer carried 字段反射（0130 h.l／0223 c/a/j.l＝private，
				// 编译盘 c6 实证 IllegalAccessError 教训→setAccessible 反射面）。
				fCarried = field(guiCls, Anchor.fieldName((String) cr.get("carriedField")));
			}
			if (mCarriedGet == null && cr.get("carriedInvField") != null) {
				// 5M 后 Alpha 代（a1.0.17+）：光标栈字段＝InventoryPlayer.draggedItemStack
				// （可读源 a1.1.1 GuiContainer L44）＝iu 实例面读写，playerInventoryField 同锚必备。
				fCarriedInv = tripleField(cr, "carriedInvField");
			}
			mTexRect = tripleMethod(cr, "guiTexRect");
			mGradient = tripleMethod(cr, "guiGradient");
			mDrawString = tripleMethod(cr, "guiDrawString");
			mGetTexture = tripleMethod(cr, "texGetMethod");
			// 主类面字段（displayWidth/Height/renderEngine）按实例类在 open 期解析（名字取自锚）。
			mcDispWName = Anchor.fieldName((String) cr.get("mcDisplayWidth"));
			mcDispHName = Anchor.fieldName((String) cr.get("mcDisplayHeight"));
			mcRenderName = cr.get("renderEngineField") == null ? null
					: Anchor.fieldName((String) cr.get("renderEngineField"));
			supplyMode = (String) cr.get("supplyMode");
			if ("blockList".equals(supplyMode) || "blockScan".equals(supplyMode)) {
				// 无包装代供源＝Session 谱精选名单（l2SupplyList `owner.name:desc`，r8b 裁定维持）
				// ∥ 5J blockScan＝注册表数组引用同键位换载；纹理通道＝rebuildRefs tmField/tmLoadMethod
				// （0223 r2 补钉制式，PickerHooks.texture 同径）。
				java.util.Map<String, Object> rr = a.l2RebuildRefs;
				if (rr != null) {
					tmFieldName = Anchor.fieldName((String) rr.get("tmField"));
					String load = (String) rr.get("tmLoadMethod");
					int c2 = load.indexOf(':');
					tmLoadName = load.substring(0, c2);
					tmLoadDesc = load.substring(c2 + 1);
				}
				if ("blockScan".equals(supplyMode) && cr.get("supplyItemArray") != null) {
					String ref2 = (String) cr.get("supplyItemArray"); // owner.name:[Lowner;
					int c3 = ref2.indexOf(':');
					String left2 = ref2.substring(0, c3);
					int d3 = left2.lastIndexOf('.');
					fItemList = field(cls(left2.substring(0, d3)), left2.substring(d3 + 1));
				}
			} else if (cr.get("itemListField") != null) {
				String ref = norm((String) cr.get("itemListField")); // owner|name:desc
				int p = ref.indexOf('|');
				itemListOwner = ref.substring(0, p);
				itemListName = Anchor.fieldName(ref.substring(p + 1));
			}
			// 5F-0f（design-5f0f §2/§3）：初代容器代（0124-1）光标＝Slot 引用字段非栈面＋Slot 类
			// final ⇒ ghostSlot 后端（影子 (id,count)＋ghost Slot 喂基类原生光标绘制路＋全拦截点击）
			// ＋每格 SupplyCell 包装库存（crIdx 字段承载块索引）。缺省（无键）＝native＝零回归。
			ghostCursor = "ghostSlot".equals(cr.get("carriedBackend"));
			if (ghostCursor) {
				java.util.Map<String, Object> im = sub(cr, "invMethods");
				mInvGet = method(invCls, (String) im.get("get"));
				mInvSet = method(invCls, (String) im.get("set"));
			}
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
		// ghostSlot 后端影子面（5F-0f，手盘叶 CursorInv (id,count) 同制）：
		// cursorInv＝crIdx=-1 壳实例（painter 读取载体）；ghost＝原生 Slot 实例写基类 carried 字段；
		// hotbar＝真实玩家库存（RETARGET 语境 arg1，mInvGet/mInvSet 直读写）。
		int carriedId, carriedCount;
		Object cursorInv, ghost, hotbar;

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

		/** 光标双面（design §3 carriedGet/carriedSet 行）：beta＝iu 方法面；无包装代＝GUI
		 *  carried 字段反射面（0130 h.l／0223 c/a/j.l＝private）。 */
		Object getCarried() throws Exception {
			if (r.mCarriedGet != null) {
				return r.mCarriedGet.invoke(iu);
			}
			return r.fCarriedInv != null ? r.fCarriedInv.get(iu) : r.fCarried.get(gui);
		}

		void setCarried(Object v) throws Exception {
			if (r.mCarriedSet != null) {
				r.mCarriedSet.invoke(iu, new Object[] { v });
			} else if (r.fCarriedInv != null) {
				r.fCarriedInv.set(iu, v);
			} else {
				r.fCarried.set(gui, v);
			}
		}
	}

	static int stackMax(Resolved r, Object stack) throws Exception {
		// 无包装代无 max 法面（本窗 javap a/c/i／a/b/k）＝供给全方块上限齐 64（编译盘 shop.c 同值）。
		return r.mStackMax != null ? ((Integer) r.mStackMax.invoke(stack)).intValue() : 64;
	}

	static Object copyStack(Resolved r, Object shown) throws Exception {
		if (r.mStackCopy != null) {
			return r.mStackCopy.invoke(shown);
		}
		return r.stackCtorId.newInstance(Integer.valueOf(r.fStackId.getInt(shown))); // count=1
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
			if ("blockScan".equals(r.supplyMode)) {
				// 5J＝0630 扫描语义（用户裁定 2026-12-20）：方块注册表 ID 序全扫描（非空⇒供源；
				// a()I 在得性过滤系 0630 代专属面＝5J 全代 B 无 ()I，在册代差）＋物品枚补
				// （(LI;)V ctor 代，0630 ge.c[256..] 同制）。时代忠实：0624 彩色羊毛移除日即自然缺席。
				if (r.fSupplyList == null) {
					String ref = r.a.l2SupplyList; // `owner.name:[Lowner;`
					int colon = ref.indexOf(':');
					String left = ref.substring(0, colon);
					int dot = left.lastIndexOf('.');
					r.fSupplyList = field(r.cls(left.substring(0, dot)), left.substring(dot + 1));
				}
				Object barr = r.fSupplyList.get(null);
				int len = java.lang.reflect.Array.getLength(barr);
				for (int i = 0; i < len; i++) {
					Object blk = java.lang.reflect.Array.get(barr, i);
					if (blk != null) {
						s.items.add(r.stackCtorBlock.newInstance(blk, Integer.valueOf(1)));
					}
				}
				if (r.fItemList != null) {
					Object[] iarr = (Object[]) r.fItemList.get(null);
					if (r.stackCtorItem != null) {
						for (int i = 0; i < iarr.length; i++) {
							if (iarr[i] != null) {
								s.items.add(r.stackCtorItem.newInstance(iarr[i]));
							}
						}
					} else if (r.stackCtorId != null) {
						// id 制补枚（5O 勘正，0128-2200 实判＝ItemStack 无 (LItem;)V ctor）：
						// Item ctor 自注 b[id+256]，1..255 段＝Block-extends-Item 同名位
						// （r01 日志 Setting items[1..57] 活证）⇒ 从 256 扫起免与方块扫重段。
						for (int i = 256; i < iarr.length; i++) {
							if (iarr[i] != null) {
								s.items.add(r.stackCtorId.newInstance(Integer.valueOf(i)));
							}
						}
					}
				}
			} else if ("blockList".equals(r.supplyMode)) {
				// 无包装代供源＝Session 精选名单 List（l2SupplyList，r8b 裁定制式）→new ItemStack(block,1)。
				if (r.fSupplyList == null) {
					String ref = r.a.l2SupplyList; // `owner.name:desc`（PickerHooks.supply 同解析式）
					int colon = ref.indexOf(':');
					String left = ref.substring(0, colon);
					int dot = left.lastIndexOf('.');
					r.fSupplyList = field(r.cls(left.substring(0, dot)), left.substring(dot + 1));
				}
				Object bl = r.fSupplyList.get(null);
				if (bl instanceof java.util.List) {
					for (Object blk : (java.util.List<?>) bl) {
						if (blk != null) {
							s.items.add(r.stackCtorBlock.newInstance(blk, Integer.valueOf(1)));
						}
					}
				}
			} else {
				if (r.itemListCache == null) {
					if (r.fItemList == null) {
						r.fItemList = field(r.cls(r.itemListOwner), r.itemListName);
					}
					r.itemListCache = (Object[]) r.fItemList.get(null);
				}
				Object[] items = r.itemListCache;
				for (int i = 1; i < items.length; i++) {
					if (items[i] != null) {
						s.items.add(r.stackCtorItem.newInstance(items[i])); // count=1 显示栈（CC L38 同式）
					}
				}
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine supply FAILED: " + t);
		}
		s.maxOffset = Math.max(0, (s.items.size() + COLS - 1) / COLS - ROWS); // 用户勘正分页式
		return s;
	}

	static void addSlot(Resolved r, Object host, Object slot) throws Exception {
		if (r.mAddSlot != null) {
			r.mAddSlot.invoke(host, slot); // du.a(gn)V＝gn.a 全局号自派（本窗 -c）
			return;
		}
		((java.util.List<Object>) r.fContSlots.get(host)).add(slot); // 无包装代＝GuiContainer.j raw add（盘类同制式）
	}

	static Object newSlot(Resolved r, Object gui, Object inv, int slotIdx, int x, int y) throws Exception {
		// 形参面按代际自适配：无包装代 slotCtor 首参＝GuiContainer（0130 (Lh;Lb;III)V，本窗 javap）；
		// beta 代首参＝IInventory（gn (Lls;III)V）。
		if (r.slotCtor.getParameterTypes()[0] == r.guiCls) {
			return r.slotCtor.newInstance(gui, inv, Integer.valueOf(slotIdx), Integer.valueOf(x), Integer.valueOf(y));
		}
		return r.slotCtor.newInstance(inv, Integer.valueOf(slotIdx), Integer.valueOf(x), Integer.valueOf(y));
	}

	static void finishOpen(State s, Object gui, Object container, Object inv, Object mc, Object player)
			throws Exception {
		s.gui = gui;
		s.container = container;
		s.inv = inv;
		s.mc = mc;
		s.player = player;
		// 无包装代（0130/0223）：arg1＝玩家库存而非玩家（ENTRY F2 链换发），无 InventoryPlayer 面＝
		// iu 留 null（光标走 fCarried 字段面）；fOpenCont 缺键＝不写（indev 无 openContainer 槽位）。
		// Alpha 容器代（5M a1.2.6 r04 活证）：锚带 playerInventoryField＋carriedInvField，但本支
		// player 实参＝库存（fo）——fPlayerInv.get(fo) 炸 declaringClass 不赋值＝开盘 FAILED。
		// 制式＝按声明类可赋值分流：fPlayerInv 宿主对不上时，光标字段若直接长在 arg1 身上＝iu＝arg1。
		if (s.r.fPlayerInv != null && s.r.fPlayerInv.getDeclaringClass().isInstance(player)) {
			s.iu = s.r.fPlayerInv.get(player);
		} else if (s.r.fCarriedInv != null && s.r.fCarriedInv.getDeclaringClass().isInstance(player)) {
			s.iu = player;
		} else {
			s.iu = null;
		}
		bind(gui, s);
		if (container != null) {
			bind(container, s);
		}
		bind(inv, s);
		s.r.fGuiWidth.setInt(gui, 176);
		s.r.fGuiHeight.setInt(gui, 208); // GCC L17
		if (s.r.fGuiAllow != null) {
			s.r.fGuiAllow.setBoolean(gui, true); // GCC L15（0130 f:Z／0223 f:Z 本窗 javap 在位）
		}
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
					int tex;
					if (r.mGetTexture != null) {
						Field rf = renderField(r, mc);
						tex = ((Integer) r.mGetTexture.invoke(rf.get(mc), "/gui/cr_creative.png")).intValue();
					} else {
						tex = tmTexture(r, mc); // 无包装代＝TextureManager 通道（PickerHooks.texture 同径）
					}
					GL11.glBindTexture(TEX, tex);
					r.mTexRect.invoke(gui, left, top, 0, 0, r.fGuiWidth.getInt(gui), r.fGuiHeight.getInt(gui));
					// 滑块随背景层绘（Cr* 尾段 GL 态压暗教训，b1.8 GCC L159 同位）。
					// ghostSlot 初代容器代单页不绘（叶制式＝轨道烘焙底图，5F-0f；native 门恒开＝零回归）。
					if (!(r.ghostCursor && s.maxOffset == 0)) {
						r.mTexRect.invoke(gui, left + 154, top + 17 + (int) (145.0F * s.scroll), 0, 208, 16, 16);
					}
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

	/** 无包装代纹理通道：mc.&lt;tmField&gt;.&lt;tmLoadMethod&gt;(path)（0130 m:a/i＋a(String)I／
	 *  0223 m:a/k，rebuildRefs 在册＝0223 r2 补钉制式）。 */
	private static int tmTexture(Resolved r, Object mc) throws Exception {
		Field f = (Field) MC_FIELDS.get("tm:" + r.a.version);
		if (f == null) {
			f = field(mc.getClass(), r.tmFieldName);
			MC_FIELDS.put("tm:" + r.a.version, f);
		}
		Object tm = f.get(mc);
		Method m = (Method) MC_FIELDS.get("tl:" + r.a.version);
		if (m == null) {
			m = tm.getClass().getDeclaredMethod(r.tmLoadName, String.class);
			m.setAccessible(true);
			MC_FIELDS.put("tl:" + r.a.version, m);
		}
		return ((Integer) m.invoke(tm, "/gui/cr_creative.png")).intValue();
	}

	// ---- 点击/滚轮 ----

	/** 5N r08（b1.0 clickBoundsQuirk 专用覆写路，锚键驱动）：Beta 早代原生 mouseClicked 纵界误读
	 *  **宽**字段（b1.0 fg.a(III)V 本窗 javap 实锤：越界段 getfield 序列 c,a,d,h,a,a——末项应＝h；
	 *  全 25 beta 靶扫＝仅此一发，b1.0_01 起即 c,a,d,h,a,h）——208 高盘下排（rel 184..200 ≥176）
	 *  被误判窗外＝−999 丢弃（r06/r07 实测 38+13 发坐实）。本法＝复原原生命中测试（rel 对 slot
	 *  b/c ±1 容差，同 a(ef,II)Z 形）＋纵界改读 h＋容器 click 直调（虚分派落壳覆写＝supplyClick
	 *  仲裁→super 原生态机，无递归）。button 仅 0/1（原生同门）；窗外−999 交原生丢弃支。 */
	static void onClick(Object gui, int x, int y, int button) {
		State s = state(gui);
		if (s == null || (button != 0 && button != 1)) {
			return;
		}
		try {
			Resolved r = s.r;
			int w = r.fGuiWidth.getInt(gui);
			int h = r.fGuiHeight.getInt(gui);
			int rx = x - (r.fGuiScreenW.getInt(gui) - w) / 2;
			int ry = y - (r.fGuiScreenH.getInt(gui) - h) / 2;
			Object hit = null;
			java.util.List<?> slots = s.container == null ? null
					: (java.util.List<?>) r.fContSlots.get(s.container);
			if (slots != null) {
				for (Object slot : slots) {
					int sx = r.fSlotX.getInt(slot);
					int sy = r.fSlotY.getInt(slot);
					if (rx >= sx - 1 && rx < sx + 17 && ry >= sy - 1 && ry < sy + 17) {
						hit = slot;
						break;
					}
				}
			}
			int slotId = hit == null ? -1 : r.fSlotNum.getInt(hit);
			if (rx < 0 || ry < 0 || rx >= w || ry >= h) {
				slotId = -999;
			}
			if (slotId == -1 || r.mContClick == null) {
				return;
			}
			Class<?>[] pt = r.mContClick.getParameterTypes();
			Object[] args = new Object[pt.length];
			int ii = 0;
			for (int k = 0; k < pt.length; k++) {
				if (pt[k] == int.class) {
					args[k] = Integer.valueOf(ii++ == 0 ? slotId : button);
				} else if (pt[k] == boolean.class) {
					args[k] = Boolean.FALSE; // quirk 代＝无 Z 形；防御性恒 false
				} else {
					args[k] = s.player;
				}
			}
			r.mContClick.invoke(s.container, args);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine onClick FAILED: " + t);
		}
	}

	/** Container 壳 doClick 供给仲裁（beta 代四参面 slotId,button,shift,player——r04 校验器钉）：
	 *  接管返 true（生成体 ACONST_NULL/ARETURN），热键栏/外区返 false 透传 super（b1.8 GCC L59 同构）。 */
	static boolean supplyClick(Object container, int slotId, int button, boolean shift, Object player) {
		State s = state(container);
		if (s == null || slotId < 0 || slotId >= GRID) {
			return false;
		}
		try {
			Resolved r = s.r;
			Object cursor = s.getCarried();
			Object shown = s.shown(slotId);
			if (cursor != null && shown != null && r.fStackId.getInt(cursor) == r.fStackId.getInt(shown)) {
				int max = stackMax(r, cursor);
				int n = r.fStackCount.getInt(cursor);
				if (button == 0) {
					if (shift) {
						r.fStackCount.setInt(cursor, max);
					} else if (n < max) {
						r.fStackCount.setInt(cursor, n + 1);
					}
				} else if (n <= 1) {
					s.setCarried(null);
				} else {
					r.fStackCount.setInt(cursor, n - 1);
				}
			} else if (cursor != null) {
				s.setCarried(null); // 异 id 丢弃（GCC L47-48）
			} else if (shown != null) {
				Object copy = copyStack(r, shown);
				if (shift) {
					r.fStackCount.setInt(copy, stackMax(r, copy));
				}
				s.setCarried(copy);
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

	/** CSLOT sink 路（无包装 Container 代切引擎＝0130/0223 用；beta＝容器覆写路不触）。
	 *  编译盘 creativeClick 同式（Cr* infiniteClick 平移）：仅供给槽（槽表前 72 位）命中接管，
	 *  空光标 copy 1／同 id 左+1·右−1／shift 满堆／异 id 丢弃；热键栏/窗外返 false 透传基类态机。
	 *  光标＝fCarried 字段面（h.l/c/a/j.l＝private，setAccessible 反射写＝c6 教训制式）。 */
	@SuppressWarnings("unchecked")
	static boolean clickSink(Object gui, int x, int y, int button) {
		State s = state(gui);
		if (s == null) {
			return false;
		}
		try {
			Resolved r = s.r;
			java.util.List<Object> slots = (java.util.List<Object>) r.fContSlots.get(gui);
			// indev 坐标制式（本窗 2026-12-15 勘正，0223 拾取错块根因）：泵喂绝对坐标，
			// 原生 Slot.isAtCursorPos 体内先减 (screenW-xSize)/2,(screenH-ySize)/2 再撞相对槽位
			// （0130 b/a/e.a／0223 c/a/g.a 本窗 javap 实证）——clickSink 必同换算，否则全体
			// miss⇒透传基类态机＝swap 语义泄漏（拾到别的块＋异块直替不删）。
			x -= (r.fGuiScreenW.getInt(gui) - r.fGuiWidth.getInt(gui)) / 2;
			y -= (r.fGuiScreenH.getInt(gui) - r.fGuiHeight.getInt(gui)) / 2;
			if (r.ghostCursor) {
				return ghostClick(s, gui, x, y, button); // 初代容器代全拦截（5F-0f §2——基类态机＝
			}                                            // 槽引用互换语义非 b1.8，不可透传）
			int hit = -1;
			for (int k = 0; k < slots.size() && k < GRID; k++) {
				Object slot = slots.get(k);
				int sx = r.fSlotX.getInt(slot);
				int sy = r.fSlotY.getInt(slot);
				if (x >= sx && x < sx + 16 && y >= sy && y < sy + 16) {
					hit = k;
					break;
				}
			}
			if (hit < 0) {
				return false;
			}
			Object cursor = s.getCarried();
			Object shown = s.shown(hit);
			boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(45);
			if (cursor != null && cursor == shown) {
				// 别名守卫（invGet 拷贝根修后理论不触＝留证）：光标若仍与母本同对象，改挂新拷贝
				// 再走 +1，否则下面 setInt(cursor) 写穿 items 母本＝永久增数。
				Object fresh = copyStack(r, shown);
				s.setCarried(fresh);
				cursor = fresh;
				System.out.println("[CreativeRedo] 0130 clickSink ALIAS-guarded slot=" + hit);
			}
			if (cursor != null && shown != null && r.fStackId.getInt(cursor) == r.fStackId.getInt(shown)) {
				int max = stackMax(r, cursor);
				int n = r.fStackCount.getInt(cursor);
				if (button == 0) {
					if (shift) {
						r.fStackCount.setInt(cursor, max);
					} else if (n < max) {
						r.fStackCount.setInt(cursor, n + 1);
					}
				} else if (n <= 1) {
					s.setCarried(null);
				} else {
					r.fStackCount.setInt(cursor, n - 1);
				}
			} else if (cursor != null) {
				s.setCarried(null); // 异 id 丢弃（b1.8 创造盘语义）
			} else if (shown != null) {
				Object copy = copyStack(r, shown); // 新栈入光标（items 共享面不可直挂）
				if (shift) {
					r.fStackCount.setInt(copy, stackMax(r, copy));
				}
				s.setCarried(copy);
			}
			return true;
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine clickSink FAILED: " + t);
			return false; // 反射失败透传基类（canPlace=false 兜底＝无操作，安全）
		}
	}

	// ---- ghostSlot 后端（5F-0f design §2/§3，语义复刻手盘叶 r16 定版＝等价基准） ----

	/** 全拦截点击仲裁（x/y 已换面板相对坐标）：供给格＝影子 infiniteClick／热键栏＝真实库存
	 *  三分／窗内空点＝不动作／窗外＝光标落地（dropStack，r15 勘正制式）。恒返 true＝基类
	 *  槽引用互换态机永不自触（CSLOT 守卫首插，ghost 恒占基类 carried 字段）。 */
	@SuppressWarnings("unchecked")
	private static boolean ghostClick(State s, Object gui, int x, int y, int button) throws Exception {
		Resolved r = s.r;
		java.util.List<Object> slots = (java.util.List<Object>) r.fContSlots.get(gui);
		for (int k = 0; k < slots.size(); k++) {
			Object slot = slots.get(k);
			int sx = r.fSlotX.getInt(slot);
			int sy = r.fSlotY.getInt(slot);
			if (x >= sx && x < sx + 16 && y >= sy && y < sy + 16) {
				if (k < GRID) {
					ghostSupplyClick(s, k, button); // 块索引＝列表下标（槽号恒 0 双通道，r13 勘正）
				} else {
					ghostHotbarClick(s, r.fSlotNum.getInt(slot), button);
				}
				syncGhost(s);
				return true;
			}
		}
		// 窗外钉边界（r02 勘正，用户实测「gui 内也可丢弃」炸点）：x/y 入本法前已被 clickSink
		// 换成面板相对坐标（indev 制式），越界判形＝直接撞 0..w/0..h——旧式再减 left/top＝
		// 面板内相对坐标恒小于绝对偏移 ⇒ gui 内误判窗外落地（手盘叶无此患＝其用原始绝对坐标）。
		int w = r.fGuiWidth.getInt(gui);
		int h = r.fGuiHeight.getInt(gui);
		if (s.carriedId > 0 && (x < 0 || x >= w || y < 0 || y >= h)) {
			if (button == 0) {
				PickerHooks.dropStack(s.mc, ghostStack(s, s.carriedCount));
				s.carriedId = 0;
				s.carriedCount = 0;
			} else {
				PickerHooks.dropStack(s.mc, ghostStack(s, 1));
				s.carriedCount = s.carriedCount - 1;
				if (s.carriedCount <= 0) {
					s.carriedId = 0;
				}
			}
			syncGhost(s);
		}
		return true;
	}

	/** 供给格＝0130 infiniteClick 同式（叶 supplyClick 复刻）：空光标拾 1（shift 满堆）／
	 *  同 id 左 +1·右 −1／异 id 或空格＝丢弃光标（b1.8 创造盘语义）。 */
	private static void ghostSupplyClick(State s, int slot, int button) throws Exception {
		Resolved r = s.r;
		Object shown = s.shown(slot);
		boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(45);
		int max = shown == null ? 64 : stackMax(r, shown);
		if (s.carriedId > 0) {
			if (shown != null && s.carriedId == r.fStackId.getInt(shown)) {
				if (button == 0) {
					s.carriedCount = shift || s.carriedCount >= max ? max : s.carriedCount + 1;
				} else if (s.carriedCount <= 1) {
					s.carriedId = 0;
					s.carriedCount = 0;
				} else {
					s.carriedCount = s.carriedCount - 1;
				}
			} else {
				s.carriedId = 0; // 异 id 或空格＝丢弃光标（GCC L47-48）
				s.carriedCount = 0;
			}
		} else if (shown != null && button == 0) {
			s.carriedId = r.fStackId.getInt(shown);
			s.carriedCount = shift ? max : 1;
		}
	}

	/** 热键栏＝真实库存 a/b 面直读写（叶 hotbarClick 复刻，r10/r12 勘正链语义全收）：光标非空
	 *  左键三分（空格落栈释放／同 id 合并余量留光标／异 id 或满堆换栈）／右单个（异 id 占格
	 *  不动作防毁栈）；光标空拾起（左整栈／右拆 1）。 */
	private static void ghostHotbarClick(State s, int slot, int button) throws Exception {
		Resolved r = s.r;
		if (s.hotbar == null) {
			return;
		}
		int max = 64; // 本代无 max 法面＝供给全方块上限齐 64（stackMax 缺省路同值）
		if (s.carriedId > 0) {
			if (button == 0) {
				Object cur = r.mInvGet.invoke(s.hotbar, Integer.valueOf(slot));
				if (cur == null) {
					r.mInvSet.invoke(s.hotbar,
							new Object[] { Integer.valueOf(slot), ghostStack(s, s.carriedCount) });
					s.carriedId = 0;
					s.carriedCount = 0; // 空格＝放置即释放（b1.8/0130 态机同款）
					return;
				}
				int id = r.fStackId.getInt(cur);
				int n = r.fStackCount.getInt(cur);
				if (id == s.carriedId && n < max) {
					int move = s.carriedCount < max - n ? s.carriedCount : max - n; // 同 id＝合并
					r.fStackCount.setInt(cur, n + move); // （余量留光标，非交换＝r12 勘正）
					s.carriedCount = s.carriedCount - move;
					if (s.carriedCount <= 0) {
						s.carriedId = 0;
					}
				} else {
					r.mInvSet.invoke(s.hotbar,
							new Object[] { Integer.valueOf(slot), ghostStack(s, s.carriedCount) });
					s.carriedId = id; // 异 id（或同 id 满堆）＝换栈（putStacks 互换语义）
					s.carriedCount = n;
				}
			} else {
				Object cur = r.mInvGet.invoke(s.hotbar, Integer.valueOf(slot));
				if (cur != null && r.fStackId.getInt(cur) != s.carriedId) {
					return; // 异 id 占格＝不动作防毁栈
				}
				if (cur != null && r.fStackCount.getInt(cur) < max) {
					r.fStackCount.setInt(cur, r.fStackCount.getInt(cur) + 1);
				} else if (cur == null) {
					r.mInvSet.invoke(s.hotbar,
							new Object[] { Integer.valueOf(slot), ghostStack(s, 1) });
				} else {
					return;
				}
				s.carriedCount = s.carriedCount - 1;
				if (s.carriedCount <= 0) {
					s.carriedId = 0;
				}
			}
			return;
		}
		Object cur = r.mInvGet.invoke(s.hotbar, Integer.valueOf(slot));
		if (cur == null) {
			return;
		}
		if (button == 0 || r.fStackCount.getInt(cur) <= 1) {
			s.carriedId = r.fStackId.getInt(cur);
			s.carriedCount = r.fStackCount.getInt(cur);
			r.mInvSet.invoke(s.hotbar, new Object[] { Integer.valueOf(slot), null });
		} else {
			s.carriedId = r.fStackId.getInt(cur);
			s.carriedCount = 1;
			r.fStackCount.setInt(cur, r.fStackCount.getInt(cur) - 1);
		}
	}

	/** 影子态→新栈（禁共享母本＝0130 r02 增数根修同戒；stackCtorId (I)V＝(id,1) 再写 count）。 */
	static Object ghostStack(State s, int count) throws Exception {
		Object st = s.r.stackCtorId.newInstance(Integer.valueOf(s.carriedId));
		s.r.fStackCount.setInt(st, count);
		return st;
	}

	/** ghost Slot 喂基类原生光标绘制路（叶 syncGhost 复刻，r09 实证制式）：carried 字段
	 *  （锚 l）恒 ghost 占位／光标空＝null；ghost.d＝cursorInv 不匹配任何真实槽 ⇒ 供给格恒全显。 */
	static void syncGhost(State s) {
		try {
			if (s.carriedId > 0) {
				if (s.ghost == null) {
					s.ghost = s.r.slotCtor.newInstance(new Object[] {
							s.gui, s.cursorInv, Integer.valueOf(0), Integer.valueOf(0), Integer.valueOf(0) });
				}
				s.setCarried(s.ghost);
			} else {
				s.setCarried(null);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine syncGhost FAILED: " + t);
		}
	}

	/** 关屏（GCC 尾段＋Cr* 教训）：光标归零、openContainer 复位，不走基类 h() 丢弃路。 */
	static void onClose(Object gui) {
		State s = state(gui);
		if (s == null) {
			return;
		}
		try {
			s.carriedId = 0; // ghostSlot 影子清零（native 代恒 0＝零扰动，5F-0f）
			s.carriedCount = 0;
			s.setCarried(null);
			if (s.r.fOpenCont != null && s.r.fCraftCont != null) {
				s.r.fOpenCont.set(s.player, s.r.fCraftCont.get(s.player));
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine onClose FAILED: " + t);
		}
	}

	// ---- Inventory 壳回调 ----

	static int invSize(Object inv) {
		State s = state(inv);
		if (s != null && s.r.fCrIdx != null) {
			return 1; // SupplyCell/CursorInv＝单格包装（叶同制，5F-0f）
		}
		return GRID; // 供给面恒 72 槽（两代 SupplyInv.a() 同值）
	}

	static Object invGet(Object inv, int slot) {
		State s = state(inv);
		if (s == null) {
			return null;
		}
		if (s.r.fCrIdx != null) {
			// ghostSlot 旁门（5F-0f）：槽号恒 0 制式下块索引走 crIdx 字段（-1＝光标库存——
			// a(0) 按影子态造新栈，painter 原生光标路读取载体；写面 invSet 吞＝真身在 (id,count)）。
			try {
				int idx = s.r.fCrIdx.getInt(inv);
				if (idx < 0) {
					return s.carriedId > 0 ? ghostStack(s, s.carriedCount) : null;
				}
				Object cell = idx < s.items.size() ? s.items.get(idx) : null;
				return cell == null ? null : copyStack(s.r, cell);
			} catch (Throwable t) {
				return null;
			}
		}
		Object shown = s.shown(slot);
		if (shown == null) {
			return null;
		}
		// r02 增数 bug 根修（用户实测「奇怪情况数量增加」）：供给面必返**新拷贝**——直返共享
		// items 栈引用时，基类态机拾取（carried=getStack 按引用）＋splitStack/右键半取会写穿
		// items 里的母本，或 clickSink 同 id 分支 cursor 与 shown 别名同对象 ⇒ 母本 stackSize
		// 被永久 +1（＝增数）。编译盘 SupplyInv.a() `new i(blk,1)` 每调新栈同式免疫。
		try {
			return copyStack(s.r, shown);
		} catch (Throwable t) {
			return shown;
		}
	}

	static Object invGetDec(Object inv, int slot, int count) {
		State s = state(inv);
		if (s == null) {
			return null;
		}
		Object shown;
		if (s.r.fCrIdx != null) {
			// ghostSlot 旁门（5F-0f）：crIdx 承载块索引；光标库存（-1）＝影子栈（count 参吞，
			// 叶 CursorInv.a(II) 同制）。
			int idx;
			try {
				idx = s.r.fCrIdx.getInt(inv);
			} catch (Throwable t) {
				return null;
			}
			if (idx < 0) {
				try {
					return s.carriedId > 0 ? ghostStack(s, s.carriedCount) : null;
				} catch (Throwable t) {
					return null;
				}
			}
			shown = idx < s.items.size() ? s.items.get(idx) : null;
		} else {
			shown = s.shown(slot);
		}
		if (shown == null) {
			return null;
		}
		try {
			Object copy = copyStack(s.r, shown); // mStackCopy 缺面代（无包装代）走 stackCtorId——
			s.r.fStackCount.setInt(copy, count); // 旧直调 mStackCopy＝NPE 漏共享母本（5F-0f 根修）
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
