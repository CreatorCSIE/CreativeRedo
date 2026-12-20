package com.creativeredo.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 3 3B/3C 入口 hook（spec §3 条款 3；design-3c.md B3）：AnchorTransformer ENTRY 把
 * 键分支 `new 原生背包 GUI→display` 指令对改写为 open(mc, arg1, arg2, version)——
 * 创造控制器在位⇒按锚 gen 路由反射造默认包 agent 盘类（container=CrGuiCreative(gs,Object)、
 * infdev=CrGuiInfdev(kd,Object,String)、alpha=CrGuiAlpha(gh,Object,String)，Object/String 位
 * 绕「命名包不可引用默认包类型」编译限制）；否则回落原生 GUI＝解析 guiCtorDesc 参数表反射
 * ctor（arg1/arg2 依位喂，(Lgs;)V→[arg1]、(Lkd;)V→[arg1]、(Lgh;[Lev;)V→[arg1,arg2]）。
 * 异常只打日志＋尽力回落原生背包，绝不炸游戏（Phase 0 冒烟纪律）。混淆名全读锚表 layers.L3。
 */
public final class ContainerScreens {

	private ContainerScreens() {
	}

	/** ENTRY 注入体挂点（栈形：[mc]→mc,arg1,arg2,version 消耗，与原指令对栈效果同衡）。 */
	public static void open(Object mc, Object arg1, Object arg2, String versionKey) {
		try {
			doOpen(mc, arg1, arg2, versionKey);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] openScreen FAILED " + versionKey + ": " + t);
			t.printStackTrace(System.out);
			tryNative(mc, arg1, arg2, versionKey);
		}
	}

	private static void doOpen(Object mc, Object arg1, Object arg2, String versionKey) throws Exception {
		Anchor a = AnchorRegistry.byVersion(versionKey);
		if (a == null || !a.l3Available) {
			// design-0130 §2：L2 换轨入口（0130＝runTick 键分支 ENTRY 宿主）→PickerHooks
			// （创造造盘／SP 原生回落，异常自吞）；其余缺 L3 形状保持 nativeScreen 现路。
			// r7 批：mode 扩 "container"（design-0130c §3）。
			if (a != null && a.l2Available && a.l2EntryGui != null
					&& ("rebuild".equals(a.l2Mode) || "container".equals(a.l2Mode))) {
				PickerHooks.openPickerScreen(mc, arg1, arg2, versionKey);
				return;
			}
			nativeScreen(a, mc, arg1, arg2);
			return;
		}
		ClassLoader loader = mc.getClass().getClassLoader();
		if (CreativeRedoHooks.creativeActive()) {
			String gen = a.l3Gen;
			if ("unwrapped".equals(gen) || "alpha".equals(gen)) {
				// agent 盘 ctor＝(库存接口, 引擎 Object, version)——接口类名从 guiCtorDesc 首参解析
				// （kd/gh）；引擎按锚 renderEngineField 反射注入（r01 勘误：GUI ctor 期 dc.b 未设，
				// 盘内 this.b 直读必 NPE——统一走 container 支的 fieldOf 先例）。
				Class<?> invCls = Class.forName(paramNames(a.l3EntryCtorDesc).get(0), false, loader);
				Field nf = fieldOf(mc.getClass(), Anchor.fieldName(a.l3RenderEngineField));
				Constructor<?> ctor = Class.forName(a.l3NewGui, false, loader)
						.getConstructor(invCls, Object.class, String.class);
				// r08 补写：换世界玩家重建＝X 归 0，开盘时玩家必在场——幂等再武装基岩豁免。
				CreativeRedoHooks.armNow(a, mc);
				display(a, mc, ctor.newInstance(arg1, nf.get(mc), a.version));
			} else {
				Class<?> gsCls = Class.forName(a.l3PlayerClass, false, loader);
				Field pf = fieldOf(mc.getClass(), Anchor.fieldName(a.l3RenderEngineField));
				Object engine = pf.get(mc);
				// CrGuiCreative 声明签名＝(gs, Object)，Object 位运行期收渲染引擎真件。
				Constructor<?> ctor = Class.forName(a.l3NewGui, false, loader)
						.getConstructor(gsCls, Object.class);
				display(a, mc, ctor.newInstance(arg1, engine));
			}
			System.out.println("[CreativeRedo] " + a.version + ": creative screen opened (" + a.l3NewGui + ")");
			return;
		}
		nativeScreen(a, mc, arg1, arg2);
	}

	private static void tryNative(Object mc, Object arg1, Object arg2, String versionKey) {
		try {
			nativeScreen(AnchorRegistry.byVersion(versionKey), mc, arg1, arg2);
		} catch (Throwable t2) {
			System.out.println("[CreativeRedo] native fallback FAILED too: " + t2);
		}
	}

	private static void nativeScreen(Anchor a, Object mc, Object arg1, Object arg2) throws Exception {
		if (a == null || a.l3EntryGui == null) {
			System.out.println("[CreativeRedo] nativeScreen: no L3 anchor, leave screen alone");
			return;
		}
		ClassLoader loader = mc.getClass().getClassLoader();
		List<String> params = paramNames(a.l3EntryCtorDesc);
		Class<?>[] types = new Class<?>[params.size()];
		Object[] args = new Object[params.size()];
		for (int i = 0; i < types.length; i++) {
			types[i] = Class.forName(params.get(i), false, loader);
			args[i] = i == 0 ? arg1 : arg2;
		}
		Constructor<?> ctor = Class.forName(a.l3EntryGui, false, loader).getConstructor(types);
		display(a, mc, ctor.newInstance(args));
	}

	/** guiCtorDesc 参数表→内部名列表：`(Lgh;[Lev;)V` → ["gh","[Lev;"]（L…; 去壳，[ 前缀原样）。
	 *  包私有＝PickerHooks.nativePicker 双参回落同读。 */
	static List<String> paramNames(String desc) {
		List<String> out = new ArrayList<String>();
		int i = 1;
		int end = desc.indexOf(')');
		while (i < end) {
			char c = desc.charAt(i);
			if (c == 'L') {
				int semi = desc.indexOf(';', i);
				out.add(desc.substring(i + 1, semi));
				i = semi + 1;
			} else if (c == '[') {
				int j = i;
				while (desc.charAt(j) == '[') {
					j++;
				}
				if (desc.charAt(j) == 'L') {
					int semi = desc.indexOf(';', j);
					out.add(desc.substring(i, semi + 1));
					i = semi + 1;
				} else {
					// 基本类型数组（本代锚表无此形）——防御性单字符推进。
					out.add(desc.substring(i, j + 1));
					i = j + 1;
				}
			} else {
				i++;
			}
		}
		return out;
	}

	private static void display(Anchor a, Object mc, Object screen) throws Exception {
		// l3DisplayMethod = "a:(Lda;)V"——参数型从描述符解，反射走主类公有方法。
		String desc = a.l3DisplayMethod.substring(a.l3DisplayMethod.indexOf(':') + 1);
		// "(Lda;)V" → "da"：去 "(L" 头与 ";)" V 尾。
		String base = desc.substring(2, desc.length() - 3);
		Class<?> baseCls = Class.forName(base, false, mc.getClass().getClassLoader());
		Method m = mc.getClass().getMethod(Anchor.methodName(a.l3DisplayMethod), baseCls);
		m.invoke(mc, screen);
	}

	private static Field fieldOf(Class<?> start, String name) throws NoSuchFieldException {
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
