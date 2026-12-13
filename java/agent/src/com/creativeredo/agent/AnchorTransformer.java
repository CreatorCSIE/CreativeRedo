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

	private final Anchor anchor;
	private final boolean verbose;
	/** owner -> method name|desc -> 注入种别（INSTALL / HURT / CLICK / RETARGET）。 */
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
				} else if ("RETARGET".equals(kind)) {
					// 替换体已写入 cw——整类作废返回原始字节，绝不动形状不符的现靶。
					AnchorRegistry.log(verbose, "SKIP " + className + "." + mk
							+ ": retarget shape not confirmed (class untouched)");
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
