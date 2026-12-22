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
		// 5Q（0.0.15a～0.0.23a 早期段，用户裁定 2026-12-22）：flagOnly＝无控制器架构靶的最小
		// 装创——本代游戏本体即创造（无 GameMode/PlayerController，案卷 §1.7），创造语义载体＝
		// agent 闸（creativeActive）＋原生盘供源扩列（blockScan）＋飞行腿织入面；无控制器可顶、
		// 无字段可换发＝搓控制器实例零消费者（5M 戒律的「Test 都缺」支在本代退化为纯旗标制）。
		if ("flagOnly".equals(a.strategy)) {
			mark(mc);
			extendCreativeTiles(a, loader);
			PickerHooks.armPanel(a); // 5Q 面板底自适应（21a_01 溢出案；panelRefs 缺＝无操作）
			armNow(a, mc); // 5Q 基岩门＝原生 userType≥100 豁免（0630 gi.X 同族，3C-r09 制式：
			// install 时玩家未建＝armNow 扑空属常态，ARM 织入玩家构造器尾 armPlayer 为真挂点）
			System.out.println("[CreativeRedo] " + a.version + ": flagOnly install (creative gate armed)");
			return;
		}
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
		armController(a, mc);
		creativeBackfill(a, mc, inst, loader);
		System.out.println("[CreativeRedo] " + a.version + ": Creative installed via "
				+ self.getClass().getName() + " (" + a.strategy + ")");
		watchDrift(a, mc, ctrl, creative);
	}

	/** 5Q 早期盘 blockScan（flagOnly 支）：注册表数组非空枚追加进静态供源名单（PickerHooks.supply
	 *  同解析式）——原生 InventoryScreen 渲染名单全量＝全谱出盘；追加制保头 9 枚＝Inventory 灌槽
	 *  零行为差；已在名单者跳＝幂等。任何异常只记日志不阻断装创。 */
	@SuppressWarnings("unchecked")
	private static void extendCreativeTiles(Anchor a, ClassLoader loader) {
		if (!a.l2BlockScan || a.l2SupplyList == null || a.l2TileArray == null) {
			return;
		}
		try {
			String ref = a.l2SupplyList; // owner.name:Ljava/util/List;
			int colon = ref.indexOf(':');
			String left = ref.substring(0, colon);
			int dot = left.lastIndexOf('.');
			Class<?> userCls = Class.forName(left.substring(0, dot).replace('/', '.'), false, loader);
			Field lf = userCls.getDeclaredField(left.substring(dot + 1));
			lf.setAccessible(true);
			Object list = lf.get(null);
			if (!(list instanceof java.util.List)) {
				System.out.println("[CreativeRedo] " + a.version + ": blockScan FAILED (supplyList not a List)");
				return;
			}
			java.util.List<Object> tiles = (java.util.List<Object>) list;
			String ar = a.l2TileArray; // owner.name:[Lowner;
			colon = ar.indexOf(':');
			left = ar.substring(0, colon);
			dot = left.lastIndexOf('.');
			Class<?> regCls = Class.forName(left.substring(0, dot).replace('/', '.'), false, loader);
			Field af = regCls.getDeclaredField(left.substring(dot + 1));
			af.setAccessible(true);
			Object arr = af.get(null);
			if (!(arr instanceof Object[])) {
				System.out.println("[CreativeRedo] " + a.version + ": blockScan FAILED (tileArray not an array)");
				return;
			}
			int added = 0;
			for (Object t : (Object[]) arr) {
				if (t != null && !tiles.contains(t)) {
					tiles.add(t);
					added++;
				}
			}
			System.out.println("[CreativeRedo] " + a.version + ": blockScan supply extended +" + added
					+ " (total " + tiles.size() + ")");
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] " + a.version + ": blockScan FAILED: " + t);
		}
	}

	/** 5M-k（a1.2.6 活证，用户在册 2026-12-20）：Alpha 原生创造控制器 9 格回填法
	 *  （containerRefs.backfillMethod＝jt.b(eb) 形）——原生调用点在进世界/重生路，
	 *  install 落 le.c 尾＝赶不上首铺；装创完成后反射打一次（重生路原生自动）。
	 *  键缺位＝不调（其余靶零行为变化）；异常只记日志不阻断。 */
	private static void creativeBackfill(Anchor a, Object mc, Object ctrl, ClassLoader loader) {
		Object bm = a.l2ContainerRefs == null ? null : a.l2ContainerRefs.get("backfillMethod");
		Object pf = a.l2ContainerRefs == null ? null : a.l2ContainerRefs.get("backfillPlayerField");
		if (bm == null || pf == null) {
			return;
		}
		try {
			String s = (String) bm;
			int i1 = s.indexOf('|');
			int i2 = s.indexOf('|', i1 + 1);
			Class<?> arg = Class.forName(s.substring(i2 + 3, s.length() - 3).replace('/', '.'),
					false, loader);
			java.lang.reflect.Method m = ctrl.getClass().getMethod(s.substring(i1 + 1, i2), arg);
			Field f = fieldOf(mc.getClass(), Anchor.fieldName((String) pf));
			Object player = f.get(mc);
			if (player != null) {
				m.invoke(ctrl, player);
				System.out.println("[CreativeRedo] " + a.version + ": creative backfill fired ("
						+ s + ")");
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] " + a.version + ": creative backfill FAILED: " + t);
		}
	}

	/** 3C-r11（用户裁定：接 0630/a1.1.2 残件 PlayerControllerCreative，0110 接线先例；
	 *  retromcp tiny 实证映射 0630=bt/aw.a:Lbb;／a1.1.2=il/Minecraft.b:Lhq;）。换发后原生
	 *  创造四门全开：@543 免 leftClickCounter、setCurrentItem(creative)、shouldDrawHUD=false、
	 *  onRespawn 铺 9 块（Session.registeredBlocksList 28 项≥9 无越界）。0630 字段静态声明
	 *  SP 型（bt 非 bb 子类）反射 set 被拒→Unsafe.putObject 旁路（allocateInstance 同路先例）；
	 *  a1.1.2 声明基类型 hq 普通 set 即过。任何异常只记日志不阻断装创。 */
	private static void armController(Anchor a, Object mc) {
		if (a.l3ControllerClass == null || a.l3ControllerField == null) {
			return;
		}
		try {
			ClassLoader loader = mc.getClass().getClassLoader();
			Class<?> pc = Class.forName(a.l3ControllerClass, true, loader);
			// 声明型优先（a1.1.2 运行时 mc＝legacyfix 子类 fm，ctor 按声明型 net/minecraft/client/Minecraft）；
			// 无登记则退回运行时类（0630＝aw 同形）。两型都试。
			Object ctrl;
			if (a.l3ControllerCtorArg != null) {
				Class<?> arg = Class.forName(a.l3ControllerCtorArg.replace('/', '.'), false, loader);
				ctrl = pc.getConstructor(arg).newInstance(mc);
			} else {
				ctrl = pc.getConstructor(mc.getClass()).newInstance(mc);
			}
			Field f = fieldOf(mc.getClass(), Anchor.fieldName(a.l3ControllerField));
			f.setAccessible(true);
			try {
				f.set(mc, ctrl);
			} catch (IllegalArgumentException iae) {
				Field uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
				uf.setAccessible(true);
				sun.misc.Unsafe unsafe = (sun.misc.Unsafe) uf.get(null);
				unsafe.putObject(mc, unsafe.objectFieldOffset(f), ctrl);
			}
			System.out.println("[CreativeRedo] " + a.version + ": playerController -> "
					+ a.l3ControllerClass + " (native creative gates armed)");
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] " + a.version + ": controller swap FAILED: " + t);
		}
	}

	/** ARM 织入体挂点（3C-r09，用户裁定替代守护线程重试）：dd 构造器尾插——玩家件新建即写
	 *  gi.X=100（Infdev 原生 gameMode 创造标记；基岩门＝aw.a(I)V `block==gs.z && dd.X<100
	 *  → return`，全 jar 唯一引用）。换世界/重生玩家重建自动再武装，无超时窗。
	 *  b1.7.3/a1.1.2 无原生 gameMode＝锚表不登 playerCtor，天然无此挂点。任何异常只记日志。 */
	public static void armPlayer(Object player, String versionKey) {
		try {
			Anchor a = AnchorRegistry.byVersion(versionKey);
			if (a == null || a.l3GameModeField == null) {
				return;
			}
			Field xf = fieldOf(player.getClass(), Anchor.fieldName(a.l3GameModeField));
			xf.setByte(player, (byte) 100);
			System.out.println("[CreativeRedo] " + a.version + ": gameMode "
					+ Anchor.fieldName(a.l3GameModeField) + "=100 armed (native bedrock exemption)");
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] armPlayer FAILED " + versionKey + ": " + t);
		}
	}

	/** ContainerScreens 开屏补写入口（双保险，幂等）。 */
	public static void armNow(Anchor a, Object mc) {
		if (a.l3GameModeField == null || a.l3EntryPlayerField == null) {
			return;
		}
		try {
			Field pf = fieldOf(mc.getClass(), Anchor.fieldName(a.l3EntryPlayerField));
			Object player = pf.get(mc);
			if (player != null) {
				armPlayer(player, a.version);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] " + a.version + ": gameMode arm FAILED: " + t);
		}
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
		// 5H（design-picker-engine §2.2，1231 instanceof 改造）：flagField 灭失代（可读源
		// PlayerController 无旗标＝形态面类身份制）＝跳写旗；install 幂等门本就按
		// creative.isInstance 判＝零额外改造。
		if (a.flagField != null) {
			setInHierarchy(inst, Anchor.fieldName(a.flagField), Boolean.TRUE);
		}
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

	/** GATE 注入体读点（Phase 3 3A 耐久抑制）：与免伤同闸——创造控制器 installed 在场即真
	 * （spec §3 条款 4；多实例串态风险记 §7 风险 4，Phase 4 统一处理）。 */
	public static boolean creativeActive() {
		return active;
	}

	/** 5F-2r 中立调用方旗标（本窗真源勘正：b1.9-pre5 过滤法 func_40473_b 仅挂
	 *  EntityMob.findPlayerToAttack 一个调用点，ChunkProvider/音效/刷怪等咽喉旧调用方
	 *  走无过滤 getClosestPlayer＝单咽喉无条件过滤＝回植有害〔创造玩家 chunk 被周期 drop
	 *  ＝位移冻结〕。本旗标把咽喉过滤限定在索敌栈帧内：NWRAP 织点 enter/exit 包裹
	 *  deleg 调用，NEUTRAL 织点圈体守卫先读此旗。enter/exit 间仅一条 INVOKEVIRTUAL
	 *  （无异常面），单人/内建服同线程 tick＝无并发窗口。 */
	private static boolean neutralOn;

	public static void neutralEnter() {
		neutralOn = true;
	}

	public static void neutralExit() {
		neutralOn = false;
	}

	public static boolean neutralActive() {
		return neutralOn;
	}
}
