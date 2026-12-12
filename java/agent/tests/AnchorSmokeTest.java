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
		String[] ids = { "c0.30-c", "in-20091223-1459", "in-20100110",
				"inf-20100630-1340", "inf-20100630-1835", "a1.1.2", "b1.7.3" };
		int[] expect = { 0, 0, 1, 2, 2, 3, 5 };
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
			} else {
				System.out.println("PASS " + a.version + " (" + hits + " point(s))");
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
