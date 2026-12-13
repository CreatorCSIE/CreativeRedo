package com.creativeredo.agent;

import java.io.File;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * 无头冒烟（spec §5.3）：对真 jar 逐锚验形状——SHA1 对表、主类/基类/Creative 件在位、
 * injectMethods 存在且方法体含 new creativeClass 或 putfield 主类控制器字段（§9.5 单命中
 * 不注入的形状面）、rebuild 代 EP 件存在。期望命中点数＝实装注入面（0110=1、0630 各=2、
 * a1.1.2=3、b1.7.3=4、锚 1/2=0）。
 * 运行：javac -cp asm;classes 后 java -cp ... AnchorSmokeTest [versionsDir]
 */
public final class AnchorSmokeTest {

	private static int fails;

	public static void main(String[] args) throws Exception {
		String dir = args.length > 0 ? args[0]
				: System.getenv("APPDATA") + File.separator + ".betacraft" + File.separator + "versions";
		String[] ids = { "c0.30-c", "c0.30-s", "in-20091223-1459", "in-20100110",
				"inf-20100630-1340", "inf-20100630-1835", "a1.1.2", "b1.7.3" };
		int[] expect = { 0, 1, 0, 2, 2, 2, 3, 5 };
		for (int k = 0; k < ids.length; k++) {
			String res = AnchorRegistry.readResource("fingerprints/" + ids[k] + ".json");
			if (res == null) {
				fail(ids[k], "fingerprint resource missing");
				continue;
			}
			Anchor a = new Anchor(MiniJson.obj(res));
			File jar = new File(dir, a.version + ".jar");
			if (!jar.isFile()) {
				fail(a.version, "jar missing: " + jar);
				continue;
			}
			String sha = AnchorRegistry.sha1(jar, false);
			if (!a.jarSha1.equals(sha)) {
				fail(a.version, "SHA1 mismatch: " + sha + " != " + a.jarSha1);
				continue;
			}
			int hits;
			try {
				hits = verify(a, jar);
			} catch (RuntimeException e) {
				fail(a.version, "verify threw: " + e);
				continue;
			}
			if (hits != expect[k]) {
				fail(a.version, "inject points=" + hits + " expect=" + expect[k]);
			} else if (!verifyL2(a, jar)) {
				// L2 形状失败已在 verifyL2 内 fail。
			} else {
				System.out.println("PASS " + a.version + " (" + hits + " point(s)"
						+ (a.l2Available ? ", L2 " + a.l2Mode : "") + ")");
			}
		}
		if (fails > 0) {
			System.out.println("SMOKE FAIL: " + fails);
			System.exit(1);
		}
		System.out.println("SMOKE OK: all anchors");
	}

	private static void fail(String v, String msg) {
		fails++;
		System.out.println("FAIL " + v + ": " + msg);
	}

	private static int verify(Anchor a, File jar) throws Exception {
		JarFile jf = new JarFile(jar);
		try {
			// 类在位
			entry(jf, a.mainClass);
			entry(jf, a.controllerBase);
			entry(jf, a.creativeClass);
			int hits = 0;
			String mcField = a.mainControllerField;
			int c = mcField.indexOf(':');
			final String fname = mcField.substring(0, c);
			final String fdesc = mcField.substring(c + 1);
			for (Anchor.MethodRef m : a.injectMethods) {
				if (methodShape(jf, m, a, fname, fdesc)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": " + m.owner + "." + m.name + m.desc);
				}
			}
			if ("rebuild".equals(a.hurtChain) && !a.hurtMethods.isEmpty()) {
				Anchor.MethodRef ep = a.hurtMethods.get(0);
				if (methodExists(jf, ep)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": EP " + ep.owner + "." + ep.name + ep.desc);
				}
			}
			if (a.clickMethod != null) {
				// CLICK 形状：方法存在且体内有 PUTFIELD 主类 leftClickField（b1.7.3 W:I）。
				if (methodShape(jf, a.clickMethod, a, Anchor.fieldName(a.leftClickField), "I")) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": CLICK " + a.clickMethod.owner + "."
							+ a.clickMethod.name + a.clickMethod.desc);
				}
			}
			if (a.l2Available && "rebuild".equals(a.l2Mode) && a.l2RetargetMethod != null) {
				// RETARGET 注入点＝现靶方法存在（形状 new shapeNew 由 verifyL2 把）。
				if (methodExists(jf, a.l2RetargetMethod)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": RETARGET " + a.l2RetargetMethod.owner + "."
							+ a.l2RetargetMethod.name + a.l2RetargetMethod.desc);
				}
			}
			return hits;
		} finally {
			jf.close();
		}
	}

	private static void entry(JarFile jf, String cls) {
		if (jf.getEntry(cls + ".class") == null) {
			throw new RuntimeException("class absent: " + cls);
		}
	}

	/** Phase 2 spec §4 冒烟扩展：L2 形状断言（picker 类在位、现靶体内 new shapeNew、
	 *  supply 静态字段、entry/display 方法存在）。slotWrite 为文档面不验。 */
	private static boolean verifyL2(Anchor a, File jar) throws Exception {
		if (!a.l2Available) {
			return true;
		}
		boolean ok = true;
		JarFile jf = new JarFile(jar);
		try {
			if (a.l2PickerScreen != null && jf.getEntry(a.l2PickerScreen + ".class") == null) {
				fail(a.version, "L2 pickerScreen absent: " + a.l2PickerScreen);
				ok = false;
			}
			if (a.l2PickerBase != null && jf.getEntry(a.l2PickerBase + ".class") == null) {
				fail(a.version, "L2 pickerBase absent: " + a.l2PickerBase);
				ok = false;
			}
			if (a.l2ShapeHost != null && a.l2ShapeNew != null) {
				if (jf.getEntry(a.l2ShapeHost.owner + ".class") == null
						|| !containsNew(jf, a.l2ShapeHost, a.l2ShapeNew)) {
					fail(a.version, "L2 shape: no new " + a.l2ShapeNew + " in "
							+ a.l2ShapeHost.owner + "." + a.l2ShapeHost.name + a.l2ShapeHost.desc);
					ok = false;
				}
			}
			if (a.l2SupplyList != null && !hasField(jf, a.l2SupplyList)) {
				fail(a.version, "L2 supplyList absent: " + a.l2SupplyList);
				ok = false;
			}
			if (a.l2EntryMethod != null && !methodExists(jf, a.l2EntryMethod)) {
				fail(a.version, "L2 entryMethod absent: " + a.l2EntryMethod.owner + "."
						+ a.l2EntryMethod.name + a.l2EntryMethod.desc);
				ok = false;
			}
			if (a.l2DisplayMethod != null && !methodExists(jf, a.l2DisplayMethod)) {
				fail(a.version, "L2 displayMethod absent: " + a.l2DisplayMethod.owner + "."
						+ a.l2DisplayMethod.name + a.l2DisplayMethod.desc);
				ok = false;
			}
		} finally {
			jf.close();
		}
		return ok;
	}

	private static boolean containsNew(JarFile jf, Anchor.MethodRef m, final String type) throws Exception {
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!m.name.equals(name) || !m.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitTypeInsn(int op, String t) {
							if (op == Opcodes.NEW && type.equals(t)) {
								found[0] = true;
							}
						}
					};
				}
			}, 0);
			return found[0];
		} finally {
			in.close();
		}
	}

	/** `owner.name:desc` → 字段在位（owner 为点分 FQN，如 net/minecraft/client/j.a）。 */
	private static boolean hasField(JarFile jf, String ref) throws Exception {
		int colon = ref.indexOf(':');
		String left = ref.substring(0, colon);
		final String desc = ref.substring(colon + 1);
		int dot = left.lastIndexOf('.');
		String owner = left.substring(0, dot);
		final String name = left.substring(dot + 1);
		if (jf.getEntry(owner + ".class") == null) {
			return false;
		}
		InputStream in = jf.getInputStream(jf.getEntry(owner + ".class"));
		try {
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public org.objectweb.asm.FieldVisitor visitField(int acc, String fname, String fdesc,
						String sig, Object val) {
					if (name.equals(fname) && desc.equals(fdesc)) {
						found[0] = true;
					}
					return null;
				}
			}, 0);
			return found[0];
		} finally {
			in.close();
		}
	}

	private static boolean methodExists(JarFile jf, Anchor.MethodRef m) throws Exception {
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (m.name.equals(name) && m.desc.equals(desc)) {
						found[0] = true;
					}
					return null;
				}
			}, 0);
			return found[0];
		} finally {
			in.close();
		}
	}

	private static boolean methodShape(JarFile jf, Anchor.MethodRef m, Anchor a,
			final String fname, final String fdesc) throws Exception {
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final boolean[] ok = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, final String desc, String s, String[] e) {
					if (!m.name.equals(name) || !m.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitTypeInsn(int op, String type) {
							if (op == Opcodes.NEW && a.creativeClass.equals(type)) {
								ok[0] = true;
							}
						}

						@Override
						public void visitFieldInsn(int op, String owner, String f, String d) {
							if (op == Opcodes.PUTFIELD && a.mainClass.equals(owner)
									&& fname.equals(f) && fdesc.equals(d)) {
								ok[0] = true;
							}
						}
					};
				}
			}, 0);
			return ok[0];
		} finally {
			in.close();
		}
	}
}
