package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * 5B 放置不消耗（design-phase5 §2）：AnchorTransformer PLACE 种把放置分派点
 * INVOKEVIRTUAL（useItem/onItemUse）换发本类钩——创造态 save/restore 罩住调用
 * （b1.8 PlayerControllerTest.sendPlaceBlock L49-53 形：记 stackSize＋itemDamage→
 * use→回写；真源实物本窗对榫），生存态直通原调用＝零回归。副产品在册：同罩
 * useItem 期耐久损耗（b1.8 实物同形）。混淆名一律读锚表 layers.placeRefs
 * （AGENTS.md 锚表纪律：代码零硬编码混淆名分支）。任何异常只打日志，绝不炸游戏。
 */
public final class PlaceHooks {

	/** 反射解析缓存（receiver 运行时类→use 法；单 JVM 单版本，WeakHashMap 防类泄漏）。 */
	private static final WeakHashMap<Class<?>, Method> CACHE = new WeakHashMap<Class<?>, Method>();

	private PlaceHooks() {
	}

	/** 形 A（b1.6.6/b1.7.3/a1.1.2/0630×2）：receiver=ItemStack，useItem(player,world,x,y,z,side)Z。 */
	public static boolean useItemNoConsume(Object stack, Object player, Object world,
			int x, int y, int z, int side, String version) {
		try {
			return guard(stack, new Object[] { player, world, Integer.valueOf(x), Integer.valueOf(y),
					Integer.valueOf(z), Integer.valueOf(side) }, version, true);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] place hook FAILED " + version + ": " + t);
			return false;
		}
	}

	/** 形 B（0130）：receiver=Item，onItemUse(stack,world,x,y,z,side)V。
	 *  mc＝主类泵 this（ALOAD 0 透传）；本代动画＝调用侧 stackSize 变化检测（本窗勘正），
	 *  save/restore 罩后调用侧看无变化＝手臂动画灭——钩内在「确实耗堆（放置成功）」时补触发
	 *  同链（b1.8 语义＝创造放置有动画且不耗；代形差非语义差）。 */
	/** 形 B 无 swing 键靶（5G 窗 0111/0122/0124-1＝placeSwingMc 未取证代）：mc＝null 委托，
	 *  动画面自然缺省＝不扣堆核心语义不受影响（swing 触发本就被 placeSwingMc!=null 门挡）。 */
	public static void onItemUseNoConsumeV(Object item, Object stack, Object world,
			int x, int y, int z, int side, String version) {
		onItemUseNoConsumeV(item, stack, world, x, y, z, side, null, version);
	}

	public static void onItemUseNoConsumeV(Object item, Object stack, Object world,
			int x, int y, int z, int side, Object mc, String version) {
		try {
			Anchor a = AnchorRegistry.byVersion(version);
			if (a == null || a.placeUse == null) {
				return;
			}
			Method m = resolve(a, item.getClass());
			Object[] args = new Object[] { stack, world, Integer.valueOf(x), Integer.valueOf(y),
					Integer.valueOf(z), Integer.valueOf(side) };
			if (!CreativeRedoHooks.creativeActive()) {
				m.invoke(item, args);
				return;
			}
			Field count = intField(stack.getClass(), Anchor.fieldName(a.placeSizeField));
			int c = count.getInt(stack);
			m.invoke(item, args);
			boolean consumed = count.getInt(stack) != c;
			count.setInt(stack, c);
			if (consumed && a.placeSwingMc != null) {
				swing(a, mc);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] place hook FAILED " + version + ": " + t);
		}
	}

	/** mc.<swingMcField>＝entityRenderer → .<swingIrField>＝itemRenderer → <swingMethod>()V
	 *  （0130＝q:Lnet/minecraft/client/a/d; → .a:Lnet/minecraft/client/a/g; → g.b()V，本窗
	 *  javap 调用侧同链实证）。 */
	private static void swing(Anchor a, Object mc) throws Exception {
		Object er = refField(mc.getClass(), Anchor.fieldName(a.placeSwingMc)).get(mc);
		if (er == null) {
			return;
		}
		Object ir = refField(er.getClass(), Anchor.fieldName(a.placeSwingIr)).get(er);
		if (ir == null) {
			return;
		}
		Method m = ir.getClass().getDeclaredMethod(a.placeSwingMethod.name);
		m.setAccessible(true);
		m.invoke(ir);
	}

	private static Field refField(Class<?> start, String name) throws NoSuchFieldException {
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + start.getName() + " hierarchy");
	}

	/** 形 C（0223）：receiver=Item，onItemUse(stack,world,x,y,z,side)Z。 */
	public static boolean onItemUseNoConsumeZ(Object item, Object stack, Object world,
			int x, int y, int z, int side, String version) {
		try {
			return guard(item, new Object[] { stack, world, Integer.valueOf(x), Integer.valueOf(y),
					Integer.valueOf(z), Integer.valueOf(side) }, version, true);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] place hook FAILED " + version + ": " + t);
			return false;
		}
	}

	/** 形 C7（Infdev 0607+ 代，5J 实跑案）：receiver=Item，
	 *  onItemUse(stack,player,world,x,y,z,side)Z＝旧形加显式 EntityPlayer 参；stack=args[0]。 */
	public static boolean onItemUseNoConsumeZ7(Object item, Object stack, Object player, Object world,
			int x, int y, int z, int side, String version) {
		try {
			return guard(item, new Object[] { stack, player, world, Integer.valueOf(x),
					Integer.valueOf(y), Integer.valueOf(z), Integer.valueOf(side) }, version, true);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] place hook FAILED " + version + ": " + t);
			return false;
		}
	}

	/** 栈堆＝args 中承载 stackSize/itemDamage 回写的实参（形 A＝receiver，形 B/C＝args[0]）。 */
	private static boolean guard(Object receiver, Object[] args, String version, boolean returnsZ)
			throws Exception {
		Anchor a = AnchorRegistry.byVersion(version);
		if (a == null || a.placeUse == null) {
			return false;
		}
		Object stack = "useItem".equals(a.placeShape) ? receiver : args[0];
		Method m = resolve(a, receiver.getClass());
		if (!CreativeRedoHooks.creativeActive()) {
			Object r = m.invoke(receiver, args);
			return returnsZ ? Boolean.TRUE.equals(r) : false;
		}
		Field count = intField(stack.getClass(), Anchor.fieldName(a.placeSizeField));
		String dmgRef = a.placeDamageField;
		Field dmg = dmgRef == null ? null : intField(stack.getClass(), Anchor.fieldName(dmgRef));
		int c = count.getInt(stack);
		int d = dmg == null ? 0 : dmg.getInt(stack);
		Object r = m.invoke(receiver, args);
		count.setInt(stack, c);
		if (dmg != null) {
			dmg.setInt(stack, d);
		}
		return returnsZ ? Boolean.TRUE.equals(r) : false;
	}

	/** 沿运行时类超类链解析 placeUse（名＋参型表＋返型全对锚表 desc，防同名混淆重载误中）。 */
	private static Method resolve(Anchor a, Class<?> recv) throws NoSuchMethodException {
		Method cached = CACHE.get(recv);
		if (cached != null) {
			return cached;
		}
		List<String> params = parseParamTypes(a.placeUse.desc);
		Class<?> ret = a.placeUse.desc.endsWith(")Z") ? boolean.class : void.class;
		for (Class<?> c = recv; c != null && c != Object.class; c = c.getSuperclass()) {
			for (Method m : c.getDeclaredMethods()) {
				if (!m.getName().equals(a.placeUse.name) || m.getReturnType() != ret
						|| m.getParameterTypes().length != params.size()) {
					continue;
				}
				Class<?>[] pt = m.getParameterTypes();
				boolean ok = true;
				for (int i = 0; i < pt.length; i++) {
					String want = params.get(i);
					String have = pt[i].getName().replace('.', '/');
					if (!want.equals(have)) {
						ok = false;
						break;
					}
				}
				if (ok) {
					m.setAccessible(true);
					CACHE.put(recv, m);
					return m;
				}
			}
		}
		throw new NoSuchMethodException(a.placeUse.owner + "." + a.placeUse.name + a.placeUse.desc
				+ " not in " + recv.getName() + " hierarchy");
	}

	/** desc 参数表 → internal name 列表（L…; 直取，I→int 等基元名）。 */
	private static List<String> parseParamTypes(String desc) {
		List<String> out = new ArrayList<String>();
		int i = 1;
		while (desc.charAt(i) != ')') {
			char ch = desc.charAt(i);
			if (ch == 'L') {
				int semi = desc.indexOf(';', i);
				out.add(desc.substring(i + 1, semi));
				i = semi + 1;
			} else {
				out.add(typeName(ch));
				i++;
			}
		}
		return out;
	}

	private static String typeName(char ch) {
		if (ch == 'I') {
			return "int";
		}
		if (ch == 'Z') {
			return "boolean";
		}
		if (ch == 'B') {
			return "byte";
		}
		if (ch == 'F') {
			return "float";
		}
		if (ch == 'J') {
			return "long";
		}
		if (ch == 'D') {
			return "double";
		}
		return String.valueOf(ch);
	}

	private static Field intField(Class<?> start, String name) throws NoSuchFieldException {
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + start.getName() + " hierarchy");
	}
}
