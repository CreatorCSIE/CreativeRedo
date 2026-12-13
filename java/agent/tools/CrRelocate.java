import java.io.File;
import java.io.FileOutputStream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * 构建期搬迁工具（不入 agent jar）：Cr* 三件源码系默认包（Java 语言限制：命名包源文件
 * 不可引用默认包类型，而继承游戏 id/dw/lw 必须默认包编译）——但 b1.7.3 jar 系 Mojang
 * 签名件，同 loader 同（默认）包混装未签名类＝SecurityException: signer information
 * mismatch（本窗 LinkCheck 实证）。解法＝ASM 把三件类名改挂 com/creativeredo/agent/
 * （字节码层允许跨包继承默认包 public 类；protected 成员走子类语义可达），自引用名/描述符
 * 同步重写，游戏类引用（id/dw/...）原样保留。
 * 用法：java -cp asm;tools CrRelocate <out/classes>/Cr*.class（就地移目录）。
 */
public final class CrRelocate {

	private static final String PKG = "com/creativeredo/agent/";
	private static final String[] NAMES = { "CrGuiCreative", "CrContainerCreative", "CrInventoryCreative",
			"CrGuiNoContainer", "CrInvNoContainer", "CrGuiAlpha", "CrInvAlpha" };

	public static void main(String[] args) throws Exception {
		for (String path : args) {
			File f = new File(path);
			final String[] cls = { null };
			java.io.FileInputStream in = new java.io.FileInputStream(f);
			final ClassReader cr;
			try {
				cr = new ClassReader(in);
			} finally {
				in.close(); // Windows 持柄 delete 必失败——先关流
			}
			ClassWriter cw = new ClassWriter(0);
			cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
				@Override
				public void visit(int v, int acc, String name, String sig, String superName, String[] ifs) {
					cls[0] = name;
					if (!isSelf(name)) {
						throw new IllegalStateException("not a Cr class: " + name);
					}
					super.visit(v, acc, PKG + name, mapText(sig), mapName(superName), mapNames(ifs));
				}

				@Override
				public org.objectweb.asm.MethodVisitor visitMethod(int acc, String name, String desc,
						String sig, String[] ex) {
					final org.objectweb.asm.MethodVisitor out = super.visitMethod(acc, name,
							mapText(desc), mapText(sig), mapNames(ex));
					return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, out) {
						@Override
						public void visitTypeInsn(int op, String type) {
							super.visitTypeInsn(op, mapName(type));
						}

						@Override
						public void visitFieldInsn(int op, String owner, String n, String d) {
							super.visitFieldInsn(op, mapName(owner), n, mapText(d));
						}

						@Override
						public void visitMethodInsn(int op, String owner, String n, String d, boolean itf) {
							super.visitMethodInsn(op, mapName(owner), n, mapText(d), itf);
						}

						@Override
						public void visitMultiANewArrayInsn(String d, int dims) {
							super.visitMultiANewArrayInsn(mapText(d), dims);
						}

						@Override
						public void visitLdcInsn(Object cst) {
							if (cst instanceof org.objectweb.asm.Type) {
								org.objectweb.asm.Type t = (org.objectweb.asm.Type) cst;
								if (t.getSort() == org.objectweb.asm.Type.OBJECT
										|| t.getSort() == org.objectweb.asm.Type.ARRAY) {
									cst = org.objectweb.asm.Type.getType(mapText(t.getDescriptor()));
								}
							}
							super.visitLdcInsn(cst);
						}

						@Override
						public void visitLocalVariable(String n, String d, String s,
								org.objectweb.asm.Label a, org.objectweb.asm.Label b, int i) {
							super.visitLocalVariable(n, mapText(d), mapText(s), a, b, i);
						}

						// StackMapTable 帧以裸内部名引用自身类——不映射则校验期解析旧名炸
						// （本窗 LinkCheck 实证：NoClassDefFoundError: CrGuiCreative）。
						@Override
						public void visitFrame(int type, int nLocal, Object[] local, int nStack, Object[] stack) {
							super.visitFrame(type, nLocal, mapFrame(local), nStack, mapFrame(stack));
						}

						private Object[] mapFrame(Object[] arr) {
							if (arr == null) {
								return null;
							}
							Object[] o = new Object[arr.length];
							for (int i = 0; i < arr.length; i++) {
								o[i] = arr[i] instanceof String ? mapName((String) arr[i]) : arr[i];
							}
							return o;
						}
					};
				}

				@Override
				public org.objectweb.asm.FieldVisitor visitField(int acc, String name, String desc,
						String sig, Object val) {
					return super.visitField(acc, name, mapText(desc), mapText(sig), val);
				}

				@Override
				public void visitInnerClass(String name, String outer, String in, int acc) {
					super.visitInnerClass(mapName(name), mapName(outer), mapName(in), acc);
				}

				@Override
				public void visitOuterClass(String owner, String name, String desc) {
					super.visitOuterClass(mapName(owner), name, mapText(desc));
				}

			}, 0);
			String mapped = PKG + cls[0];
			f.delete();
			File out = new File(f.getParentFile(), mapped + ".class");
			out.getParentFile().mkdirs();
			FileOutputStream os = new FileOutputStream(out);
			os.write(cw.toByteArray());
			os.close();
			System.out.println("relocated " + cls[0] + " -> " + mapped);
		}
	}

	private static boolean isSelf(String internalName) {
		for (String n : NAMES) {
			if (n.equals(internalName)) {
				return true;
			}
		}
		return false;
	}

	/** 内部名（类引用位）。 */
	private static String mapName(String internal) {
		if (internal == null) {
			return null;
		}
		return isSelf(internal) ? PKG + internal : internal;
	}

	/** 描述符/签名文本位：只出现 LCrXxx; 形态自引用，token 唯一（游戏类均两字母名），串替安全。 */
	private static String mapText(String desc) {
		if (desc == null) {
			return null;
		}
		String s = desc;
		for (String n : NAMES) {
			s = s.replace("L" + n + ";", "L" + PKG + n + ";");
		}
		return s;
	}

	private static String[] mapNames(String[] arr) {
		if (arr == null) {
			return null;
		}
		String[] o = new String[arr.length];
		for (int i = 0; i < arr.length; i++) {
			o[i] = mapName(arr[i]);
		}
		return o;
	}
}
