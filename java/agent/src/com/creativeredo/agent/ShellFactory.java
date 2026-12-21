package com.creativeredo.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * 通用容器引擎·薄壳生成器（design-container-engine §2.1，用户批准 2026-12-14）。
 * 运行时 ASM 按锚表 containerRefs 造四型薄壳（Gui/Container/Slot/Inventory），
 * sun.misc.Unsafe.defineClass 挂游戏 loader（harness -cp 单 loader 制实证；壳落
 * com.creativeredo.agent 包＝签名域隔离，承 b1.7.3 CrRelocate 教训）。壳体内零直接
 * 链接时代成员（默认包成员跨包不可直链＝tw.b 包私有先例）——一切语义走 Core 静态转发。
 * 新类自产码无 StackMapTable 债（织入 1 制式）；只造新类不动既有类结构（织入 2 无关）。
 */
public final class ShellFactory {

	private static final String CORE = "com/creativeredo/agent/CreativeContainerCore";
	private static final String PICKER_CORE = "com/creativeredo/agent/PickerCore";
	private static final String SINK = "com/creativeredo/agent/CreativeClickSink";
	private static final Map<String, Class<?>[]> CACHE = new ConcurrentHashMap<String, Class<?>[]>();
	private static final Map<String, Class<?>> PICKER_CACHE = new ConcurrentHashMap<String, Class<?>>();
	private static Object unsafe;
	private static Method defineClass;

	private ShellFactory() {
	}

	/** 开盘：造 Container 壳→铺 72＋9 槽→造 Gui 壳→装配登记→返屏实例（PickerHooks display）。
	 *  arg1＝ENTRY 换发实参（beta＝玩家 gq）。失败返 null＝调用侧回落原生盘。 */
	public static Object open(Object mc, Object arg1, Anchor a) {
		try {
			Map<String, Object> cr = a.l2ContainerRefs;
			ClassLoader loader = mc.getClass().getClassLoader();
			Class<?>[] sh = shells(a, loader, cr);
			CreativeContainerCore.Resolved r = resolved(a, loader);
			CreativeContainerCore.State s = CreativeContainerCore.newState(r);
			Object container = null;
			Object inv = null;
			Object gui;
			if (r.ghostCursor) {
				// 5F-0f 初代容器代装配（design §2/§3，叶 PickerScreen0124 r16 同制）：Slot final＝
				// 原生 b/j 直链＋每格 SupplyCell 包装库存（槽号恒 0＝绕 painter 盔甲占位支）；
				// 热键栏 9 槽＝真实玩家库存（RETARGET 语境 arg1）直挂槽号 0-8；cursorInv（crIdx=-1）
				// 经 finishOpen 登记＝ghost Slot 惰性建于首次 syncGhost（Core 侧）。
				r.fCrIdx = sh[3].getField("crIdx");
				gui = sh[0].getConstructor(r.invCls).newInstance(arg1);
				Constructor<?> cell = sh[3].getConstructor(int.class);
				for (int row = 0; row < 9; row++) {
					for (int col = 0; col < 8; col++) {
						Object c1 = cell.newInstance(Integer.valueOf(col + row * 8));
						CreativeContainerCore.bind(c1, s);
						CreativeContainerCore.addSlot(r, gui, r.slotCtor.newInstance(new Object[] { gui, c1,
								Integer.valueOf(0), Integer.valueOf(8 + col * 18), Integer.valueOf(18 + row * 18) }));
					}
				}
				for (int i = 0; i < 9; i++) {
					CreativeContainerCore.addSlot(r, gui, r.slotCtor.newInstance(new Object[] { gui, arg1,
							Integer.valueOf(i), Integer.valueOf(8 + i * 18), Integer.valueOf(184) }));
				}
				inv = cell.newInstance(Integer.valueOf(-1));
				s.cursorInv = inv;
				s.hotbar = arg1;
			} else if (containerShim(sh)) {
				inv = sh[3].newInstance();
				container = sh[1].newInstance();
				for (int row = 0; row < 9; row++) {
					for (int col = 0; col < 8; col++) {
						CreativeContainerCore.addSlot(r, container,
								CreativeContainerCore.newSlot(r, null, inv, col + row * 8, 8 + col * 18, 18 + row * 18));
					}
				}
				Object iu = r.fPlayerInv.get(arg1);
				for (int i = 0; i < 9; i++) {
					// 5N 勘正（b1.0 r02→r05 三窗活证，本窗 javap 全链钉死）：beta ef＝双槽号制——
					// d（ctor arg2）＝库存局部下标（ef.b()→e.c(d)：fx＝main[36]/armor[4] 两数组映射，
					// 传 100+i/72+i 皆绕进 armor 支 AIOOBE＝r03/r04 渲染路实锤）；a＝容器槽号
					// （原生 ci.a(ef)V addSlot 自派＝列表下标，fg.a(III)V 点击路读 ef.a→ji.a（不校验
					// windowId）→ci.a(slotId)＝e.get 列表语义）。正解＝ctor 传 i（0..8），a 由原生
					// addSlot 自派 72+i＝supplyClick ≥GRID 透传 super 恰命中热键栏槽。下排失灵的
					// 真凶＝原生 mouseClicked 纵界 quirk（clickBoundsQuirk 覆写路，见 genGui 5N r08）。
					// 勘正（2026-12-21 a1.2.6 四件实证窗）：本注释旧版「真凶＝Slot 壳 canPlace 恒
					// false」作废——Slot 壳（sh[2]）全库零实例化（newSlot 走原生 slotCtor），面板槽
					// ＝原生实例 canPlace 默认 true，genSlot 覆写＝死代码面（r05「canPlace 修后仍
					// −999」即自证）。
					CreativeContainerCore.addSlot(r, container,
							CreativeContainerCore.newSlot(r, null, iu, i, 8 + i * 18, 184));
				}
				gui = sh[0].getConstructor(r.containerCls).newInstance(container);
			} else {
				// 无包装代（0130/0223，本窗 javap）：槽表宿主＝GuiContainer 本身（j:List raw add）、
				// slotCtor 首参＝guiContainer、arg1＝玩家库存（ENTRY F2 链换发）＝热键栏宿主。
				inv = sh[3].newInstance();
				gui = sh[0].getConstructor(r.invCls).newInstance(arg1);
				for (int row = 0; row < 9; row++) {
					for (int col = 0; col < 8; col++) {
						CreativeContainerCore.addSlot(r, gui,
								CreativeContainerCore.newSlot(r, gui, inv, col + row * 8, 8 + col * 18, 18 + row * 18));
					}
				}
				for (int i = 0; i < 9; i++) {
					CreativeContainerCore.addSlot(r, gui,
							CreativeContainerCore.newSlot(r, gui, arg1, i, 8 + i * 18, 184));
				}
			}
			CreativeContainerCore.finishOpen(s, gui, container, inv, mc, arg1);
			System.out.println("[CreativeRedo] " + a.version + ": engine shell opened (items="
					+ s.items.size() + " maxOffset=" + s.maxOffset + ")");
			return gui;
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] engine open FAILED " + a.version + ": " + t);
			t.printStackTrace(System.out);
			return null;
		}
	}

	private static boolean containerShim(Class<?>[] sh) {
		return sh[1] != null;
	}

	// ---- 5H picker 引擎（design-picker-engine §2/§2.2）：薄壳 extends pickerBase 覆写
	// draw/click 转发 PickerCore（盘语义全住 Core＋锚表）；织入终审＝零新种别（覆写面
	// 非 final 四叶活证），入口换道复用 RETARGET。挂载/缓存制式同容器引擎。 ----

	/** 造 picker 薄壳实例（无参 ctor——基座无参制式实证）；失败返 null＝调用侧落硬叶。 */
	public static Object openPicker(Object mc, Anchor a) {
		try {
			Map<String, Object> pr = a.l2PickerRefs;
			ClassLoader loader = mc.getClass().getClassLoader();
			Class<?> cls = PICKER_CACHE.get(a.version);
			if (cls == null) {
				String name = "com/creativeredo/agent/CrPicker_" + a.version.replaceAll("[^A-Za-z0-9]", "_");
				byte[] b = genPickerShell(name, (String) a.l2PickerBase, a.version, pr);
				cls = define(loader, name, b);
				PICKER_CACHE.put(a.version, cls);
			}
			Object shell = cls.getConstructor().newInstance();
			System.out.println("[CreativeRedo] " + a.version + ": picker shell " + cls.getName());
			return shell;
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker open FAILED " + a.version + ": " + t);
			t.printStackTrace(System.out);
			return null;
		}
	}

	/** 薄壳生成：extends pickerBase；ctor＝super()＋PickerCore.init(this, versionKey)；
	 *  drawHook/clickHook＝覆写转发（名/形从锚表，public/protected 同基座声明面）。
	 *  自产码直线无分支＝无 StackMapTable 债（织入 1 制式，同容器薄壳）。 */
	private static byte[] genPickerShell(String name, String sup, String versionKey,
			Map<String, Object> pr) {
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(50, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, sup, null);
		String baseCtor = pr.get("baseCtor") == null ? "()V" : (String) pr.get("baseCtor");
		MethodVisitor mv;
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", baseCtor, false);
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitLdcInsn(versionKey);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER_CORE, "init",
				"(Ljava/lang/Object;Ljava/lang/String;)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		String[] draw = split((String) pr.get("drawHook"));
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, draw[0], draw[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ILOAD, 2);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER_CORE, "onDraw", "(Ljava/lang/Object;II)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		String[] click = split((String) pr.get("clickHook"));
		mv = cw.visitMethod(Opcodes.ACC_PROTECTED, click[0], click[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ILOAD, 2);
		mv.visitVarInsn(Opcodes.ILOAD, 3);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER_CORE, "onClick", "(Ljava/lang/Object;III)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		cw.visitEnd();
		return cw.toByteArray();
	}

	private static final Map<String, CreativeContainerCore.Resolved> RES = new ConcurrentHashMap<String, CreativeContainerCore.Resolved>();

	private static CreativeContainerCore.Resolved resolved(Anchor a, ClassLoader loader) throws Exception {
		CreativeContainerCore.Resolved r = RES.get(a.version);
		if (r == null) {
			r = new CreativeContainerCore.Resolved(a, loader);
			RES.put(a.version, r);
		}
		return r;
	}

	private static Class<?>[] shells(Anchor a, ClassLoader loader, Map<String, Object> cr) throws Exception {
		Class<?>[] c = CACHE.get(a.version);
		if (c != null) {
			return c;
		}
		String base = "com/creativeredo/agent/CrShell_" + a.version.replaceAll("[^A-Za-z0-9]", "_");
		String guiSup = (String) cr.get("guiContainer");
		String contSup = (String) cr.get("containerClass");
		String slotSup = (String) cr.get("slotClass");
		String invSup = (String) cr.get("invIface");
		// 5F-0f 旁门（design §3）：slotSubclassable:false（初代容器 b/j＝final 类）＝不产 Slot 壳
		// （open 直链原生 ctor），Inv 壳加 crIdx 字段＋(I)V ctor 变体（每格 SupplyCell 包装库存）；
		// 缺省（无键）＝现行为逐字节等价。
		boolean slotSub = !Boolean.FALSE.equals(cr.get("slotSubclassable"));
		byte[] guiB = genGui(base + "$Gui", guiSup, contSup, (String) cr.get("invIface"), cr);
		byte[] contB = contSup == null ? null : genContainer(base + "$Container", contSup, cr);
		byte[] slotB = slotSub ? genSlot(base + "$Slot", slotSup, cr) : null;
		byte[] invB = genInv(base + "$Inv", invSup, cr, !slotSub);
		c = new Class<?>[] {
				define(loader, base + "$Gui", guiB),
				contB == null ? null : define(loader, base + "$Container", contB),
				slotB == null ? null : define(loader, base + "$Slot", slotB),
				define(loader, base + "$Inv", invB) };
		CACHE.put(a.version, c);
		return c;
	}

	private static Class<?> define(ClassLoader loader, String name, byte[] bytes) throws Exception {
		if (unsafe == null) {
			Field theUnsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
			theUnsafe.setAccessible(true);
			unsafe = theUnsafe.get(null);
			defineClass = sun.misc.Unsafe.class.getDeclaredMethod("defineClass", String.class,
					byte[].class, int.class, int.class, ClassLoader.class,
					java.security.ProtectionDomain.class);
			defineClass.setAccessible(true);
		}
		return (Class<?>) defineClass.invoke(unsafe, name.replace('/', '.'), bytes, 0, bytes.length,
				loader, null);
	}

	// ---- 生成器（每型＝extends 锚名父＋覆写转发 Core 静态） ----

	/** Gui 壳：ctor＝(container) 或 (inventory)（无包装 Container 代）；bg/fg/close 钩转发；
	 *  implements CreativeClickSink（WHEEL steal 路由 sink 认；CSLOT 代点击＝Core.clickSink）。 */
	private static byte[] genGui(String name, String sup, String contSup, String invSup,
			Map<String, Object> cr) {
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(50, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, sup,
				new String[] { SINK });
		MethodVisitor mv;
		if (contSup != null) {
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(L" + contSup + ";)V", null, null);
			mv.visitCode();
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitVarInsn(Opcodes.ALOAD, 1);
			mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", "(L" + contSup + ";)V", false);
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		} else {
			// ASM 纪律：字段须先于方法 visit（本分支 b1.6.6 未触＝4C 首走，序已正）。
			cw.visitField(Opcodes.ACC_PUBLIC, "crInv", "L" + invSup + ";", null, null).visitEnd();
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(L" + invSup + ";)V", null, null);
			mv.visitCode();
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", "()V", false);
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitVarInsn(Opcodes.ALOAD, 1);
			mv.visitFieldInsn(Opcodes.PUTFIELD, name, "crInv", "L" + invSup + ";");
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		// bgHook：名+desc 从锚（beta a:(F)V／0223 d:()V）
		String[] bg = split((String) cr.get("bgHook"));
		mv = cw.visitMethod(Opcodes.ACC_PROTECTED, bg[0], bg[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "onBackground", "(Ljava/lang/Object;)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		// fgHook
		String[] fg = split((String) cr.get("fgHook"));
		mv = cw.visitMethod(Opcodes.ACC_PROTECTED, fg[0], fg[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "onForeground", "(Ljava/lang/Object;)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		// guiCloseHook（可空）
		String close = (String) cr.get("guiCloseHook");
		if (close != null) {
			String[] cl = split(close);
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, cl[0], cl[1], null, null);
			mv.visitCode();
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "onClose", "(Ljava/lang/Object;)V", false);
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		// 屏级事件泵鼠标法覆写（b1.6.6 r07 勘正：beta cy.e()V＝while(Mouse.next())f() 先抽干
		// 队列，runTick @363 吞轮读点在屏在位时不可达＝WHEEL steal 死路——0130/0223 indev 无
		// 此泵故换装可行）。f()V 每事件一跳：dWheel≠0＝分页消费＋吞事件；＝0＝透传 super（点击/
		// 移动零影响）。键＝mouseEventHook（无此键代不产＝0130/0223 切引擎仍走 WHEEL 路）。
		String mev = (String) cr.get("mouseEventHook");
		if (mev != null) {
			String[] mm = split(mev);
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, mm[0], mm[1], null, null);
			mv.visitCode();
			mv.visitMethodInsn(Opcodes.INVOKESTATIC, "org/lwjgl/input/Mouse", "getEventDWheel",
					"()I", false);
			mv.visitVarInsn(Opcodes.ISTORE, 1);
			Label passthru = new Label();
			mv.visitVarInsn(Opcodes.ILOAD, 1);
			mv.visitJumpInsn(Opcodes.IFEQ, passthru);
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitVarInsn(Opcodes.ILOAD, 1);
			mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "wheel", "(Ljava/lang/Object;I)V", false);
			mv.visitInsn(Opcodes.RETURN);
			mv.visitLabel(passthru);
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, mm[0], mm[1], false);
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		// sink 二法
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "creativeClick", "(III)Z", null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ILOAD, 2);
		mv.visitVarInsn(Opcodes.ILOAD, 3);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "clickSink", "(Ljava/lang/Object;III)Z", false);
		mv.visitInsn(Opcodes.IRETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "creativeWheel", "(I)V", null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "wheel", "(Ljava/lang/Object;I)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		// 5N r08：clickBoundsQuirk（锚键值＝"name:(III)V"，全 25 beta 靶扫＝仅 b1.0 在位）＝
		// 原生 mouseClicked 纵界误读宽字段（Core.onClick 注释在册）→壳整体覆写＝Core 复原路，
		// **不调 super**（原生判定即病灶）。无键代＝零覆写零回归。
		String cbq = (String) cr.get("clickBoundsQuirk");
		if (cbq != null) {
			String[] cm = split(cbq);
			mv = cw.visitMethod(Opcodes.ACC_PROTECTED, cm[0], cm[1], null, null);
			mv.visitCode();
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitVarInsn(Opcodes.ILOAD, 1);
			mv.visitVarInsn(Opcodes.ILOAD, 2);
			mv.visitVarInsn(Opcodes.ILOAD, 3);
			mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "onClick", "(Ljava/lang/Object;III)V", false);
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		cw.visitEnd();
		return cw.toByteArray();
	}

	/** Container 壳：doClick＝Core.supplyClick 仲裁 true⇒ACONST_NULL/ARETURN，false⇒super；
	 *  canInteract→true；drag→空体（b1.8 CC L85 同式）。 */
	private static byte[] genContainer(String name, String sup, Map<String, Object> cr) {
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(50, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, sup, null);
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", "()V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		String[] click = split((String) cr.get("containerClick")); // du|a|(IIZLgq;)Liw;｜(IILeh;)Lfy;
		// 5N 勘正（b1.0 窗 VerifyError 活证）：click 参表逐代漂移＝b1.6+ 带 shift（IIIZ+P）／
		// b1.0~b1.5 无 Z（II+P）＝按 desc 逐参转发，supplyClick 的 shift 位无参＝恒 0。
		String cdesc = click[1];
		java.util.List<Character> ck = new java.util.ArrayList<Character>();
		for (int ci0 = 1; ci0 < cdesc.length() && cdesc.charAt(ci0) != ')'; ci0++) {
			char ch0 = cdesc.charAt(ci0);
			if (ch0 == 'I' || ch0 == 'Z') ck.add(Character.valueOf(ch0));
			else if (ch0 == 'L') { ck.add(Character.valueOf('L')); ci0 = cdesc.indexOf(';', ci0); }
		}
		int pSlot = 1;
		int playerSlot = -1;
		int shiftSlot = -1;
		for (int k = 0; k < ck.size(); k++) {
			char t = ck.get(k).charValue();
			if (t == 'L') playerSlot = pSlot;
			if (t == 'Z') shiftSlot = pSlot;
			pSlot++;
		}
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, click[0], click[1], null, null);
		mv.visitCode();
		// (slotId,button,shift,player)＝(this=0,1,2,[3Z],player)
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ILOAD, 2);
		if (shiftSlot >= 0) {
			mv.visitVarInsn(Opcodes.ILOAD, shiftSlot);
		} else {
			mv.visitInsn(Opcodes.ICONST_0);
		}
		mv.visitVarInsn(Opcodes.ALOAD, playerSlot);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "supplyClick",
				"(Ljava/lang/Object;IIZLjava/lang/Object;)Z", false);
		Label back = new Label();
		mv.visitJumpInsn(Opcodes.IFEQ, back);
		mv.visitInsn(Opcodes.ACONST_NULL);
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitLabel(back);
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		int fs = 1;
		for (int k = 0; k < ck.size(); k++) {
			char t = ck.get(k).charValue();
			mv.visitVarInsn(t == 'L' ? Opcodes.ALOAD : Opcodes.ILOAD, fs);
			fs++;
		}
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, click[0], click[1], false);
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		String[] ci = split((String) cr.get("containerCanInteract"));
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, ci[0], ci[1], null, null);
		mv.visitCode();
		mv.visitInsn(Opcodes.ICONST_1);
		mv.visitInsn(Opcodes.IRETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		String drKey = (String) cr.get("containerDrag");
		String[] dr = drKey == null ? null : split(drKey);
		if (dr != null) {
			// 代缺位制式（5N 实证）：b1.0～b1.5 Container 无拖拽分选法（b1.6+ 进口）＝
			// 键不登＝不覆写，壳基类天然无此挂点。
			mv = cw.visitMethod(Opcodes.ACC_PROTECTED, dr[0], dr[1], null, null);
			mv.visitCode();
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		cw.visitEnd();
		return cw.toByteArray();
	}

	/** Slot 壳：ctor＝slotCtorDesc 原参表→super；canPlace 分流。
	 *  勘正（2026-12-21）：本壳类**当前全代零实例化**——open/newSlot 一律走原生 slotCtor
	 *  （面板槽＝原生实例，canPlace 默认 true＝原生态机闸自开），genSlot 产物＝设计预留死码；
	 *  保留待未来若需壳槽语义（如供给 canPlace 双保险真正生效）再接线。 */
	private static byte[] genSlot(String name, String sup, Map<String, Object> cr) {
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(50, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, sup, null);
		String ctor = (String) cr.get("slotCtorDesc");
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", ctor, null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		int n = 1;
		for (Class<?> t : paramsToLoad(ctor)) {
			mv.visitVarInsn(t == int.class || t == boolean.class ? Opcodes.ILOAD : Opcodes.ALOAD, n);
			n += t == long.class || t == double.class ? 2 : 1;
		}
		mv.visitMethodInsn(Opcodes.INVOKESPECIAL, sup, "<init>", ctor, false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		// 5N 分流制式（在册语义，壳若接线即生效）：原生 ci.a 态机「空槽放置」（227→247 ifeq 323）
		// 与「异 id 交换」（346 ifeq 657）两支要求 canPlace=true；制式＝按容器槽号分流：a≥GRID（72）
		// ＝热键栏槽→true；供给槽（<GRID）false（双保险，supplyClick 本就先拦）；缺键＝恒 false。
		// 注意（2026-12-21 a1.2.6 实证窗勘正）：本覆写**从未参与运行**（壳零实例化，见方法注释）
		// ＝b1.0 炸点⑧真凶唯 clickBoundsQuirk 一条，旧「canPlace 恒 false 亦是静默支」措辞作废。
		String[] cp = split((String) cr.get("slotCanPlace"));
		String numF = null;
		Object sf = cr.get("slotFields");
		if (sf instanceof Map && ((Map<String, Object>) sf).get("slotNumber") != null) {
			numF = Anchor.fieldName((String) ((Map<String, Object>) sf).get("slotNumber"));
		}
		mv = cw.visitMethod(Opcodes.ACC_PUBLIC, cp[0], cp[1], null, null);
		mv.visitCode();
		if (numF == null) {
			mv.visitInsn(Opcodes.ICONST_0);
		} else {
			mv.visitVarInsn(Opcodes.ALOAD, 0);
			mv.visitFieldInsn(Opcodes.GETFIELD, sup, numF, "I");
			Label supply = new Label();
			mv.visitIntInsn(Opcodes.SIPUSH, CreativeContainerCore.GRID);
			mv.visitJumpInsn(Opcodes.IF_ICMPLT, supply);
			mv.visitInsn(Opcodes.ICONST_1);
			mv.visitInsn(Opcodes.IRETURN);
			mv.visitLabel(supply);
			mv.visitInsn(Opcodes.ICONST_0);
		}
		mv.visitInsn(Opcodes.IRETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		cw.visitEnd();
		return cw.toByteArray();
	}

	/** Inventory 壳：invMethods 表逐法转发（size/get/getDec/set）＋常量面（name/limit/useable/changed）。
	 *  withIdx（5F-0f ghostSlot 旁门）＝加 public crIdx 字段＋(I)V ctor（每格 SupplyCell 包装库存：
	 *  idx=块下标，-1=光标库存；Core.invGet/invGetDec 按字段路由）。 */
	private static byte[] genInv(String name, String sup, Map<String, Object> cr, boolean withIdx) {
		Map<String, Object> im = (Map<String, Object>) cr.get("invMethods");
		String stack = (String) cr.get("stackClass");
		ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
		cw.visit(50, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, name, null, "java/lang/Object",
				new String[] { sup });
		if (withIdx) {
			// ASM 纪律：字段先于方法。
			cw.visitField(Opcodes.ACC_PUBLIC, "crIdx", "I", null, null).visitEnd();
			MethodVisitor ci = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(I)V", null, null);
			ci.visitCode();
			ci.visitVarInsn(Opcodes.ALOAD, 0);
			ci.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
			ci.visitVarInsn(Opcodes.ALOAD, 0);
			ci.visitVarInsn(Opcodes.ILOAD, 1);
			ci.visitFieldInsn(Opcodes.PUTFIELD, name, "crIdx", "I");
			ci.visitInsn(Opcodes.RETURN);
			ci.visitMaxs(0, 0);
			ci.visitEnd();
		}
		MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
		ctor.visitCode();
		ctor.visitVarInsn(Opcodes.ALOAD, 0);
		ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
		ctor.visitInsn(Opcodes.RETURN);
		ctor.visitMaxs(0, 0);
		ctor.visitEnd();
		// size
		String[] m = split((String) im.get("size"));
		emit(cw, m, "invSize", "(Ljava/lang/Object;)I", "I");
		// get (I)Lstack;
		m = split((String) im.get("get"));
		emitGet(cw, m, stack);
		// getDec (II)Lstack;＝五法代（0128/0129 invIface 无减栈法＝锚表负事实在册）
		// 不产＝表驱动裁剪（limit/changed/useable 同例制式）。
		if (im.get("getDec") != null) {
			m = split((String) im.get("getDec"));
			emitGetDec(cw, m, stack);
		}
		// set (ILstack;)V
		m = split((String) im.get("set"));
		emitSet(cw, m, stack);
		// name → "Creative"
		m = split((String) im.get("name"));
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
		mv.visitCode();
		mv.visitLdcInsn("Creative");
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
		// limit → 64（初代容器 a/b 五法无此面＝表驱动裁剪，5F-0f；changed/useable 同例在册）
		if (im.get("limit") != null) {
			m = split((String) im.get("limit"));
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
			mv.visitCode();
			mv.visitIntInsn(Opcodes.BIPUSH, 64);
			mv.visitInsn(Opcodes.IRETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		// changed/useable＝beta 代法面（indev IInventory 六法无此二＝表驱动裁剪，本窗 javap a/b 实证）
		if (im.get("changed") != null) {
			m = split((String) im.get("changed"));
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
			mv.visitCode();
			mv.visitInsn(Opcodes.RETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		if (im.get("useable") != null) {
			m = split((String) im.get("useable"));
			mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
			mv.visitCode();
			mv.visitInsn(Opcodes.ICONST_1);
			mv.visitInsn(Opcodes.IRETURN);
			mv.visitMaxs(0, 0);
			mv.visitEnd();
		}
		cw.visitEnd();
		return cw.toByteArray();
	}

	private static void emit(ClassWriter cw, String[] m, String core, String coreDesc, String ret) {
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, core, coreDesc, false);
		mv.visitInsn(ret.equals("I") ? Opcodes.IRETURN : Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
	}

	private static void emitGet(ClassWriter cw, String[] m, String stack) {
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "invGet", "(Ljava/lang/Object;I)Ljava/lang/Object;", false);
		mv.visitTypeInsn(Opcodes.CHECKCAST, stack);
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
	}

	private static void emitGetDec(ClassWriter cw, String[] m, String stack) {
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ILOAD, 2);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "invGetDec",
				"(Ljava/lang/Object;II)Ljava/lang/Object;", false);
		mv.visitTypeInsn(Opcodes.CHECKCAST, stack);
		mv.visitInsn(Opcodes.ARETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
	}

	private static void emitSet(ClassWriter cw, String[] m, String stack) {
		MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
		mv.visitCode();
		mv.visitVarInsn(Opcodes.ALOAD, 0);
		mv.visitVarInsn(Opcodes.ILOAD, 1);
		mv.visitVarInsn(Opcodes.ALOAD, 2);
		mv.visitMethodInsn(Opcodes.INVOKESTATIC, CORE, "invSet",
				"(Ljava/lang/Object;ILjava/lang/Object;)V", false);
		mv.visitInsn(Opcodes.RETURN);
		mv.visitMaxs(0, 0);
		mv.visitEnd();
	}


	private static String[] split(String nameDescOrTriple) {
		String s = nameDescOrTriple;
		int p = s.indexOf('|');
		if (p >= 0) {
			s = s.substring(p + 1);
		}
		int q = s.indexOf('|');
		if (q >= 0) { // owner|name|desc 三元面归一（同 Core.norm）
			s = s.substring(0, q) + ":" + s.substring(q + 1);
		}
		int c = s.indexOf(':');
		return new String[] { s.substring(0, c), s.substring(c + 1) };
	}

	private static java.util.List<Class<?>> paramsToLoad(String desc) {
		try {
			java.util.List<Class<?>> out = new java.util.ArrayList<Class<?>>();
			int i = 1;
			while (desc.charAt(i) != ')') {
				if (desc.charAt(i) == 'L') {
					int e = desc.indexOf(';', i);
					out.add(Object.class); // 仅取槽形占位（load 型＝引用）
					i = e + 1;
				} else if (desc.charAt(i) == 'I' || desc.charAt(i) == 'Z') {
					out.add(int.class);
					i++;
				} else {
					i++;
				}
			}
			return out;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

}

