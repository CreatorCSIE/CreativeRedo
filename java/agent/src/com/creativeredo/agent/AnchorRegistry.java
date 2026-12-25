package com.creativeredo.agent;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 锚表装载＋实物识别（spec §4）：读 jar 内 fingerprints/*.json（index.json 列清单），
 * 对 `java.class.path` 上每枚 jar 算 SHA1，命中登记表即定为 current（锚表纪律：
 * SHA1 精确匹配，单命中不注入的验证在 AnchorTransformer 形状面）。
 */
public final class AnchorRegistry {

	private static final Map<String, Anchor> BY_SHA1 = new LinkedHashMap<String, Anchor>();
	private static final Map<String, Anchor> BY_VERSION = new LinkedHashMap<String, Anchor>();
	private static Anchor current;
	// 调试面制式（发版审计 2026-12-26）：锚表/织入诊断＋异常栈＝verbose 门；
	// FAILED 单行与成功里程碑＝默认显示。
	private static boolean VERBOSE;

	private AnchorRegistry() {
	}

	public static boolean verbose() {
		return VERBOSE;
	}

	public static synchronized void init(boolean verbose) {
		VERBOSE = verbose;
		if (!BY_SHA1.isEmpty()) {
			return;
		}
		List<String> files;
		try {
			String idx = readResource("fingerprints/index.json");
			if (idx == null) {
				log(verbose, "no fingerprints/index.json in agent jar; anchor table empty");
				return;
			}
			files = Anchor.strList(MiniJson.obj(idx).get("files"));
		} catch (RuntimeException e) {
			log(verbose, "index.json load failed: " + e);
			return;
		}
		for (String f : files) {
			try {
				String json = readResource("fingerprints/" + f);
				if (json == null) {
					log(verbose, "missing fingerprint resource: " + f);
					continue;
				}
				Anchor a = new Anchor(MiniJson.obj(json));
				BY_SHA1.put(a.jarSha1, a);
				BY_VERSION.put(a.version, a);
				log(verbose, "anchor loaded: " + a.version + " " + a.strategy + " " + a.jarSha1);
			} catch (RuntimeException e) {
				log(verbose, "fingerprint " + f + " parse failed: " + e);
			}
		}
		matchClasspath(verbose);
	}

	private static void matchClasspath(boolean verbose) {
		String cp = System.getProperty("java.class.path", "");
		for (String entry : cp.split(File.pathSeparator)) {
			File f = new File(entry);
			if (!f.isFile() || !f.getName().toLowerCase().endsWith(".jar")) {
				continue;
			}
			String sha = sha1(f, verbose);
			if (sha == null) {
				continue;
			}
			Anchor a = BY_SHA1.get(sha);
			if (a != null) {
				current = a;
				log(verbose, "MATCH " + a.version + " <- " + f.getAbsolutePath());
				return;
			}
		}
		log(verbose, "no registered jar on classpath (" + BY_SHA1.size() + " anchors); inert");
	}

	public static Anchor current() {
		return current;
	}

	public static Anchor byVersion(String version) {
		return BY_VERSION.get(version);
	}

	static String readResource(String path) {
		InputStream in = AnchorRegistry.class.getClassLoader().getResourceAsStream(path);
		if (in == null) {
			return null;
		}
		try {
			ByteArrayOutputStream bo = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			int n;
			while ((n = in.read(buf)) > 0) {
				bo.write(buf, 0, n);
			}
			return new String(bo.toByteArray(), "UTF-8");
		} catch (IOException e) {
			throw new RuntimeException(e);
		} finally {
			try {
				in.close();
			} catch (IOException ignored) {
			}
		}
	}

	public static String sha1(File f, boolean verbose) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-1");
			FileInputStream in = new FileInputStream(f);
			try {
				byte[] buf = new byte[65536];
				int n;
				while ((n = in.read(buf)) > 0) {
					md.update(buf, 0, n);
				}
			} finally {
				in.close();
			}
			byte[] d = md.digest();
			StringBuilder sb = new StringBuilder();
			for (byte b : d) {
				sb.append(Character.forDigit(b >> 4 & 0xF, 16));
				sb.append(Character.forDigit(b & 0xF, 16));
			}
			return sb.toString().toUpperCase();
		} catch (Exception e) {
			log(verbose, "sha1 failed for " + f + ": " + e);
			return null;
		}
	}

	static void log(boolean verbose, String msg) {
		if (verbose) {
			System.out.println("[CreativeRedo] " + msg);
		}
	}

	/** verbose 门诊断行（钩子层用，免传参）。 */
	public static void log(String msg) {
		if (VERBOSE) {
			System.out.println("[CreativeRedo] " + msg);
		}
	}

	/** 异常栈只在 verbose 下全印；FAILED 单行由调用点默认打。 */
	public static void logStack(Throwable t) {
		if (VERBOSE) {
			t.printStackTrace(System.out);
		}
	}
}
