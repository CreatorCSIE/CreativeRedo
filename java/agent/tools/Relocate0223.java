import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * 构建期改挂工具（不入 agent jar）：0223 盘类编译面栈型桩＝别名包 net/minecraft/a/bx/k
 * （javac type-shadows-package 铁律：接口 net/minecraft/a/b 与包 net/minecraft/a/b 不可
 * 同编译单共存——0130 桩树 a/c/i 无此撞，0223 实物 a/b＋a/b/k 撞）。本工具把已编译
 * CreativeContainer0223*.class 里全部 net/minecraft/a/bx/k 引用改挂回 net/minecraft/a/b/k
 * （承 CrRelocate 先例，只改引用面，类名不动）。
 * 用法：java -cp asm;tools Relocate0223 <out/classes>/com/creativeredo/agent/CreativeContainer0223*.class
 */
public final class Relocate0223 {

	private static final String FROM = "net/minecraft/a/bx/k";
	private static final String TO = "net/minecraft/a/b/k";

	public static void main(String[] args) throws Exception {
		int n = 0;
		for (String path : args) {
			File f = new File(path);
			FileInputStream in = new FileInputStream(f);
			final ClassReader cr;
			try {
				cr = new ClassReader(in);
			} finally {
				in.close(); // Windows 持柄写回必失败——先关流
			}
			ClassWriter cw = new ClassWriter(0);
			cr.accept(new ClassVisitor(Opcodes.ASM9, cw) {
				@Override
				public void visit(int v, int acc, String name, String sig, String superName, String[] ifs) {
					super.visit(v, acc, name, mapText(sig), mapName(superName), mapNames(ifs));
				}

				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String sig, String[] ex) {
					final MethodVisitor out = super.visitMethod(acc, name, mapText(desc), mapText(sig), mapNames(ex));
					return new MethodVisitor(Opcodes.ASM9, out) {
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
						public void visitLocalVariable(String nm, String d, String s,
								org.objectweb.asm.Label a, org.objectweb.asm.Label b, int i) {
							super.visitLocalVariable(nm, mapText(d), mapText(s), a, b, i);
						}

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
				public FieldVisitor visitField(int acc, String name, String desc, String sig, Object val) {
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
			FileOutputStream os = new FileOutputStream(f);
			os.write(cw.toByteArray());
			os.close();
			n++;
		}
		System.out.println("relocate0223: " + n + " class(es) remapped " + FROM + " -> " + TO);
	}

	private static String mapName(String internal) {
		return FROM.equals(internal) ? TO : internal;
	}

	/** 描述符/签名文本位：token＝Lnet/minecraft/a/bx/k; 唯一，串替安全。 */
	private static String mapText(String desc) {
		if (desc == null) {
			return null;
		}
		return desc.replace("L" + FROM + ";", "L" + TO + ";");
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
