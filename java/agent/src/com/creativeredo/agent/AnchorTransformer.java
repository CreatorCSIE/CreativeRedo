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
 * 且目标 class 版本 ≤50 无 StackMapTable，COMPUTE_MAXS 足够保帧；Javassist 的 ClassPool
 * 在 transformer 环境需要完整依赖类路径（主类引用数百类型）不可靠，故不引入。
 */
public final class AnchorTransformer implements ClassFileTransformer {

	private static final String HOOKS = "com/creativeredo/agent/CreativeRedoHooks";
	private static final String PICKER = "com/creativeredo/agent/PickerHooks";
	private static final String SCREENS = "com/creativeredo/agent/ContainerScreens";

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
		int c = mcField.indexOf(':');
		this.mcFieldName = mcField.substring(0, c);
		this.mcFieldDesc = mcField.substring(c + 1);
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
		if (anchor.wearSuppress && anchor.wearAnchor != null) {
			Anchor.MethodRef wa = anchor.wearAnchor;
			key(wa.owner, wa.name, wa.desc, "GATE");
		}
		// Phase 3 3B（spec §3 条款 3）：runTick 键分支 new GuiInventory→display 指令对
		// 条件替换为 ContainerScreens.open（形状不符整类作废）。
		if (anchor.l3Available && anchor.l3EntryMethod != null) {
			Anchor.MethodRef em = anchor.l3EntryMethod;
			key(em.owner, em.name, em.desc, "ENTRY");
		}
		// Phase 3 3B 攻击缺陷批（本窗取证）：b1.7.3 原版 Test 语义＝raytrace 不写实体
		// objectMouseOver（px.a(F)V@428 instanceof pj+IFNE）⇒创造无法攻击。TARGET 种别
		// 吞该指令对换发 POP＝解锁实体索敌（b1.8 语义回移；reach-32 门 @103 ifeq 不碰）。
		if (anchor.entityTargetMethod != null) {
			Anchor.MethodRef tm = anchor.entityTargetMethod;
			key(tm.owner, tm.name, tm.desc, "TARGET");
		}
		// 3C-r07（用户裁定）：0630 基岩门＝原生 gi.X:B gameMode（全 jar 唯一引用在 aw.a(I)V
		// 瞬破支）。r09 改 ARM 织入＝dd 构造器尾插 armPlayer——换世界玩家重建自动再武装，
		// 替代守护线程重试（无 120s 超时窗）。a1.1.2/b1.7.3 无原生 gameMode＝不登 playerCtor。
		if (anchor.l3Available && anchor.l3PlayerCtor != null) {
			Anchor.MethodRef pc = anchor.l3PlayerCtor;
			key(pc.owner, pc.name, pc.desc, "ARM");
		}
	}

	private void key(String owner, String name, String desc, String kind) {
		Map<String, String> m = targets.get(owner);
		if (m == null) {
			m = new HashMap<String, String>();
			targets.put(owner, m);
		}
		m.put(name + desc, kind);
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
			ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_MAXS);
			cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
				@Override
				public MethodVisitor visitMethod(int access, final String name, final String desc,
						String sig, String[] ex) {
					final String mk = name + desc;
					final String kind = kinds.get(mk);
					if (kind == null) {
						return super.visitMethod(access, name, desc, sig, ex);
					}
					hit.add(mk);
					final String mid = className + "." + mk;
					MethodVisitor base = super.visitMethod(access, name, desc, sig, ex);
					if ("HURT".equals(kind)) {
						return hurtGuard(mid, base);
					}
					if ("CLICK".equals(kind)) {
						return clickFix(mid, base);
					}
					if ("RETARGET".equals(kind)) {
						return retargetBody(mid, base);
					}
					if ("GATE".equals(kind)) {
						return wearGuard(mid, base);
					}
					if ("ENTRY".equals(kind)) {
						return entrySwap(mid, base);
					}
					if ("TARGET".equals(kind)) {
						return targetUnlock(mid, base);
					}
					if ("ARM".equals(kind)) {
						return armTail(mid, base);
					}
					return installTail(mid, base);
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
							mv.visitMethodInsn(Opcodes.INVOKESTATIC, HOOKS, "creativeActive",
									"()Z", false);
							mv.visitJumpInsn(Opcodes.IFEQ, pass);
							mv.visitInsn(Opcodes.RETURN);
							mv.visitLabel(pass);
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
					final boolean hasF2 = anchor.l3EntryInventoryField != null;
					final boolean hasF3 = anchor.l3EntryArmorField != null;
					// INVOKESPECIAL 期望位＝已吞指令数（b1.7.3=4、0630=5、a1.1.2=9）。
					final int ctorStep = 4 + (hasF2 ? 1 : 0) + (hasF3 ? 4 : 0);
					final String f2Owner = hasF2 ? Anchor.refOwner(anchor.l3EntryInventoryField) : null;
					final String f2Name = hasF2 ? Anchor.fieldName(Anchor.refField(anchor.l3EntryInventoryField)) : null;
					final String f2Desc = hasF2 ? Anchor.fieldDesc(Anchor.refField(anchor.l3EntryInventoryField)) : null;
					final String f3Owner = hasF3 ? Anchor.refOwner(anchor.l3EntryArmorField) : null;
					final String f3Name = hasF3 ? Anchor.fieldName(Anchor.refField(anchor.l3EntryArmorField)) : null;
					final String f3Desc = hasF3 ? Anchor.fieldDesc(Anchor.refField(anchor.l3EntryArmorField)) : null;
					final String f1Name = Anchor.fieldName(anchor.l3EntryPlayerField);
					final String f1Desc = Anchor.fieldDesc(anchor.l3EntryPlayerField);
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
								mv.visitTypeInsn(Opcodes.NEW, anchor.l3EntryGui);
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
								mv.visitMethodInsn(Opcodes.INVOKESPECIAL, anchor.l3EntryGui,
										"<init>", anchor.l3EntryCtorDesc, false);
							}
							st = 0;
						}

						@Override
						public void visitTypeInsn(int op, String type) {
							if (st == 0 && op == Opcodes.NEW && anchor.l3EntryGui.equals(type)) {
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
							if (st == ctorStep && op == Opcodes.INVOKESPECIAL && anchor.l3EntryGui.equals(owner)
									&& "<init>".equals(mname) && anchor.l3EntryCtorDesc.equals(mdesc)) {
								st = ctorStep + 1;
								return;
							}
							if (st == ctorStep + 1 && op == Opcodes.INVOKEVIRTUAL && anchor.mainClass.equals(owner)
									&& Anchor.methodName(anchor.l3DisplayMethod).equals(mname)
									&& Anchor.methodDesc(anchor.l3DisplayMethod).equals(mdesc)) {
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

				private MethodVisitor installTail(final String mid, MethodVisitor base) {
					return new MethodVisitor(Opcodes.ASM9, base) {
						@Override
						public void visitTypeInsn(int opcode, String type) {
							if (opcode == Opcodes.NEW && anchor.creativeClass.equals(type)) {
								shapeOk.add(mid);
							}
							super.visitTypeInsn(opcode, type);
						}

						@Override
						public void visitFieldInsn(int opcode, String owner, String fname, String fdesc) {
							if (opcode == Opcodes.PUTFIELD && anchor.mainClass.equals(owner)
									&& mcFieldName.equals(fname) && mcFieldDesc.equals(fdesc)) {
								shapeOk.add(mid);
							}
							super.visitFieldInsn(opcode, owner, fname, fdesc);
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
			for (String mk : hit) {
				if (shapeOk.contains(className + "." + mk)) {
					continue;
				}
				String kind = kinds.get(mk);
				if ("INSTALL".equals(kind)) {
					AnchorRegistry.log(verbose, "SKIP " + className + "." + mk + ": shape not confirmed");
					targets.get(className).remove(mk); // 本会话不再尝试该点
				} else if ("RETARGET".equals(kind) || "GATE".equals(kind) || "ENTRY".equals(kind)
						|| "TARGET".equals(kind)) {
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
