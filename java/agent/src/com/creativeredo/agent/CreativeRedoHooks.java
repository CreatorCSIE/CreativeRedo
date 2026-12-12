package com.creativeredo.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.WeakHashMap;

/**
 * 运行期挂载（spec §4）：按 strategy 取/造 Creative 实例 → 覆写主类控制器字段 →
 * ShadowState 登记身份。install 幂等（注入点方法体可能有多个返回，逐返回插调用）。
 *
 * 注入宿主分两类：主类 <init>（0110/0630，self=mc）与外围类方法（a1.1.2 jq/gy、
 * b1.7.3 fj/rq/nb，self≠mc）——后者反射扫 self 的字段找一个 mainClass 类型引用。
 */
public final class CreativeRedoHooks {

	/** 免伤总闸（时代语义＝单 JVM 单客户端；HurtGuard 注入体读它）。 */
	private static volatile boolean active;
	private static final WeakHashMap<Object, Boolean> DRIFTED = new WeakHashMap<Object, Boolean>();

	private CreativeRedoHooks() {
	}

	/** AnchorTransformer 尾插的挂点。任何异常只记日志，绝不炸游戏（Phase 0 冒烟纪律）。 */
	public static void install(Object self, String versionKey) {
		try {
			doInstall(self, versionKey);
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] install FAILED " + versionKey + ": " + t);
			t.printStackTrace(System.out);
		}
	}

	private static synchronized void doInstall(Object self, String versionKey) throws Exception {
		Anchor a = AnchorRegistry.byVersion(versionKey);
		if (a == null) {
			return;
		}
		Object mc = resolveMc(a, self);
		if (mc == null) {
			System.out.println("[CreativeRedo] no Minecraft ref in " + self.getClass().getName());
			return;
		}
		ClassLoader loader = mc.getClass().getClassLoader();
		Class<?> creative = Class.forName(a.creativeClass.replace('/', '.'), false, loader);
		Field ctrl = fieldOf(mc.getClass(), Anchor.fieldName(a.mainControllerField));
		Object cur = ctrl.get(mc);
		if (creative.isInstance(cur)) {
			mark(mc); // 已是目标身份（官方已构造或前次注入未被覆写）
			return;
		}
		// b1.7.3 实跑取证：SP 进世界连刷两次赋值点（rq.e→fj.a），后一次 new os 覆写我们的
		// 注入件——幂等必须按控制器身份判，不能按 mc 一次性短路（旧 INSTALLED 早退＝FAIL 根因）。
		Object inst;
		if ("directCtor".equals(a.strategy)) {
			System.out.println("[CreativeRedo] " + a.version + ": directCtor but controller is not Creative; leave as-is");
			return;
		} else if ("allocateInstance+manualFields".equals(a.strategy)) {
			inst = allocate(a, mc, loader, creative);
		} else { // reflectNewInstance+putfield / reflectDirect
			inst = reflectNew(a, mc, creative);
		}
		ctrl.set(mc, inst);
		mark(mc);
		System.out.println("[CreativeRedo] " + a.version + ": Creative installed via "
				+ self.getClass().getName() + " (" + a.strategy + ")");
		watchDrift(a, mc, ctrl, creative);
	}

	/** b1.7.3 实跑取证：终态控制器与行为不符（瞬破 FAIL）——加 60s 漂移看门狗：
	 *  控制器被游戏再次覆写即记类名并重挂（兼作诊断与竞态自愈）。 */
	private static void watchDrift(final Anchor a, final Object mc, final Field ctrl, final Class<?> creative) {
		synchronized (DRIFTED) {
			if (DRIFTED.containsKey(mc)) {
				return;
			}
			DRIFTED.put(mc, Boolean.TRUE);
		}
		Thread t = new Thread(new Runnable() {
			@Override
			public void run() {
				for (int i = 0; i < 120; i++) {
					try {
						Thread.sleep(500);
						Object cur = ctrl.get(mc);
						if (!creative.isInstance(cur)) {
							System.out.println("[CreativeRedo] " + a.version + ": controller drifted to "
									+ (cur == null ? "null" : cur.getClass().getName()) + "; reinstalling");
							doInstall(mc, a.version);
						}
					} catch (InterruptedException e) {
						return;
					} catch (Throwable ignored) {
					}
				}
			}
		}, "CreativeRedo-drift");
		t.setDaemon(true);
		t.start();
	}

	private static Object resolveMc(Anchor a, Object self) throws Exception {
		Class<?> mcClass = Class.forName(a.mainClass.replace('/', '.'), false, self.getClass().getClassLoader());
		// self 即主类或其子类实例（0630 实跑取证：applet 子类 r extends aw，<init> 尾插时 this=r）。
		if (mcClass.isAssignableFrom(self.getClass())) {
			return self;
		}
		for (Class<?> c = self.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
			for (Field f : c.getDeclaredFields()) {
				if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())
						&& mcClass.isAssignableFrom(f.getType())) {
					f.setAccessible(true);
					Object v = f.get(self);
					if (v != null) {
						return v;
					}
				}
			}
		}
		return null;
	}

	/** 0110 路线：Unsafe.allocateInstance ＋ 手写基类字段（案卷 §6.1 indevInject 实证形状）。 */
	private static Object allocate(Anchor a, Object mc, ClassLoader loader, Class<?> creative) throws Exception {
		Field uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
		uf.setAccessible(true);
		sun.misc.Unsafe unsafe = (sun.misc.Unsafe) uf.get(null);
		Object inst = unsafe.allocateInstance(creative);
		// 基类链上写字段：a=mc、b=true；manualFields 声明的自有引用字段留 null（allocate 即零值，仅验证存在）。
		setInHierarchy(inst, Anchor.fieldName(a.baseMcField), mc);
		setInHierarchy(inst, Anchor.fieldName(a.flagField), Boolean.TRUE);
		for (String mf : a.manualFields) {
			String name = Anchor.fieldName(mf);
			fieldOf(creative, name); // 缺字段＝表与实物不符，抛
		}
		return inst;
	}

	private static Object reflectNew(Anchor a, Object mc, Class<?> creative) throws Exception {
		if (!a.creativeCtor) {
			throw new IllegalStateException(a.version + ": creativeCtor=false but strategy needs ctor");
		}
		for (Constructor<?> c : creative.getConstructors()) {
			if (c.getParameterTypes().length == 1 && c.getParameterTypes()[0].isInstance(mc)) {
				c.setAccessible(true);
				return c.newInstance(mc);
			}
		}
		throw new NoSuchMethodException(a.creativeClass + " has no public (Minecraft) ctor");
	}

	private static void setInHierarchy(Object inst, String name, Object value) throws Exception {
		fieldOf(inst.getClass(), name).set(inst, value);
	}

	private static Field fieldOf(Class<?> start, String name) throws NoSuchFieldException {
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				// getDeclaredField：混淆名谱字段多为包私有/protected（0110 c/a.a 实跑实证），getField 只认 public 不够。
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + " not in " + start.getName() + " hierarchy");
	}

	private static void mark(Object mc) {
		ShadowState.setCreative(mc, true);
		active = true;
	}

	/** HurtGuard 注入体读点。 */
	public static boolean protectHurt() {
		return active;
	}
}
