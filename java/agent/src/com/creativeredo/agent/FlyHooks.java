package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.WeakHashMap;

/**
 * 5C 飞行回植（design-phase5 §3）：b1.8 制式＝EntityPlayerSP.onLivingUpdate 双击跳翻转
 * （L144-151 jump 边沿＋7 tick 窗）＋±0.15D 操控（L153-161，sneak 先 jump 后）＋落地退飞
 * （L164-165）＋EntityPlayer.moveEntityWithHeading 飞行分支（L928-937：save d9→
 * jumpMovementFactor=0.05→super→motY=d9·0.6＝重力抵消）。旧代无 PlayerCapabilities＝
 * 旗标宿主走 agent 影子状态（织入纪律 2，WeakHashMap per-player）；allowFlying≡
 * creativeActive()（本仓无「禁飞创造」形态，在册差异）。
 * 混淆名一律读锚表 layers.flyRefs（AGENTS.md 锚表纪律）。FLYMOVE 罩点在 EntityLiving.
 * onLivingUpdate 调用位＝全生物共路：影子表 get 未中（非创造客户端玩家）直通零开销。
 * 任何异常只打日志，绝不炸游戏（Phase 0 纪律）。
 */
public final class FlyHooks {

	/** 影子旗标（b1.8 四旗标中飞行相关两件＋双击计时＋物理暂存）。 */
	static final class FlyState {
		boolean prevJump;
		int jumpTicks;
		boolean flying;
		double savedMotY;
	}

	private static final WeakHashMap<Object, FlyState> STATES = new WeakHashMap<Object, FlyState>();

	/** 每版字段解析缓存（单 JVM 单版本；解析失败记 null 不再重试）。 */
	private static final class Res {
		final Anchor anchor;
		Field input;
		Field jump;
		Field jumpArr;
		int jumpIdx;
		int[] pollKeys;
		Field sneak;
		Field motY;
		Field onGround;

		Res(Anchor a) {
			anchor = a;
		}
	}

	private static final HashMap<String, Res> RES = new HashMap<String, Res>();

	private FlyHooks() {
	}

	/** FLYTICK 点 1（updatePlayerMoveState 调用前）：jump 边沿基线读（b1.8 L112 z1 同位）。 */
	public static void flyPre(Object sp, String version) {
		try {
			FlyState s = STATES.get(sp);
			if (!CreativeRedoHooks.creativeActive()) {
				if (s != null) {
					s.flying = false;
					s.prevJump = false;
				}
				return;
			}
			Res r = res(version, sp);
			if (r == null) {
				return;
			}
			if (s == null) {
				s = new FlyState();
				STATES.put(sp, s);
			}
			s.prevJump = readJump(r, sp);
		} catch (Throwable t) {
			log(version, t);
		}
	}

	/** FLYTICK 点 2（super.onLivingUpdate 前）：双击翻转（7 tick 窗）＋飞行中 ±0.15D
	 *  操控（b1.8 L144-161 同位）。计时递减＝b1.8 EntityPlayer.onLivingUpdate L303-304
	 *  （super 内）之后位——本钩在 super 前，故翻转判后自减，窗宽同值。 */
	public static void flyTick(Object sp, String version) {
		try {
			FlyState s = STATES.get(sp);
			if (!CreativeRedoHooks.creativeActive()) {
				if (s != null) {
					s.flying = false;
					s.jumpTicks = 0;
					s.prevJump = false;
				}
				return;
			}
			Res r = res(version, sp);
			if (r == null) {
				return;
			}
			if (s == null) {
				s = new FlyState();
				STATES.put(sp, s);
			}
			boolean cur = readJump(r, sp);
			boolean edge = cur && !s.prevJump;
			s.prevJump = cur;
			if (edge) {
				if (s.jumpTicks == 0) {
					s.jumpTicks = 7;
				} else {
					s.flying = !s.flying;
					s.jumpTicks = 0;
				}
			}
			if (s.jumpTicks > 0) {
				s.jumpTicks--;
			}
			if (s.flying) {
				double m = getMotY(r, sp);
				if (r.sneak != null && r.input != null && r.sneak.getBoolean(r.input.get(sp))) {
					m -= 0.15;
				}
				if (cur) {
					m += 0.15;
				}
				setMotY(r, sp, m);
				// 5C-2 endFix（Indev）：saved＝操控后、本代移动泵改写前的 motY。
				s.savedMotY = m;
			}
		} catch (Throwable t) {
			log(version, t);
		}
	}

	/** FLYTICK 点 3（super 后＝本 tick 移动结算毕）：落地退飞（b1.8 L164-165 同位）；
	 *  切回生存同点即禁飞（验收面「回生存禁飞坠落」）。 */
	public static void flyPost(Object sp, String version) {
		try {
			FlyState s = STATES.get(sp);
			if (s == null || !s.flying) {
				return;
			}
			if (!CreativeRedoHooks.creativeActive()) {
				s.flying = false;
				return;
			}
			Res r = res(version, sp);
			if (r == null) {
				return;
			}
			if (r.onGround.getBoolean(sp)) {
				s.flying = false;
				return;
			}
			// 5C-2（Indev 代形）：无 moveEntityWithHeading 罩层可裹（重力线在 moveEntity
			// 调用之后，罩点写回必被覆写）＝tick 尾终值写回 saved·0.6，抵消本代重力/阻尼。
			if (r.anchor.flyEndFix) {
				setMotY(r, sp, s.savedMotY * 0.6D);
			}
		} catch (Throwable t) {
			log(version, t);
		}
	}

	/** FLYMOVE 前罩（moveEntityWithHeading 调用点）：d9＝含操控的 tick 初 motY 暂存
	 *  （b1.8 L929 同值——操控已在本法宿主 tick 的 flyTick 落位）。 */
	public static void flyMovePre(Object ent, String version) {
		try {
			FlyState s = STATES.get(ent);
			if (s == null || !s.flying) {
				return;
			}
			Res r = res(version, ent);
			if (r != null) {
				s.savedMotY = getMotY(r, ent);
			}
		} catch (Throwable t) {
			log(version, t);
		}
	}

	/** FLYMOVE 后罩：motY＝d9·0.6——super 内重力（−0.08）与落地清零全被回写抵消，
	 *  悬停＝净零沉降（b1.8 L933 同式）。 */
	public static void flyMovePost(Object ent, String version) {
		try {
			FlyState s = STATES.get(ent);
			if (s == null || !s.flying) {
				return;
			}
			Res r = res(version, ent);
			if (r != null) {
				setMotY(r, ent, s.savedMotY * 0.6D);
			}
		} catch (Throwable t) {
			log(version, t);
		}
	}

	/** FLYFACTOR（5C-r02 勘正）：moveFlying 系数换发——飞行态返回 0.05F（b1.8 真源＝
	 *  EntityPlayer L931 jumpMovementFactor=0.05f＋EntityLiving L551 空支取该字段；本代
	 *  系数硬码 0.02＝飞行机动只剩 40%，用户实测「水平偏慢」根因）。非飞行直通原值。
	 *  在册微差：本代水/岩浆支同点位（b1.8 该两支硬码 0.02 不走字段）＝飞行入水机动 +2.5×，
	 *  退化态无真源语义影响。 */
	public static float flyFactor(float def, Object ent, String version) {
		try {
			FlyState s = STATES.get(ent);
			if (s != null && s.flying) {
				return 0.05F;
			}
		} catch (Throwable t) {
			log(version, t);
		}
		return def;
	}

	/** motY 双面（5C-2）：Indev＝float 字段（Field.setDouble 对 float 抛 IllegalArgument，
	 *  按声明型分派）。 */
	private static double getMotY(Res r, Object ent) throws IllegalAccessException {
		return r.motY.getType() == float.class ? r.motY.getFloat(ent) : r.motY.getDouble(ent);
	}

	private static void setMotY(Res r, Object ent, double v) throws IllegalAccessException {
		if (r.motY.getType() == float.class) {
			r.motY.setFloat(ent, (float) v);
		} else {
			r.motY.setDouble(ent, v);
		}
	}

	private static Res res(String version, Object sp) {
		synchronized (RES) {
			Res r = RES.get(version);
			if (r == null) {
				r = resolve(version, sp);
				RES.put(version, r);
			}
			return r;
		}
	}

	/** 锚名表反射解析（名＋desc 双对，沿超类链；任何缺件＝整面作废返回 null）。 */
	private static Res resolve(String version, Object sp) {
		try {
			Anchor a = AnchorRegistry.byVersion(version);
			if (a == null || a.flySpTick == null) {
				return null;
			}
			Res r = new Res(a);
			// 5R 键态三形：poll 自泵（12a_03）＞数组键（13a_03）＞MI Z 字段（存量全形）。
			if (a.flyJumpPollKeys != null && !a.flyJumpPollKeys.isEmpty()) {
				String[] ps = a.flyJumpPollKeys.split("\\|");
				int[] ks = new int[ps.length];
				for (int i = 0; i < ps.length; i++) {
					ks[i] = Integer.parseInt(ps[i].trim());
				}
				r.pollKeys = ks;
			} else if (a.flyJumpKeysArray != null && !a.flyJumpKeysArray.isEmpty()) {
				r.jumpArr = field(sp.getClass(), Anchor.fieldName(a.flyJumpKeysArray), "[Z");
				r.jumpIdx = a.flyJumpIndex;
			} else {
				r.input = field(sp.getClass(), Anchor.fieldName(a.flyInputField),
						Anchor.fieldDesc(a.flyInputField));
				Class<?> inputCls = r.input.getType();
				r.jump = field(inputCls, Anchor.fieldName(a.flyJumpField), "Z");
			}
			// 5C-2 在册缺件：Indev/Infdev 无 sneak 旗标面＝null 跳过下降支（禁自创语义）。
			r.sneak = a.flySneakField == null || a.flySneakField.isEmpty()
					|| r.input == null ? null
					: field(r.input.getType(), Anchor.fieldName(a.flySneakField), "Z");
			// 5C-2 代形：Indev 物理全 float（motionY＝F），beta/alpha＝D——desc 读锚不硬编。
			r.motY = field(sp.getClass(), Anchor.fieldName(a.flyMotYField),
					Anchor.fieldDesc(a.flyMotYField));
			r.onGround = field(sp.getClass(), Anchor.fieldName(a.flyOnGroundField), "Z");
			System.out.println("[CreativeRedo] fly backport armed " + version);
			return r;
		} catch (Throwable t) {
			log(version, t);
			return null;
		}
	}

	/** 5R 键态三形统一读点：poll 自泵（agent 侧 Keyboard 同常量）／Player boolean[] 数组元
	 *  ／MI Z 字段（存量形）。 */
	private static boolean readJump(Res r, Object sp) throws IllegalAccessException {
		if (r.pollKeys != null) {
			for (int k : r.pollKeys) {
				if (org.lwjgl.input.Keyboard.isKeyDown(k)) {
					return true;
				}
			}
			return false;
		}
		if (r.jumpArr != null) {
			return ((boolean[]) r.jumpArr.get(sp))[r.jumpIdx];
		}
		return r.jump.getBoolean(r.input.get(sp));
	}

	private static Field field(Class<?> start, String name, String desc) throws NoSuchFieldException {
		for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				if (typeDesc(f.getType()).equals(desc)) {
					f.setAccessible(true);
					return f;
				}
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name + ":" + desc + " not in " + start.getName() + " hierarchy");
	}

	private static String typeDesc(Class<?> t) {
		if (t == int.class) {
			return "I";
		}
		if (t == boolean.class) {
			return "Z";
		}
		if (t == byte.class) {
			return "B";
		}
		if (t == char.class) {
			return "C";
		}
		if (t == short.class) {
			return "S";
		}
		if (t == float.class) {
			return "F";
		}
		if (t == double.class) {
			return "D";
		}
		if (t == long.class) {
			return "J";
		}
		if (t == void.class) {
			return "V";
		}
		if (t.isArray()) {
			return "[" + typeDesc(t.getComponentType());
		}
		return "L" + t.getName().replace('.', '/') + ";";
	}

	private static void log(String version, Throwable t) {
		System.out.println("[CreativeRedo] fly hook FAILED " + version + ": " + t);
	}
}
