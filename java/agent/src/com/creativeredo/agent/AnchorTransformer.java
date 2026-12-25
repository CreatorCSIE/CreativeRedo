package com.creativeredo.agent;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * 首载即改（AGENTS.md 织入 4／案卷 §9.1）：
 * - injectMethods 宿主：目标方法体每个返回指令前插 CreativeRedoHooks.install(mc, version)
 *   （install 幂等；主类构造器尾插时 this 即 mc）。
 * - hurtChain=rebuild 的 EP 件（hurtMethods[0]）：hurt 方法体首插免伤早退。
 * 结构验证＝SHA1 命中＋方法存在＋方法体含 new creativeClass 或 putfield 主类控制器字段
 * 指令链（案卷 §9.5 单命中不注入）。只改方法体，不增删类/方法/字段（AGENTS.md 织入 2）。
 *
 * 工具链决策＝全 ASM（plan.md §5.2 授权；本窗定案）：插入面只有「尾调用/首早退」两种，
 * 且目标 class 版本 ≤50——官方旧件多为 v49 无 StackMapTable，COMPUTE_MAXS 足够保帧；
 * **mod/高仿件例外（5F-0e r07/r08 大踩坑活证）**：v50+ 件（本件 b/s＝v52）StackMapTable
 * 必备且无旧验证器回退（剥帧亦炸），首插改分支织入＝偏移平移必 VerifyError，制式＝该宿主类
 * 换 COMPUTE_FRAMES 重算帧（见 transform() r08 注）。Javassist 的 ClassPool
 * 在 transformer 环境需要完整依赖类路径（主类引用数百类型）不可靠，故不引入。
 */
public final class AnchorTransformer implements ClassFileTransformer {

	private static final String HOOKS = "com/creativeredo/agent/CreativeRedoHooks";
	private static final String PICKER = "com/creativeredo/agent/PickerHooks";
	private static final String SCREENS = "com/creativeredo/agent/ContainerScreens";
	private static final String PLACE = "com/creativeredo/agent/PlaceHooks";
	private static final String FLY = "com/creativeredo/agent/FlyHooks";

	private final Anchor anchor;
	private final boolean verbose;
	/** owner -> method name|desc -> 注入种别（INSTALL / HURT / CLICK / RETARGET / GATE）。 */
	private final Map<String, Map<String, String>> targets = new HashMap<String, Map<String, String>>();
	private final String mcFieldName;
	private final String mcFieldDesc;

	public AnchorTransformer(Anchor anchor, boolean verbose) {
		this.anchor = anchor;
		this.verbose = verbose;
		String mcField = anchor.mainControllerField;
		if (mcField != null) {
			int c = mcField.indexOf(':');
			this.mcFieldName = mcField.substring(0, c);
			this.mcFieldDesc = mcField.substring(c + 1);
		} else {
			// 5F-1 native 段锚无 L1 面（INSTALL 种别不注册，本对字段无读点）。
			this.mcFieldName = null;
			this.mcFieldDesc = null;
		}
		for (Anchor.MethodRef m : anchor.injectMethods) {
			key(m.owner, m.name, m.desc, "INSTALL");
		}
		if ("rebuild".equals(anchor.hurtChain) && !anchor.hurtMethods.isEmpty()) {
			// 只织 EP（hurtMethods[0]）：玩家免伤最小侵入；EL 记表不注（锚表 notes 已录）。
			Anchor.MethodRef ep = anchor.hurtMethods.get(0);
			key(ep.owner, ep.name, ep.desc, "HURT");
		}
		if (anchor.clickMethod != null) {
			Anchor.MethodRef cm = anchor.clickMethod;
			key(cm.owner, cm.name, cm.desc, "CLICK");
		}
		// Phase 2 锚 4（0110 rebuild）：B/I 键现靶法体整体替换（spec §3 条款 4，只改方法体）。
		if (anchor.l2Available && "rebuild".equals(anchor.l2Mode) && anchor.l2RetargetMethod != null) {
			Anchor.MethodRef rm = anchor.l2RetargetMethod;
			key(rm.owner, rm.name, rm.desc, "RETARGET");
		}
		// Phase 3 3A（spec §3 条款 4）：damageItem 法体首插创造态早退＝耐久抑制单点。
		// 5F-1 native 段扩：nativeGate 在位＝早退判定换原生 capabilities 读（须有实体形参槽，
		// 槽缺＝该点不织＝保守作废）。
		if (anchor.wearSuppress && anchor.wearAnchor != null
				&& (anchor.wearNativeCapField == null || entityArgSlot(anchor.wearAnchor.desc) >= 0)) {
			Anchor.MethodRef wa = anchor.wearAnchor;
			key(wa.owner, wa.name, wa.desc, "GATE");
		}
		// 5F-2r（本窗真源勘正，design-phase5 §4 改写）：b1.9-pre5 过滤语义＝World 双方法
		// （无过滤 getClosestPlayer ∥ 新增 func_40473_b 带 `!disableDamage` 过滤），过滤版
		// 仅 EntityMob.findPlayerToAttack 一个调用点（pre5 ChunkProvider L183 走无过滤版＝
		// 单咽喉无条件过滤回植有害：创造玩家 chunk 被周期 drop＝位移冻结，手验活证）。
		// 织入改双点：NEUTRAL＝咽喉圈体 ASTORE 后插「neutralActive() && cap.flag ⇒ continue」
		// 守卫（落点＝回跳 GOTO 前紧邻 IINC 增量块，r02 教训条款不变）；NWRAP＝EntityMob 索敌
		// 宿主法内 deleg（mobCall）调用点 enter/exit 包裹（旗标只在位）。
		// 四键（neutralAnchor/mobAnchor/mobCall＋nativeGate 三键）不齐＝整层不织（保守作废）。
		if (anchor.neutralAnchor != null && anchor.wearNativePlayer != null
				&& anchor.neutralMobAnchor != null && anchor.neutralMobCall != null) {
			Anchor.MethodRef nn = anchor.neutralAnchor;
			key(nn.owner, nn.name, nn.desc, "NEUTRAL");
			Anchor.MethodRef nm = anchor.neutralMobAnchor;
			key(nm.owner, nm.name, nm.desc, "NWRAP");
		}
		// Phase 3 3B（spec §3 条款 3）：runTick 键分支 new GuiInventory→display 指令对
		// 条件替换为 ContainerScreens.open（形状不符整类作废）。
		if (anchor.l3Available && anchor.l3EntryMethod != null) {
			Anchor.MethodRef em = anchor.l3EntryMethod;
			key(em.owner, em.name, em.desc, "ENTRY");
		}
		// 0130（design-0130 §2）：L2 入口换轨＝主类 runTick 背包键分支，ENTRY 种别复用、
		// 宿主=l2EntryMethod、匹件落 L2 字段（entrySwap 定源）；L3 在位优先（无锚双路并存）。
		// r7 批（design-0130c）：mode 扩 "container"（容器形盘＝收口制式，换轨面不变）。
		if (!anchor.l3Available && anchor.l2Available
				&& ("rebuild".equals(anchor.l2Mode) || "container".equals(anchor.l2Mode))
				&& anchor.l2EntryMethod != null) {
			Anchor.MethodRef em = anchor.l2EntryMethod;
			key(em.owner, em.name, em.desc, "ENTRY");
		}
		// 0130 r8 勘正批（design-0130c §6＋本窗 javap 三判翻案）：CSLOT＝GuiContainer 点击态机
		// 首插供给槽仲裁守卫（0130 无光标递增支，+1 语义只能盘类自实现直写 carried）；
		// WHEEL＝runTick 滚轮读点换装 stealWheel（runTick 全局吞轮为热键栏滚动，屏侧轮询不可得）。
		// 5F-0e 勘正批扩形（r06 用户实测「语义 bug 多，看 0130 怎么做的」）：rebuild 初代容器形
		// 同注册——宿主＝b/s.a(III)V（protected final，态机仅 button==0 支且无递增语义），
		// 盘类 creativeClick 全拦截＝影子光标，基类 l:Lb/j; 恒 null 零冲突（carriedField 键在册）。
		if (anchor.l2Available && anchor.l2ClickMethod != null
				&& (anchor.l2CarriedField != null || anchor.l2CarriedInvField != null)
				&& ("container".equals(anchor.l2Mode) || "rebuild".equals(anchor.l2Mode))) {
			Anchor.MethodRef cs = anchor.l2ClickMethod;
			key(cs.owner, cs.name, cs.desc, "CSLOT");
		}
		// b1.6.6 批（design-container-engine §2）：WHEEL 注册与 CSLOT 解耦——beta 代点击走
		// Container 覆写（无 clickMethod 键），吞轮换装仍必备（runTick 全局读轮实证）。
		if (anchor.l2Available && "container".equals(anchor.l2Mode) && anchor.l2WheelCall != null
				&& anchor.l2EntryMethod != null && anchor.l2ScreenField != null) {
			// 5I-3 勘正：wheelHost 在册＝轮读点真宿主（0128/0129＝主类 d.f()V，盲挂 ENTRY
			// 宿主 g/a＝形状必不符⇒整类作废连坐 ENTRY＋FLYTICK，四窗目验案）；缺省回退同宿主。
			Anchor.MethodRef em2 = anchor.l2WheelHost != null ? anchor.l2WheelHost : anchor.l2EntryMethod;
			key(em2.owner, em2.name, em2.desc, "WHEEL");
		}
		// Phase 3 3B 攻击缺陷批（本窗取证）：b1.7.3 原版 Test 语义＝raytrace 不写实体
		// objectMouseOver（px.a(F)V@428 instanceof pj+IFNE）⇒创造无法攻击。TARGET 种别
		// 吞该指令对换发 POP＝解锁实体索敌（b1.8 语义回移；reach-32 门 @103 ifeq 不碰）。
		if (anchor.entityTargetMethod != null) {
			Anchor.MethodRef tm = anchor.entityTargetMethod;
			key(tm.owner, tm.name, tm.desc, "TARGET");
		}
		// 0130 r5 批（用户裁定）：DMG 伤害闸旁路（survivalWorld 单闸管全世界伤害⇒创造打不掉血
		// 系时代形；本织＝受害者非玩家即放行，免伤保留，b1.8 语义回移同皮肤轴裁定族）。
		if (anchor.dmgBypassMethod != null) {
			Anchor.MethodRef dm = anchor.dmgBypassMethod;
			key(dm.owner, dm.name, dm.desc, "DMG");
		}
		// 3C-r07（用户裁定）：0630 基岩门＝原生 gi.X:B gameMode（全 jar 唯一引用在 aw.a(I)V
		// 瞬破支）。r09 改 ARM 织入＝dd 构造器尾插 armPlayer——换世界玩家重建自动再武装，
		// 替代守护线程重试（无 120s 超时窗）。a1.1.2/b1.7.3 无原生 gameMode＝不登 playerCtor。
		// 5Q 勘正：注册条件放宽为纯键驱动（playerCtor 在位即织，不再要求 l3Available）——
		// 早期段 0.0.20a～0.0.23a 无 L3 容器面但 userType≥100 原生豁免闸在位（本窗 javap
		// `getstatic unbreakable+if_acmpne+getfield userType:B+bipush 100+if_icmplt` 实证）；
		// 存量锚 playerCtor 皆随 l3Available 登＝零回归。
		if (anchor.l3PlayerCtor != null) {
			Anchor.MethodRef pc = anchor.l3PlayerCtor;
			key(pc.owner, pc.name, pc.desc, "ARM");
		}
		// 5B（design-phase5 §2，本窗七锚 javap 定形）：PLACE＝放置分派点 INVOKEVIRTUAL
		// （useItem/onItemUse）换发 PlaceHooks save/restore 钩（b1.8 PlayerControllerTest 形回植；
		// 生存态直通＝零回归）。宿主：beta/a1.1.2＝控制器 sendPlaceBlock，0630×2＝主类 clickMouse，
		// indev＝主类 clickMouse 的 Item.onItemUse 位（本窗实物：0130 返 V、0223 返 Z）。
		if (anchor.placeHost != null) {
			Anchor.MethodRef ph = anchor.placeHost;
			key(ph.owner, ph.name, ph.desc, "PLACE");
		}
		// 5C（design-phase5 §3，b1.8 真源 L144-165/L928-937）：FLYTICK＝EntityPlayerSP.onLivingUpdate
		// 三点（updateCall 前基线读／superTick 前翻转＋操控／后落地退飞）；FLYMOVE＝EntityLiving.
		// onLivingUpdate 的 moveEntityWithHeading 调用点前后罩（d9 保存／d9·0.6 重力抵消）。
		// 旗标宿主＝FlyHooks 影子表（旧代无 PlayerCapabilities，织入纪律 2）。
		if (anchor.flySpTick != null) {
			Anchor.MethodRef ft = anchor.flySpTick;
			key(ft.owner, ft.name, ft.desc, "FLYTICK");
		}
		if (anchor.flyMoveHost != null) {
			Anchor.MethodRef fmh = anchor.flyMoveHost;
			key(fmh.owner, fmh.name, fmh.desc, "FLYMOVE");
		}
		// 5C-r02（用户实测勘正）：FLYFACTOR＝moveEntityWithHeading 法体 moveFlying 调用点
		// 系数换发（飞行态 0.02⇒0.05，b1.8 jumpMovementFactor 支进口）。
		if (anchor.flyMoveMethod != null && anchor.flyFactorCall != null) {
			Anchor.MethodRef fmm = anchor.flyMoveMethod;
			key(fmm.owner, fmm.name, fmm.desc, "FLYFACTOR");
		}
		// 5Q PANEL（21a_01 溢出案，用户裁定 2026-12-22）：原生盘面板底自适应——盘 render 法内
		// `sipush floor` 前缀的 fillGradient 调用点 ALOAD_0＋换发 PickerHooks.panelFill（rows 推导，
		// 5P 同制）；hover 等调用点无前缀＝不动。三键（host/fill/height）不齐＝不织。
		if (anchor.l2PanelHost != null && anchor.l2PanelFill != null
				&& anchor.l2PanelRefs != null && anchor.l2PanelRefs.get("height") != null) {
			Anchor.MethodRef pn = anchor.l2PanelHost;
			key(pn.owner, pn.name, pn.desc, "PANEL");
		}
	}

	/** damageItem desc 首对象形参（Entity）槽位：(I L…;)V＝2；无对象形参＝-1（native 不织）。 */
	private static int entityArgSlot(String desc) {
		int slot = 1;
		for (int i = 1; i < desc.length() && desc.charAt(i) != ')'; i++) {
			char ch = desc.charAt(i);
			if (ch == 'L') {
				return slot;
			}
			if (ch == '[') {
				return -1;
			}
			slot += (ch == 'D' || ch == 'J') ? 2 : 1;
		}
		return -1;
	}

	private void key(String owner, String name, String desc, String kind) {
		Map<String, String> m = targets.get(owner);
		if (m == null) {
			m = new HashMap<String, String>();
			targets.put(owner, m);
		}
		String mk = name + desc;
		String cur = m.get(mk);
		// 同宿主多种别（0130：runTick＝ENTRY,WHEEL）逗号复合，visitMethod 链式包装。
		m.put(mk, cur == null ? kind : cur + "," + kind);
	}

	@Override
	public byte[] transform(ClassLoader loader, String className, Class<?> beingRedefined,
			ProtectionDomain protectionDomain, byte[] classfileBuffer) {
		if (className == null) {
			return null;
		}
		Map<String, String> kinds = targets.get(className);
		if (kinds == null) {
			return null;
		}
		try {
			final Set<String> hit = new HashSet<String>();
			final Set<String> shapeOk = new HashSet<String>();
			ClassReader cr = new ClassReader(classfileBuffer);
			// 5F-0e r08 勘正（0124-1 b/s v52 活证）：mod/高仿件可编到 v50+＝StackMapTable 必备、
			// 无旧验证器回退（剥帧/移偏移皆 VerifyError）。凡本类含**改分支织入种别**（首插守卫/
			// 早退支）且 major≥50＝换 COMPUTE_FRAMES 重算帧——getCommonSuperClass 走目标 loader
			// 实解（-cp 单加载器形态可解析；被织类自身＝递归面直落 Object；解不动＝Object 保守），
			// 其余类保持 COMPUTE_MAXS 零行为变（官方件 v≤49 无帧＝闭账锚零回归）。
			int major = ((classfileBuffer[6] & 0xFF) << 8) | (classfileBuffer[7] & 0xFF);
			boolean branchInsert = false;
			for (String kinds0 : targets.get(className).values()) {
				if (kinds0.contains("CSLOT") || kinds0.contains("HURT") || kinds0.contains("GATE")
						|| kinds0.contains("CLICK")) {
					branchInsert = true;
					break;
				}
			}
			final String self = className;
			ClassWriter cw;
			if (major >= 50 && branchInsert) {
				cw = new ClassWriter(cr, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
					@Override
					protected String getCommonSuperClass(String type1, String type2) {
						try {
							if (type1.equals(self) || type2.equals(self)) {
								return "java/lang/Object"; // 被织类自身＝递归加载面，保守 Object
							}
							ClassLoader l = loader != null ? loader
									: AnchorTransformer.class.getClassLoader();
							Class<?> c1 = Class.forName(type1.replace('/', '.'), false, l);
							Class<?> c2 = Class.forName(type2.replace('/', '.'), false, l);
							if (c1.isAssignableFrom(c2)) {
								return type1;
							}
							if (c2.isAssignableFrom(c1)) {
								return type2;
							}
							if (c1.isInterface() || c2.isInterface()) {
								return "java/lang/Object";
							}
							do {
								c1 = c1.getSuperclass();
							} while (!c1.isAssignableFrom(c2));
							return c1.getName().replace('.', '/');
						} catch (Throwable t) {
							return "java/lang/Object";
						}
					}
				};
			} else {
				cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS);
			}
			cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
				@Override
				public MethodVisitor visitMethod(int access, final String name, final String desc,
						String sig, String[] ex) {
					final String mk = name + desc;
					final String kind = kinds.get(mk);
					if (kind == null) {
						return super.visitMethod(access, name, desc, sig, ex);
					}
					MethodVisitor base = super.visitMethod(access, name, desc, sig, ex);
					// 多种别逗号复合（0130 runTick＝ENTRY,WHEEL）：链式包装，后建者居外收原始流。
					MethodVisitor mvv = base;
					for (String t : kind.split(",")) {
						String km = className + "." + t + "." + mk;
						hit.add(km);
						if ("HURT".equals(t)) {
							mvv = hurtGuard(km, mvv);
						} else if ("CLICK".equals(t)) {
							mvv = clickFix(km, mvv);
						} else if ("RETARGET".equals(t)) {
							mvv = retargetBody(km, mvv);
						} else if ("GATE".equals(t)) {
							mvv = wearGuard(km, mvv);
						} else if ("NEUTRAL".equals(t)) {
							mvv = neutralSkip(km, mvv);
						} else if ("NWRAP".equals(t)) {
							mvv = neutralWrap(km, mvv);
						} else if ("ENTRY".equals(t)) {
							mvv = entrySwap(km, mvv);
						} else if ("TARGET".equals(t)) {
							mvv = targetUnlock(km, mvv);
						} else if ("DMG".equals(t)) {
							mvv = dmgBypass(km, mvv);
						} else if ("ARM".equals(t)) {
							mvv = armTail(km, mvv);
						} else if ("CSLOT".equals(t)) {
							mvv = cslotGuard(km, mvv);
						} else if ("WHEEL".equals(t)) {
							mvv = wheelSteal(km, mvv);
						} else if ("PLACE".equals(t)) {
							mvv = placeWrap(km, mvv);
						} else if ("FLYTICK".equals(t)) {
							mvv = flyTickWrap(km, mvv);
						} else if ("FLYMOVE".equals(t)) {
							mvv = flyMoveWrap(km, mvv);
						} else if ("FLYFACTOR".equals(t)) {
							mvv = flyFactorWrap(km, mvv);
						} else if ("PANEL".equals(t)) {
							mvv = panelAdapt(km, mvv);
						} else {
							mvv = installTail(km, mvv);
						}
					}
					return mvv;
				}

				/** rebuild 现靶法体整体替换为单调用 PickerHooks.openPicker(self, version)——
				 *  原指令全部吞掉（只改方法体，AGENTS.md 织入 2）；形状验证＝原体内 new shapeNew 健在。 */
				private MethodVisitor retargetBody(final String mid, MethodVisitor base) {
					base.visitCode();
					base.visitVarInsn(Opcodes.ALOAD, 0);
					base.visitLdcInsn(anchor.version);
					base.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER, "openPicker",
							"(Ljava/lang/Object;Ljava/lang/String;)V", false);
					base.visitInsn(Opcodes.RETURN);
					base.visitMaxs(0, 0);
					base.visitEnd();
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitTypeInsn(int opcode, String type) {
							if (opcode == Opcodes.NEW && anchor.l2ShapeNew.equals(type)) {
								shapeOk.add(mid);
							}
						}
					};
				}

				/** 3A 耐久抑制（spec §3 条款 4）：damageItem 法体首插「creativeActive() ⇒ RETURN」
				 *  （三锚签名均 )V，锚表钉死；只改方法体，AGENTS.md 织入 2）。形状验证＝体内
				 *  PUTFIELD 耐久字段（案卷 §9.5 damageItem 指令形状锚「累加字段＋超限置 null」），
				 *  不符则整类作废——与 RETARGET 同款保守。 */
				private MethodVisitor wearGuard(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
							if (opcode == Opcodes.PUTFIELD && anchor.wearAnchor.owner.equals(owner)
									&& Anchor.fieldName(anchor.wearDamageField).equals(fname)) {
								shapeOk.add(mid);
							}
							super.visitFieldInsn(opcode, owner, fname, fdesc);
						}

						@Override
						public void visitCode() {
							super.visitCode();
							Label pass = new Label();
							if (anchor.wearNativeCapField != null) {
								// 5F-1 native 段（design-phase5 §2）：真源＝12w17a/1.3.1 实物闸形
								// （ri.a(ILjv;)V@51-68＝instanceof EntityPlayer→cap 旗标→跳耗损），
								// 本段旗标＝disableDamage 同族（b1.8 aW:Lnb;→nb.a:Z 取证定版）。
								int slot = entityArgSlot(anchor.wearAnchor.desc);
								String pc = anchor.wearNativePlayer;
								String capDesc = Anchor.fieldDesc(anchor.wearNativeCapField);
								mv.visitVarInsn(Opcodes.ALOAD, slot);
								mv.visitTypeInsn(Opcodes.INSTANCEOF, pc);
								mv.visitJumpInsn(Opcodes.IFEQ, pass);
								// 样窗活证（b1.8 首窗 VerifyError＝空栈 pop）：IFEQ 后栈已空，
								// CHECKCAST 前必须二次 ALOAD（1.3.1 母本 ri.a@51-68 同形）。
								mv.visitVarInsn(Opcodes.ALOAD, slot);
								mv.visitTypeInsn(Opcodes.CHECKCAST, pc);
								mv.visitFieldInsn(Opcodes.GETFIELD, pc,
										Anchor.fieldName(anchor.wearNativeCapField), capDesc);
								mv.visitFieldInsn(Opcodes.GETFIELD,
										capDesc.substring(1, capDesc.length() - 1),
										Anchor.fieldName(anchor.wearNativeCapFlag), "Z");
								mv.visitJumpInsn(Opcodes.IFEQ, pass);
								mv.visitInsn(Opcodes.RETURN);
								mv.visitLabel(pass);
							} else {
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "creativeActive",
										"()Z", false);
								mv.visitJumpInsn(Opcodes.IFEQ, pass);
								mv.visitInsn(Opcodes.RETURN);
								mv.visitLabel(pass);
							}
						}
					};
				}

				/** 5F-2 怪中立（design-phase5 §4，真源＝b1.9-pre5 World.getClosestPlayer(DDDD)
			 *  圈体 `!capabilities.disableDamage` 过滤＝创造玩家对怪索敌不可见；实体版宿主法
			 *  纯委托、调用方全文件自动继承＝单织点）。织＝缓冲法体，`CHECKCAST EP＋ASTORE 槽`
			 *  对后插 `ALOAD 槽/GETFIELD capField/GETFIELD 旗标:Z/IFNE cont`——cont＝圈体回跳
			 *  GOTO（目标标定义先于 CHECKCAST＝条件前置 for 形）前紧邻增量块首条 IINC 位＝
			 *  continue 形（落条件块会跳增＝死循环，r02 活测教训；落 IINC 与原生逐支同效）。
			 *  保守面：对不在／回跳 GOTO 未见／GOTO 前无 IINC＝原样透发不标 shapeOk＝整类作废
			 *  （TARGET 同款）；
			 *  缓冲制式＝JDK8 无 lambda 先例（本仓匿名类制），指令以描述符入表、回放单 switch。 */
			private MethodVisitor neutralSkip(final String mid, final MethodVisitor base) {
				final String ep = anchor.wearNativePlayer;
				final String capName = Anchor.fieldName(anchor.wearNativeCapField);
				final String capDesc = Anchor.fieldDesc(anchor.wearNativeCapField);
				final String flagCls = capDesc.substring(1, capDesc.length() - 1);
				final String flagName = Anchor.fieldName(anchor.wearNativeCapFlag);
				final java.util.List<Object[]> ins = new java.util.ArrayList<Object[]>();
				final java.util.Map<Label, Integer> defs = new java.util.HashMap<Label, Integer>();
				final int[] st = { 0 }; // 0=圈前 1=CHECKCAST 后 2=ASTORE 后缓冲中 3=已织直发
				final int[] castIdx = { -1 };
				final int[] slot = { -1 };
				final int[] insertIdx = { -1 };
				base.visitCode();
				return new MethodVisitor(Opcodes.ASM9) {
					private void rec(Object[] d) {
						if (st[0] < 3) {
							ins.add(d);
						} else {
							replay(d);
						}
					}

					private void replay(Object[] d) {
						switch (((Integer) d[0]).intValue()) {
						case 1:
							base.visitInsn(((Integer) d[1]).intValue());
							break;
						case 2:
							base.visitIntInsn(((Integer) d[1]).intValue(), ((Integer) d[2]).intValue());
							break;
						case 3:
							base.visitVarInsn(((Integer) d[1]).intValue(), ((Integer) d[2]).intValue());
							break;
						case 4:
							base.visitTypeInsn(((Integer) d[1]).intValue(), (String) d[2]);
							break;
						case 5:
							base.visitFieldInsn(((Integer) d[1]).intValue(), (String) d[2],
									(String) d[3], (String) d[4]);
							break;
						case 6:
							base.visitMethodInsn(((Integer) d[1]).intValue(), (String) d[2],
									(String) d[3], (String) d[4], ((Boolean) d[5]).booleanValue());
							break;
						case 7:
							base.visitJumpInsn(((Integer) d[1]).intValue(), (Label) d[2]);
							break;
						case 8:
							base.visitLabel((Label) d[1]);
							break;
						case 9:
							base.visitLdcInsn(d[1]);
							break;
						case 10:
							base.visitIincInsn(((Integer) d[1]).intValue(), ((Integer) d[2]).intValue());
							break;
						case 11:
							base.visitTableSwitchInsn(((Integer) d[1]).intValue(),
									((Integer) d[2]).intValue(), (Label) d[3], (Label[]) d[4]);
							break;
						case 12:
							base.visitLookupSwitchInsn((Label) d[1], (int[]) d[2], (Label[]) d[3]);
							break;
						case 13:
							base.visitMultiANewArrayInsn((String) d[1], ((Integer) d[2]).intValue());
							break;
						case 14:
							base.visitInvokeDynamicInsn((String) d[1], (String) d[2],
									(org.objectweb.asm.Handle) d[3], (Object[]) d[4]);
							break;
						case 15:
							base.visitLineNumber(((Integer) d[1]).intValue(), (Label) d[2]);
							break;
						case 16:
							base.visitTryCatchBlock((Label) d[1], (Label) d[2], (Label) d[3],
									(String) d[4]);
							break;
						default:
							break;
						}
					}

					/** 回放缓冲表 [from,to) 并织守卫（insertIdx＝ASTORE 后位；incIdx＝增量块
					 *  落点位，-1＝GOTO 前无 IINC＝非 javac for 形：透发不标 shapeOk＝整类作废）。
					 *  IFNE 必落增量块（IINC 前）——落条件块跳增＝死循环（b1.8 r02 活测冻结教训）。 */
					private void flush(int to, int incIdx) {
						if (incIdx < 0) {
							for (int i = 0; i < to; i++) {
								replay(ins.get(i));
							}
							ins.clear();
							st[0] = 3;
							return;
						}
						Label cont = new Label();
						Label pass = new Label();
						for (int i = 0; i < insertIdx[0]; i++) {
							replay(ins.get(i));
						}
						// 5F-2r 旗标门：非索敌栈帧（neutralActive＝false）＝不过滤直发圈体
						// （真源＝ChunkProvider 等旧调用方走无过滤版；r03 位移冻结缺陷根修）。
						base.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "neutralActive",
								"()Z", false);
						base.visitJumpInsn(Opcodes.IFEQ, pass);
						base.visitVarInsn(Opcodes.ALOAD, slot[0]);
						base.visitFieldInsn(Opcodes.GETFIELD, ep, capName, capDesc);
						base.visitFieldInsn(Opcodes.GETFIELD, flagCls, flagName, "Z");
						base.visitJumpInsn(Opcodes.IFNE, cont);
						base.visitLabel(pass);
						for (int i = insertIdx[0]; i < to; i++) {
							if (i == incIdx) {
								base.visitLabel(cont);
							}
							replay(ins.get(i));
						}
						ins.clear();
						st[0] = 3;
						shapeOk.add(mid);
					}

					@Override
					public void visitInsn(int op) {
						rec(new Object[] { Integer.valueOf(1), Integer.valueOf(op) });
					}

					@Override
					public void visitIntInsn(int op, int v) {
						rec(new Object[] { Integer.valueOf(2), Integer.valueOf(op), Integer.valueOf(v) });
					}

					@Override
					public void visitVarInsn(int op, int v) {
						if (st[0] == 1 && op == Opcodes.ASTORE) {
							slot[0] = v;
							insertIdx[0] = ins.size() + 1; // ASTORE 自身先入表
							st[0] = 2;
						} else if (op == Opcodes.ASTORE || op == Opcodes.ISTORE || op == Opcodes.LSTORE
								|| op == Opcodes.FSTORE || op == Opcodes.DSTORE
								|| op == Opcodes.RET) {
							st[0] = st[0] == 1 ? 0 : st[0];
						}
						rec(new Object[] { Integer.valueOf(3), Integer.valueOf(op), Integer.valueOf(v) });
					}

					@Override
					public void visitTypeInsn(int op, String type) {
						if (op == Opcodes.CHECKCAST && ep.equals(type)) {
							st[0] = 1;
							castIdx[0] = ins.size();
						}
						rec(new Object[] { Integer.valueOf(4), Integer.valueOf(op), type });
					}

					@Override
					public void visitFieldInsn(int op, String owner, String name, String desc) {
						rec(new Object[] { Integer.valueOf(5), Integer.valueOf(op), owner, name, desc });
					}

					@Override
					public void visitMethodInsn(int op, String owner, String name, String desc,
							boolean itf) {
						rec(new Object[] { Integer.valueOf(6), Integer.valueOf(op), owner, name, desc,
								Boolean.valueOf(itf) });
					}

					@Override
					public void visitJumpInsn(int op, Label label) {
						Integer def = defs.get(label);
						if (st[0] == 2 && op == Opcodes.GOTO && def != null
								&& def.intValue() < castIdx[0]) {
							// 回跳 GOTO＝条件前置 for 形（目标＝条件块）。IFNE 落点须取 GOTO 前紧邻
							// 的增量块首条 IINC（跨 label/lineNumber 记录回溯）；落条件块＝跳增死循环。
							int inc = -1;
							for (int i = ins.size() - 1; i >= insertIdx[0]; i--) {
								Object[] d = ins.get(i);
								int k = ((Integer) d[0]).intValue();
								if (k == 10) {
									inc = i;
								} else if (k != 8 && k != 15) {
									break;
								}
							}
							flush(ins.size(), inc); // 当前 GOTO 尚未入表：[0,size) 回放后补发
							base.visitJumpInsn(Opcodes.GOTO, label);
							return;
						}
						rec(new Object[] { Integer.valueOf(7), Integer.valueOf(op), label });
					}

					@Override
					public void visitLabel(Label label) {
						defs.put(label, Integer.valueOf(ins.size()));
						rec(new Object[] { Integer.valueOf(8), label });
					}

					@Override
					public void visitLdcInsn(Object v) {
						rec(new Object[] { Integer.valueOf(9), v });
					}

					@Override
					public void visitIincInsn(int v, int inc) {
						rec(new Object[] { Integer.valueOf(10), Integer.valueOf(v), Integer.valueOf(inc) });
					}

					@Override
					public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
						rec(new Object[] { Integer.valueOf(11), Integer.valueOf(min), Integer.valueOf(max),
								dflt, labels });
					}

					@Override
					public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
						rec(new Object[] { Integer.valueOf(12), dflt, keys, labels });
					}

					@Override
					public void visitMultiANewArrayInsn(String desc, int dims) {
						rec(new Object[] { Integer.valueOf(13), desc, Integer.valueOf(dims) });
					}

					@Override
					public void visitInvokeDynamicInsn(String name, String desc,
							org.objectweb.asm.Handle bsm, Object... args) {
						rec(new Object[] { Integer.valueOf(14), name, desc, bsm, args });
					}

					@Override
					public void visitLineNumber(int line, Label start) {
						rec(new Object[] { Integer.valueOf(15), Integer.valueOf(line), start });
					}

					@Override
					public void visitTryCatchBlock(Label s, Label e, Label h, String type) {
						rec(new Object[] { Integer.valueOf(16), s, e, h, type });
					}

					@Override
					public void visitMaxs(int maxStack, int maxLocals) {
						if (st[0] < 3) {
							for (int i = 0; i < ins.size(); i++) {
								replay(ins.get(i));
							}
							ins.clear();
						}
						base.visitMaxs(0, 0);
					}

					@Override
					public void visitEnd() {
						base.visitEnd();
					}
				};
			}

			/** 5F-2r NWRAP：EntityMob.findPlayerToAttack 体内 mobCall（getClosestPlayerToEntity
			 *  委托）调用点前后包裹 neutralEnter/neutralExit＝旗标只在索敌栈帧在位（真源＝
			 *  pre5 该点是过滤法唯一调用方）。命中恰一次＝shapeOk；0 次或多于 1 次＝透发
			 *  （圈体守卫永不触发＝中立静默失效，绝无误伤面——与 NEUTRAL 透发同款保守）。 */
			private MethodVisitor neutralWrap(final String mid, MethodVisitor base) {
				return new MethodVisitor(Opcodes.ASM9, base) {
					int hits;

					@Override
					public void visitMethodInsn(int op, String owner, String name, String desc,
							boolean itf) {
						Anchor.MethodRef c = anchor.neutralMobCall;
						if (op == Opcodes.INVOKEVIRTUAL && c != null && c.owner.equals(owner)
								&& c.name.equals(name) && c.desc.equals(desc)) {
							mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "neutralEnter",
									"()V", false);
							mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, name, desc, itf);
							mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "neutralExit",
									"()V", false);
							hits++;
							return;
						}
						super.visitMethodInsn(op, owner, name, desc, itf);
					}

					@Override
					public void visitEnd() {
						if (hits == 1) {
							shapeOk.add(mid);
						}
						super.visitEnd();
					}
				};
			}

			/** TARGET 实体索敌解锁：吞 `INSTANCEOF creativeClass + IFNE` 指令对换发 POP
				 *  （前置 GETFIELD Minecraft.c 的 ob 引用由 POP 消费，栈效同衡）。@103 reach-32
				 *  门系 instanceof pj+IFEQ，模式天然区分不碰。形状＝至少命中一对，否则整类作废。 */
				private MethodVisitor targetUnlock(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						int st; // 1=已吞 instanceof

						private void replay() {
							mv.visitTypeInsn(Opcodes.INSTANCEOF, anchor.creativeClass);
							st = 0;
						}

						@Override
						public void visitTypeInsn(int op, String type) {
							if (st == 1) {
								replay();
							}
							if (op == Opcodes.INSTANCEOF && anchor.creativeClass.equals(type)) {
								st = 1;
								return;
							}
							super.visitTypeInsn(op, type);
						}

						@Override
						public void visitJumpInsn(int op, Label label) {
							if (st == 1) {
								if (op == Opcodes.IFNE) {
									mv.visitInsn(Opcodes.POP);
									shapeOk.add(mid);
									st = 0;
									return;
								}
								replay();
							}
							super.visitJumpInsn(op, label);
						}

						@Override
						public void visitMaxs(int maxStack, int maxLocals) {
							if (st == 1) {
								replay();
							}
							super.visitMaxs(maxStack, maxLocals);
						}
					};
				}

				/** DMG 伤害闸旁路（0130 r5 批，用户裁定）：吞早退形
				 *  `GETFIELD dmgWorldField / GETFIELD dmgGateField / IFNE L_dmg / RETURN` 的 RETURN，
				 *  换发 `ALOAD_0 / ALOAD_0 / GETFIELD worldObj / GETFIELD playerEntity /
				 *  IF_ACMPNE L_dmg / RETURN`——survivalWorld=false 时受害者非玩家放行进伤害段
				 *  （创造可打实体），玩家仍早退（免伤保留）；survivalWorld=true 路径零变化（生存
				 *  行为不动）。栈效同衡（[]→[]）。形状＝四连不符即整类作废（保守同 TARGET）。
				 *  0223 批扩形：attackEntityFrom 返 Z 代（本窗 javap：@7 ifne/@10 iconst_0/@11 ireturn）
				 *  ＝吞 `ICONST_0 / IRETURN` 对换发同判＋`ICONST_0 / IRETURN`（false＝未受击，语义同
				 *  void 形早退）；中间态 st=4 缓冲，非 IRETURN 即回放透发（保守）。 */
				private MethodVisitor dmgBypass(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						int st; // 1=worldObj 已读 2=闸字段已读 3=IFNE 已过（dmg 标签暂存）
						Label dmg;

						@Override
						public void visitFieldInsn(int op, String owner, String fname, String fdesc) {
							if (op == Opcodes.GETFIELD && st == 0
									&& Anchor.fieldName(anchor.dmgWorldField).equals(fname)
									&& Anchor.fieldDesc(anchor.dmgWorldField).equals(fdesc)) {
								st = 1;
							} else if (op == Opcodes.GETFIELD && st == 1
									&& Anchor.fieldName(anchor.dmgGateField).equals(fname)
									&& Anchor.fieldDesc(anchor.dmgGateField).equals(fdesc)) {
								st = 2;
							}
							super.visitFieldInsn(op, owner, fname, fdesc);
						}

						@Override
						public void visitJumpInsn(int op, Label label) {
							if (st == 2 && op == Opcodes.IFNE) {
								dmg = label;
								st = 3;
							} else {
								st = 0;
							}
							super.visitJumpInsn(op, label);
						}

						@Override
						public void visitInsn(int op) {
							if (st == 3 && op == Opcodes.RETURN) {
								emitVictimGate();
								mv.visitInsn(Opcodes.RETURN);
								shapeOk.add(mid);
								st = 0;
								dmg = null;
								return;
							}
							if (st == 3 && op == Opcodes.ICONST_0) {
								st = 4; // 返 Z 代早退对首拍（吞 ICONST_0，待 IRETURN 定夺）
								return;
							}
							if (st == 4) {
								if (op == Opcodes.IRETURN) {
									emitVictimGate();
									mv.visitInsn(Opcodes.ICONST_0);
									mv.visitInsn(Opcodes.IRETURN);
									shapeOk.add(mid);
									st = 0;
									dmg = null;
									return;
								}
								mv.visitInsn(Opcodes.ICONST_0); // 非早退对：回放缓冲拍
								st = 0;
								dmg = null;
							}
							st = 0;
							super.visitInsn(op);
						}

						private void emitVictimGate() {
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitFieldInsn(Opcodes.GETFIELD, className,
									Anchor.fieldName(anchor.dmgWorldField),
									Anchor.fieldDesc(anchor.dmgWorldField));
							mv.visitFieldInsn(Opcodes.GETFIELD, Anchor.refOwner(anchor.dmgPlayerField),
									Anchor.fieldName(Anchor.refField(anchor.dmgPlayerField)),
									Anchor.fieldDesc(Anchor.refField(anchor.dmgPlayerField)));
							mv.visitJumpInsn(Opcodes.IF_ACMPNE, dmg);
						}
					};
				}

				/** 3B/3C 入口改写（spec §3 条款 3；design-3c.md B1 统一序列模型）：捕获键分支指令对
				 *  `NEW gui / DUP / ALOAD 0 / GETFIELD mainClass.F1 [/GETFIELD F2owner.F2
				 *  [/ALOAD 0 /GETFIELD F1 /GETFIELD F2 /GETFIELD F3owner.F3]] /
				 *  INVOKESPECIAL ctor / INVOKEVIRTUAL display`（三代母本＝b1.7.3 ue 单跳、
				 *  0630 ga 双跳、a1.1.2 lo 双跳＋甲袋四指令重放，design-3c.md A5），
				 *  换发 `ALOAD 0 /GETFIELD F1[/GETFIELD F2] →arg1 / [F3 支重放四指令→arg2 |
				 *  ACONST_NULL] / LDC version / INVOKESTATIC ContainerScreens.open(Object,Object,Object,String)V`
				 *  ——栈效同衡（[mc]→[]）。前置 ALOAD 0 已透发＝mc 实参。任何一步不符即回放缓冲透发；
				 *  整法扫完无命中＝shape 未验，调用侧整类作废（RETARGET/GATE 同款保守，只改方法体）。 */
				private MethodVisitor entrySwap(final String mid, MethodVisitor base) {
					// design-0130 §2：匹配件 L3 在位优先、缺则落 L2-rebuild 入口件（0130 换轨），
					// 局部变量一次定源；L2 路无甲袋（hasF3 恒 false）。
					final String gui = anchor.l3EntryGui != null ? anchor.l3EntryGui : anchor.l2EntryGui;
					final String ctorDesc = anchor.l3EntryCtorDesc != null
							? anchor.l3EntryCtorDesc : anchor.l2EntryCtorDesc;
					final String f1Ref = anchor.l3EntryPlayerField != null
							? anchor.l3EntryPlayerField : anchor.l2EntryPlayerField;
					final String invRef = anchor.l3EntryInventoryField != null
							? anchor.l3EntryInventoryField : anchor.l2EntryInventoryField;
					final String dispRef = anchor.l3DisplayMethod != null ? anchor.l3DisplayMethod
							: (anchor.l2DisplayMethod == null ? null
									: anchor.l2DisplayMethod.name + ":" + anchor.l2DisplayMethod.desc);
					final boolean hasF2 = invRef != null;
					// 5M 后 Alpha 代（a1.0.15+）：L2 路 entryStacksField 在册＝九步态机 F3 段
					// （(LI;[LK;)V 双跳＋栈链，同 a1.1.2 甲袋形）；L3 甲袋在位优先，缺则落 L2。
					final String f3Ref = anchor.l3EntryArmorField != null
							? anchor.l3EntryArmorField : anchor.l2EntryStacksField;
					final boolean hasF3 = f3Ref != null;
					// INVOKESPECIAL 期望位＝已吞指令数（b1.7.3=4、0630=5、a1.1.2=9）。
					final int ctorStep = 4 + (hasF2 ? 1 : 0) + (hasF3 ? 4 : 0);
					final String f2Owner = hasF2 ? Anchor.refOwner(invRef) : null;
					final String f2Name = hasF2 ? Anchor.fieldName(Anchor.refField(invRef)) : null;
					final String f2Desc = hasF2 ? Anchor.fieldDesc(Anchor.refField(invRef)) : null;
					final String f3Owner = hasF3 ? Anchor.refOwner(f3Ref) : null;
					final String f3Name = hasF3 ? Anchor.fieldName(Anchor.refField(f3Ref)) : null;
					final String f3Desc = hasF3 ? Anchor.fieldDesc(Anchor.refField(f3Ref)) : null;
					final String f1Name = Anchor.fieldName(f1Ref);
					final String f1Desc = Anchor.fieldDesc(f1Ref);
					return new MethodVisitor(Opcodes.ASM9, base) {
						int st; // 已吞统一序列指令数（0=空闲）

						private void f1() {
							mv.visitFieldInsn(Opcodes.GETFIELD, anchor.mainClass, f1Name, f1Desc);
						}

						private void f2() {
							mv.visitFieldInsn(Opcodes.GETFIELD, f2Owner, f2Name, f2Desc);
						}

						private void replay(int upto) {
							if (upto >= 1) {
								mv.visitTypeInsn(Opcodes.NEW, gui);
							}
							if (upto >= 2) {
								mv.visitInsn(Opcodes.DUP);
							}
							if (upto >= 3) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
							}
							if (upto >= 4) {
								f1();
							}
							if (upto >= 5) {
								f2();
							}
							if (upto >= 6) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
							}
							if (upto >= 7) {
								f1();
							}
							if (upto >= 8) {
								f2();
							}
							if (upto >= 9) {
								mv.visitFieldInsn(Opcodes.GETFIELD, f3Owner, f3Name, f3Desc);
							}
							if (upto > 9) {
								mv.visitMethodInsn(Opcodes.INVOKESPECIAL, gui,
										"<init>", ctorDesc, false);
							}
							st = 0;
						}

						@Override
						public void visitTypeInsn(int op, String type) {
							if (st == 0 && op == Opcodes.NEW && gui.equals(type)) {
								st = 1;
								return;
							}
							if (st != 0) {
								replay(st);
							}
							super.visitTypeInsn(op, type);
						}

						@Override
						public void visitInsn(int op) {
							if (st == 1 && op == Opcodes.DUP) {
								st = 2;
								return;
							}
							if (st == ctorStep && op == Opcodes.ACONST_NULL) {
								// 不可能出现在母本位——防御回放。
								replay(st);
							}
							super.visitInsn(op);
						}

						@Override
						public void visitVarInsn(int op, int var) {
							if ((st == 2 || (hasF3 && st == 5)) && op == Opcodes.ALOAD && var == 0) {
								st = st == 2 ? 3 : 6;
								return;
							}
							if (st != 0) {
								replay(st);
							}
							super.visitVarInsn(op, var);
						}

						@Override
						public void visitFieldInsn(int op, String owner, String fname, String fdesc) {
							if (op == Opcodes.GETFIELD) {
								if (st == 3 && anchor.mainClass.equals(owner)
										&& f1Name.equals(fname) && f1Desc.equals(fdesc)) {
									st = 4;
									return;
								}
								if (hasF2 && st == 4 && f2Owner.equals(owner)
										&& f2Name.equals(fname) && f2Desc.equals(fdesc)) {
									st = 5;
									return;
								}
								if (hasF3 && st == 6 && anchor.mainClass.equals(owner)
										&& f1Name.equals(fname) && f1Desc.equals(fdesc)) {
									st = 7;
									return;
								}
								if (hasF3 && st == 7 && f2Owner.equals(owner)
										&& f2Name.equals(fname) && f2Desc.equals(fdesc)) {
									st = 8;
									return;
								}
								if (hasF3 && st == 8 && f3Owner.equals(owner)
										&& f3Name.equals(fname) && f3Desc.equals(fdesc)) {
									st = 9;
									return;
								}
							}
							if (st != 0) {
								replay(st);
							}
							super.visitFieldInsn(op, owner, fname, fdesc);
						}

						@Override
						public void visitMethodInsn(int op, String owner, String mname, String mdesc, boolean itf) {
							if (st == ctorStep && op == Opcodes.INVOKESPECIAL && gui.equals(owner)
									&& "<init>".equals(mname) && ctorDesc.equals(mdesc)) {
								st = ctorStep + 1;
								return;
							}
							if (st == ctorStep + 1 && op == Opcodes.INVOKEVIRTUAL && anchor.mainClass.equals(owner)
									&& Anchor.methodName(dispRef).equals(mname)
									&& Anchor.methodDesc(dispRef).equals(mdesc)) {
								// 命中：换发 open(mc, arg1[, arg2], version)。前置 ALOAD 0 已透发＝mc 实参。
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								f1();
								if (hasF2) {
									f2();
								}
								if (hasF3) {
									// 甲袋支重放四指令＝arg2（design-3c.md B1）。
									mv.visitVarInsn(Opcodes.ALOAD, 0);
									f1();
									f2();
									mv.visitFieldInsn(Opcodes.GETFIELD, f3Owner, f3Name, f3Desc);
								} else {
									mv.visitInsn(Opcodes.ACONST_NULL);
								}
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, SCREENS, "open",
										"(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;)V", false);
								shapeOk.add(mid);
								st = 0;
								return;
							}
							if (st != 0) {
								replay(st);
							}
							super.visitMethodInsn(op, owner, mname, mdesc, itf);
						}

						@Override
						public void visitMaxs(int maxStack, int maxLocals) {
							if (st != 0) {
								replay(st);
							}
							super.visitMaxs(maxStack, maxLocals);
						}
					};
				}

				/** b1.7.3 时代取证：Test 件 ctor 置 b=true 后主类 func_6473_a 整门短路，
				 *  leftClickCounter 只在松键归零＝进世界 10000 tick 左键全哑。修复＝方法体首插
				 *  「控制器 b=true ⇒ W=0」（只改方法体，AGENTS.md 织入 2）。 */
				private MethodVisitor clickFix(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
							if (opcode == Opcodes.PUTFIELD && anchor.mainClass.equals(owner)
									&& Anchor.fieldName(anchor.leftClickField).equals(fname)) {
								shapeOk.add(mid);
							}
							super.visitFieldInsn(opcode, owner, fname, fdesc);
						}

						@Override
						public void visitCode() {
							super.visitCode();
							Label skip = new Label();
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitFieldInsn(Opcodes.GETFIELD, anchor.mainClass, mcFieldName, mcFieldDesc);
							mv.visitJumpInsn(Opcodes.IFNULL, skip);
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitFieldInsn(Opcodes.GETFIELD, anchor.mainClass, mcFieldName, mcFieldDesc);
							mv.visitFieldInsn(Opcodes.GETFIELD, anchor.controllerBase,
									Anchor.fieldName(anchor.flagField), "Z");
							mv.visitJumpInsn(Opcodes.IFEQ, skip);
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitInsn(Opcodes.ICONST_0);
							mv.visitFieldInsn(Opcodes.PUTFIELD, anchor.mainClass,
									Anchor.fieldName(anchor.leftClickField), "I");
							mv.visitLabel(skip);
						}
					};
				}

				/** 3C-r09 ARM（用户裁定，替代守护线程）：玩家构造器每个 RETURN 前插
				 *  armPlayer(this, version)——X=100 原生基岩豁免随玩家重建自动再武装。
				 *  形状验证＝体内 super <l3PlayerClass>.<init> 健在，不符整类作废。 */
				private MethodVisitor armTail(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitMethodInsn(int opcode, String owner, String name,
								String desc, boolean itf) {
							if (opcode == Opcodes.INVOKESPECIAL
									&& anchor.l3PlayerClass.equals(owner) && "<init>".equals(name)) {
								shapeOk.add(mid);
							}
							super.visitMethodInsn(opcode, owner, name, desc, itf);
						}

						@Override
						public void visitInsn(int opcode) {
							if (opcode == Opcodes.RETURN) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "armPlayer",
										"(Ljava/lang/Object;Ljava/lang/String;)V", false);
							}
							super.visitInsn(opcode);
						}
					};
				}

				/** CSLOT 供给槽点击仲裁（0130 r8）：GuiContainer 点击态机首插
				 *  `if (PickerHooks.containerClick(this, x, y, button)) return;`——非创造盘
				 *  （非 CreativeClickSink）恒 false 零影响；形状验证＝体内 GETFIELD 光标堆字段
				 *  （l:Lnet/minecraft/a/c/i;）健在，不符整类作废（保守同 ENTRY）。
				 *  5F-0e r07/r08 大踩坑勘正（0124-1 mod 件活证）：首插守卫平移原法全部偏移＝
				 *  v50+ 宿主 StackMapTable 帧位失准（VerifyError: Expecting a stackmap frame at
				 *  branch target；本件 b/s＝v52，剥帧亦炸＝无旧验证器回退）。制式＝transform()
				 *  侧版本门控 COMPUTE_FRAMES 重算（见类内 r08 注），本织入体对帧面零触碰。 */
				private MethodVisitor cslotGuard(final String km, MethodVisitor base) {
					// 5M：后 Alpha 代 carried＝carriedInvField（owner|name:desc）＝GETFIELD 按
					// name+desc 匹配（owner 无关），去 owner 后同制。
					final String cf = anchor.l2CarriedField != null ? anchor.l2CarriedField
							: Anchor.bareField(anchor.l2CarriedInvField);
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitCode() {
							super.visitCode();
							Label pass = new Label();
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitVarInsn(Opcodes.ILOAD, 1);
							mv.visitVarInsn(Opcodes.ILOAD, 2);
							mv.visitVarInsn(Opcodes.ILOAD, 3);
							mv.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER, "containerClick",
									"(Ljava/lang/Object;III)Z", false);
							mv.visitJumpInsn(Opcodes.IFEQ, pass);
							mv.visitInsn(Opcodes.RETURN);
							mv.visitLabel(pass);
						}

						@Override
						public void visitFieldInsn(int op, String owner, String fname, String fdesc) {
							if (op == Opcodes.GETFIELD
									&& Anchor.fieldName(cf).equals(fname)
									&& Anchor.fieldDesc(cf).equals(fdesc)) {
								shapeOk.add(km);
							}
							super.visitFieldInsn(op, owner, fname, fdesc);
						}
					};
				}

				/** WHEEL 滚轮转交（0130 r8）：runTick 的 Mouse.getEventDWheel 读点换装
				 *  `stealWheel(this.o, getEventDWheel())`——创造盘在位⇒分页消费＋返 0（热键栏
				 *  不动）；否则原值透传（零影响）。栈效同衡（[]→[int]）。形状＝至少命中一读点，
				 *  不符整类作废（同 ENTRY 保守——与 ENTRY 同宿主，任一不符全类回原始字节）。 */
				private MethodVisitor wheelSteal(final String km, MethodVisitor base) {
					final Anchor.MethodRef wc = anchor.l2WheelCall;
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitMethodInsn(int op, String owner, String mname,
								String mdesc, boolean itf) {
							if (op == Opcodes.INVOKESTATIC && wc.owner.equals(owner)
									&& wc.name.equals(mname) && wc.desc.equals(mdesc)) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								mv.visitFieldInsn(Opcodes.GETFIELD, anchor.mainClass,
										Anchor.fieldName(anchor.l2ScreenField),
										Anchor.fieldDesc(anchor.l2ScreenField));
								super.visitMethodInsn(op, owner, mname, mdesc, itf);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER, "stealWheel",
										"(Ljava/lang/Object;I)I", false);
								shapeOk.add(km);
								return;
							}
							super.visitMethodInsn(op, owner, mname, mdesc, itf);
						}
					};
				}

				/** 5B PLACE 放置不消耗：宿主法体内 placeUse 的 INVOKEVIRTUAL 换发
				 *  `LDC version + INVOKESTATIC PlaceHooks.<shape>`（栈效同衡：原 [receiver+6 参]→
				 *  钩 [Object×3+IIII+String]，返型同）。形状验证＝至少命中一调用点，
				 *  不符整类作废（保守同 ENTRY/WHEEL——宿主若兼 ENTRY/WHEEL 则同批作废回原始字节）。 */
				private MethodVisitor placeWrap(final String km, MethodVisitor base) {
					final Anchor.MethodRef u = anchor.placeUse;
					final boolean vShape = "onItemUseV".equals(anchor.placeShape);
					// 5J 实跑案（0624 VerifyError）：0607+ 代 onItemUse 加显式 EntityPlayer 参
					// （receiver＋3 Object＋IIII）＝Z7 形，钩栈效 4×Object＋IIII＋String 对榫。
					final boolean seven = "onItemUseZ7".equals(anchor.placeShape);
					// 0130 代形＝swing 链补触发需 mc 实例：宿主＝主类泵 a(I)V，ALOAD 0＝this＝mc
					// （本窗勘正；其余形不传）。
					final boolean swing = vShape && anchor.placeSwingMc != null;
					final String hookName = "useItem".equals(anchor.placeShape) ? "useItemNoConsume"
							: seven ? "onItemUseNoConsumeZ7"
							: vShape ? "onItemUseNoConsumeV" : "onItemUseNoConsumeZ";
					final String hookDesc = seven
							? "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;"
									+ "Ljava/lang/Object;IIIILjava/lang/String;)Z"
							: "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;"
									+ "IIIILjava/lang/String;)" + (vShape ? "V" : "Z");
					final String hookDescSwing = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;"
							+ "IIIILjava/lang/Object;Ljava/lang/String;)V";
					// 5J 基岩门（0420-r02 案族）：同宿主 clickMouse 体内 `GETSTATIC B.<bedrock>
					// + IF_ACMPEQ`＝基岩跳过 clickBlock——把 GETSTATIC 换发 ACONST_NULL+NOP×2
					// （等长 3 字节＝偏移/帧零扰动，v49/v50+ 通吃）⇒比较恒假，瞬破含基岩
					// （b1.8 基座语义；生存侧仍由 hardness<0  mining 环路天然不可破＝零越权）。
					// 5K：picker 代无 containerRefs——bOwner 回退取 bedrockField 键值 desc 段（"p:Lowner;"）。
					String bo = anchor.l2ContainerRefs == null ? null
							: (String) anchor.l2ContainerRefs.get("blockClass");
					if (bo == null && anchor.l2BedrockField != null) {
						int cl = anchor.l2BedrockField.indexOf(':');
						int ll = anchor.l2BedrockField.indexOf('L', cl);
						bo = ll < 0 ? null : anchor.l2BedrockField.substring(ll + 1,
								anchor.l2BedrockField.length() - 1);
					}
					final String bOwner = bo;
					final String bName = anchor.l2BedrockField == null ? null
							: anchor.l2BedrockField.substring(0, anchor.l2BedrockField.indexOf(':'));
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitFieldInsn(int op, String owner, String fname, String fdesc) {
							if (op == Opcodes.GETSTATIC && bName != null && owner.equals(bOwner)
									&& fname.equals(bName)) {
								mv.visitInsn(Opcodes.ACONST_NULL);
								mv.visitInsn(Opcodes.NOP);
								mv.visitInsn(Opcodes.NOP);
								shapeOk.add(km);
								return;
							}
							super.visitFieldInsn(op, owner, fname, fdesc);
						}

						@Override
						public void visitMethodInsn(int op, String owner, String mname,
								String mdesc, boolean itf) {
							if (op == Opcodes.INVOKEVIRTUAL && u.owner.equals(owner)
									&& u.name.equals(mname) && u.desc.equals(mdesc)) {
								if (swing) {
									mv.visitVarInsn(Opcodes.ALOAD, 0);
									mv.visitLdcInsn(anchor.version);
									mv.visitMethodInsn(Opcodes.INVOKESTATIC, PLACE, hookName,
											hookDescSwing, false);
								} else {
									mv.visitLdcInsn(anchor.version);
									mv.visitMethodInsn(Opcodes.INVOKESTATIC, PLACE, hookName,
											hookDesc, false);
								}
								shapeOk.add(km);
								return;
							}
							super.visitMethodInsn(op, owner, mname, mdesc, itf);
						}
					};
				}

				/** FLYTICK（5C）：updateCall（INVOKEVIRTUAL updatePlayerMoveState）前插 flyPre＝
				 *  jump 边沿基线读；superTick（INVOKESPECIAL EP.o）前插 flyTick＝双击翻转＋
				 *  ±0.15D 操控、后插 flyPost＝落地退飞（b1.8 L144-165 三点定位）。形状＝双点
				 *  皆命中否则整类作废（visitEnd 收口）。 */
				private MethodVisitor flyTickWrap(final String km, MethodVisitor base) {
					final Anchor.MethodRef up = anchor.flyUpdateCall;
					final Anchor.MethodRef sup = anchor.flySuperTick;
					// 5Q 早期代形（0.0.15a～0.0.23a，案卷 §1.7＋本窗 javap）：物理内联 Player.tick
					// （无 EP/SP 罩层、super.tick 不含移动泵）＝superTick 键缺位 ⇒ 尾缀制式——
					// flyTick 落 updateCall 调用点后（泵已刷 jump 旗标）、flyPost 落法体每个 RETURN 前
					// （重力/阻尼线皆在其前＝endFix 尾写回生效位）。存量锚 superTick 在位＝零行为变。
					return new MethodVisitor(Opcodes.ASM9, base) {
						private boolean hitUp;
						private boolean hitSup;

						@Override
						public void visitCode() {
							super.visitCode();
							// 5R 入口制（0.0.14a 前无 MI 泵面，12a/13a 实证）：updateCall 键缺位
							// ⇒flyTick 单钩落法体首（键态读点＝poll/数组，无泵刷新时序依赖；
							// r02 起摘 flyPre＝同点双读 edge 恒假案）、flyPost 仍落 RETURN
							// （visitInsn sup==null 支）。5Q 形 up 在位＝零行为变。
							if (up == null) {
								// 5R r02 修（12a_03 窗 FAIL 案）：入口制双钩同在法体首＝同点同值，
								// flyPre 写 prevJump 后 flyTick 立即读 cur＝恒等 ⇒ edge 永假＝双击死。
								// 摘 flyPre——poll/数组形无泵时序依赖，边沿靠 flyTick 自身
								// prevJump 跨 tick 持久化（s.prevJump=cur 存量已有）。
								flyHook("flyTick");
								hitUp = true;
							}
						}

						@Override
						public void visitMethodInsn(int op, String owner, String mname,
								String mdesc, boolean itf) {
							boolean isUp = op == Opcodes.INVOKEVIRTUAL && up != null
									&& up.owner.equals(owner) && up.name.equals(mname)
									&& up.desc.equals(mdesc);
							boolean isSup = op == Opcodes.INVOKESPECIAL && sup != null
									&& sup.owner.equals(owner) && sup.name.equals(mname)
									&& sup.desc.equals(mdesc);
							if (isUp) {
								flyHook("flyPre");
								hitUp = true;
							} else if (isSup) {
								flyHook("flyTick");
							}
							super.visitMethodInsn(op, owner, mname, mdesc, itf);
							if (isSup) {
								flyHook("flyPost");
								hitSup = true;
							}
							if (isUp && sup == null) {
								flyHook("flyTick");
							}
						}

						@Override
						public void visitInsn(int opcode) {
							if (sup == null && opcode == Opcodes.RETURN) {
								flyHook("flyPost");
								hitSup = true;
							}
							super.visitInsn(opcode);
						}

						@Override
						public void visitEnd() {
							if (hitUp && hitSup) {
								shapeOk.add(km);
							}
							super.visitEnd();
						}

						private void flyHook(String name) {
							mv.visitVarInsn(Opcodes.ALOAD, 0);
							mv.visitLdcInsn(anchor.version);
							mv.visitMethodInsn(Opcodes.INVOKESTATIC, FLY, name,
									"(Ljava/lang/Object;Ljava/lang/String;)V", false);
						}
					};
				}

				/** FLYMOVE（5C）：moveHost 体内 INVOKEVIRTUAL moveCall 调用点前后插
				 *  flyMovePre/Post（d9 保存／d9·0.6 回写＝b1.8 EntityPlayer L929-933 物理形；
				 *  非飞行接收者＝影子表未中直通，mob 零行为差）。形状＝命中调用点否则作废。 */
				private MethodVisitor flyMoveWrap(final String km, MethodVisitor base) {
					final String mname = Anchor.fieldName(anchor.flyMoveCall);
					final String mdesc = Anchor.fieldDesc(anchor.flyMoveCall);
					final String mowner = anchor.flyMoveHost.owner;
					return new MethodVisitor(Opcodes.ASM9, base) {
						private boolean hit;

						@Override
						public void visitMethodInsn(int op, String owner, String n, String d,
								boolean itf) {
							if (op == Opcodes.INVOKEVIRTUAL && mowner.equals(owner)
									&& mname.equals(n) && mdesc.equals(d)) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, FLY, "flyMovePre",
										"(Ljava/lang/Object;Ljava/lang/String;)V", false);
								super.visitMethodInsn(op, owner, n, d, itf);
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, FLY, "flyMovePost",
										"(Ljava/lang/Object;Ljava/lang/String;)V", false);
								hit = true;
								return;
							}
							super.visitMethodInsn(op, owner, n, d, itf);
						}

						@Override
						public void visitEnd() {
							if (hit) {
								shapeOk.add(km);
							}
							super.visitEnd();
						}
					};
				}

				/** FLYFACTOR（5C-r02）：flyMoveMethod 体内 INVOKEVIRTUAL flyFactorCall
				 *  （moveFlying fff)V）调用点前插换发钩（栈＝[this,f1,f2,factor] 上
				 *  ALOAD 0/LDC/INVOKESTATIC (F;LObject;LString;)F＝pop factor 推回 float，
				 *  栈效同衡）。形状＝至少命中一点否则整类作废（同 FLYMOVE 制式）。 */
				private MethodVisitor flyFactorWrap(final String km, MethodVisitor base) {
					final String fname = Anchor.fieldName(anchor.flyFactorCall);
					final String fdesc = Anchor.fieldDesc(anchor.flyFactorCall);
					// 5C-2（0130 代形）：宿主＝AILiving.onLivingUpdate 但调用 owner＝实体类；
					// receiver＝形参/别名槽（本窗 javap 三点同槽实证）。缺省＝moveMethod.owner/slot0。
					final String fowner = anchor.flyFactorOwner != null
							? anchor.flyFactorOwner : anchor.flyMoveMethod.owner;
					final int fslot = anchor.flyFactorRecvSlot;
					return new MethodVisitor(Opcodes.ASM9, base) {
						private boolean hit;

						@Override
						public void visitMethodInsn(int op, String owner, String n, String d,
								boolean itf) {
							if (op == Opcodes.INVOKEVIRTUAL && fowner.equals(owner)
									&& fname.equals(n) && fdesc.equals(d)) {
								mv.visitVarInsn(Opcodes.ALOAD, fslot);
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, FLY, "flyFactor",
										"(FLjava/lang/Object;Ljava/lang/String;)F", false);
								hit = true;
							}
							super.visitMethodInsn(op, owner, n, d, itf);
						}

						@Override
						public void visitEnd() {
							if (hit) {
								shapeOk.add(km);
							}
							super.visitEnd();
						}
					};
				}

				/** 5Q PANEL：见构造器注——sipush floor 臂标→紧邻 fillGradient 换发（尾追 ALOAD 0）。 */
				private MethodVisitor panelAdapt(final String km, MethodVisitor base) {
					final String fname = anchor.l2PanelFill.name;
					final String fdesc = anchor.l2PanelFill.desc;
					final int floor = Anchor.intRef(anchor.l2PanelRefs, "floor", 180);
					return new MethodVisitor(Opcodes.ASM9, base) {
						private boolean pending;
						private boolean hit;

						@Override
						public void visitIntInsn(int opcode, int operand) {
							if (opcode == Opcodes.SIPUSH && operand == floor) {
								pending = true;
							}
							super.visitIntInsn(opcode, operand);
						}

						@Override
						public void visitMethodInsn(int op, String owner, String n, String d,
								boolean itf) {
							if (op == Opcodes.INVOKESTATIC && fname.equals(n) && fdesc.equals(d)
									&& pending) {
								mv.visitVarInsn(Opcodes.ALOAD, 0);
								super.visitMethodInsn(Opcodes.INVOKESTATIC, PICKER, "panelFill",
										"(IIIIIILjava/lang/Object;)V", false);
								pending = false;
								hit = true;
							} else {
								super.visitMethodInsn(op, owner, n, d, itf);
							}
						}

						@Override
						public void visitEnd() {
							if (hit) {
								shapeOk.add(km);
							}
							super.visitEnd();
						}
					};
				}

				private MethodVisitor installTail(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitTypeInsn(int opcode, String type) {
							if (opcode == Opcodes.NEW && type.equals(anchor.creativeClass)) {
								shapeOk.add(mid);
							}
							super.visitTypeInsn(opcode, type);
						}

						@Override
						public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
							if (opcode == Opcodes.PUTFIELD && mcFieldName != null
									&& anchor.mainClass.equals(owner)
									&& mcFieldName.equals(fname) && mcFieldDesc.equals(fdesc)) {
								shapeOk.add(mid);
							}
							super.visitFieldInsn(opcode, owner, fname, fdesc);
						}

						@Override
						public void visitCode() {
							// 5Q flagOnly（早期段无控制器面）：creativeClass/主类控制器字段双缺＝
							// 形状判据退化为「宿主法在位」（visitMethod 按 name|desc 命中才会到这里）。
							if (anchor.creativeClass == null && mcFieldName == null) {
								shapeOk.add(mid);
							}
							super.visitCode();
						}

						@Override
						public void visitInsn(int opcode) {
							if (opcode == Opcodes.RETURN || opcode == Opcodes.IRETURN
									|| opcode == Opcodes.ARETURN) {
								mv.visitIntInsn(Opcodes.ALOAD, 0);
								mv.visitLdcInsn(anchor.version);
								mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "install",
										"(Ljava/lang/Object;Ljava/lang/String;)V", false);
							}
							super.visitInsn(opcode);
						}
					};
				}

				private MethodVisitor hurtGuard(final String mid, MethodVisitor base) {
					shapeOk.add(mid); // EP hurt 方法存在即形状命中（owner+name+desc 全对表）
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitCode() {
							super.visitCode();
							HurtGuard.insertEarlyReturn(mv);
						}
					};
				}
			}, 0);
			if (hit.isEmpty()) {
				AnchorRegistry.log(verbose, "SKIP " + className + ": target methods absent");
				return null;
			}
			for (String hk : hit) {
				int at = hk.lastIndexOf('.');
				String km = hk;
				String kind = hk.substring(className.length() + 1, at);
				String mk = hk.substring(at + 1);
				if (shapeOk.contains(km)) {
					continue;
				}
				if ("INSTALL".equals(kind)) {
					AnchorRegistry.log(verbose, "SKIP " + className + "." + mk + ": shape not confirmed");
					targets.get(className).remove(mk); // 本会话不再尝试该点
				} else if ("RETARGET".equals(kind) || "GATE".equals(kind) || "ENTRY".equals(kind)
						|| "TARGET".equals(kind) || "CSLOT".equals(kind) || "WHEEL".equals(kind)
						|| "PLACE".equals(kind) || "FLYTICK".equals(kind) || "FLYMOVE".equals(kind)
							|| "FLYFACTOR".equals(kind)) {
					// 改写体已写入 cw——整类作废返回原始字节，绝不动形状不符的现靶/耐久法。
					AnchorRegistry.log(verbose, "SKIP " + className + "." + mk
							+ ": " + kind + " shape not confirmed (class untouched)");
					return null;
				}
			}
			AnchorRegistry.log(verbose, "WROTE " + className + " (" + hit.size() + " method(s))");
			return cw.toByteArray();
		} catch (RuntimeException e) {
			AnchorRegistry.log(verbose, "TRANSFORM FAIL " + className + ": " + e);
			return null;
		}
	}
}
