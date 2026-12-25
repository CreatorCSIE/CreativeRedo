package com.creativeredo.agent;

import java.io.File;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * 无头冒烟（spec §5.3）：对真 jar 逐锚验形状——SHA1 对表、主类/基类/Creative 件在位、
 * injectMethods 存在且方法体含 new creativeClass 或 putfield 主类控制器字段（§9.5 单命中
 * 不注入的形状面）、rebuild 代 EP 件存在、GATE 耐久单点（Phase 3 3A：damageItem 法在＋
 * 体内 PUTFIELD 耐久字段）。期望命中点数＝实装注入面（锚 1/2=0/1、0110=2、0630 各=3、
 * a1.1.2=4、b1.7.3=6）。
 * 运行：javac -cp asm;classes 后 java -cp ... AnchorSmokeTest [versionsDir]
 */
public final class AnchorSmokeTest {

	private static int fails;

	public static void main(String[] args) throws Exception {
		String dir = args.length > 0 ? args[0]
				: System.getenv("APPDATA") + File.separator + ".betacraft" + File.separator + "versions";
		String[] ids = { "c0.30-c", "c0.30-s", "c0.28_01", "c0.29", "c0.29_01", "c0.29_02", "in-20091223-1459", "in-20100110", "in-20100130",
				"in-20100223", "inf-20100630-1340", "inf-20100630-1835", "a1.1.2", "b1.7.3", "b1.6.6",
				// 5F-0b 盘键组转正批（5G 窗四靶，mod 件＝用户裁定 2026-12-19）＋5F-0c 补腿
				// ＋5F-0d 盘类实装（PickerScreen0122/1231 入 jar＋doOpen l2NewScreen 反射制式
				// ＝三靶盘面 RETARGET 重登）。expect＝INSTALL＋RETARGET＋PLACE＋FLY(2)
				// （1231 放置腿负事实不登＝4）。
				"in-20091231-2255", "in-20100111-2210", "in-20100122", "in-20100124-2119",
				// 5F-1 native 段（b1.8～1.0.0，strategy=L1-native）：只织 wear GATE＝expect 各 1。
				// 补正批＝b1.8-pre1/pre2（version-index L374-377 在册原始行，初版漏列）。
				"b1.8-pre1-091357", "b1.8-pre2-131225",
				"b1.8", "b1.8.1", "b1.9-pre1", "b1.9-pre2", "b1.9-pre3-1402", "b1.9-pre4-1434",
				"b1.9-pre5", "b1.9-pre6", "1.0.0-rc1",
				// 5L 批＝rc2 补段双靶（同日构建，键面与 1656 逐键全等，drafts/5l/ 对账留痕）＝expect 各 1。
				"1.0.0-rc2-1633", "1.0.0-rc2-1649", "1.0.0-rc2-1656", "1.0.0",
				// 5I 批＝Indev container 代扩版 13 靶（anchor_gen v3 group_Q 产线直出，
				// 金标准 0130/0223 全键门在册）。expect＝0223 同构 8
				// （INSTALL＋GATE＋DMG＋ENTRY(L2)＋TARGET＋PLACE＋FLY(2)）。
				"in-20100131-2244", "in-20100201-0025", "in-20100201-2227", "in-20100202",
				"in-20100206-2103", "in-20100207-1101", "in-20100207-1703", "in-20100212-1210",
				"in-20100212-1622", "in-20100213", "in-20100214", "in-20100218-0016", "in-20100219",
				// 5I-3 五法代双靶（0128/0129＝invIface 无减栈法＋合成 ctor 双参＋ENTRY 宿主
				// ＝g/a，group_Q 扩面产线命中）：wear 负（0131 前）＋TARGET 缺位＝DMG 不登
				// （0124-2119 ghost 代同谱制式）＝expect 5（INSTALL＋ENTRY＋PLACE＋FLY×2）。
				"in-20100128-2304", "in-20100129-1452",
				// 5I-2 ghost 代双靶（0124-2310/0125＝0124-2119 同谱拄制式，字母表 javap
				// 全等实证）：expect＝0124-2119 同构 5（INSTALL＋RETARGET＋PLACE＋FLY×2）。
				"in-20100124-2310", "in-20100125",
				// 5J 批＝Infdev 25 原始靶（anchor_gen group_Q 字母无关泛化产线直出，
				// 0130/0223 金门＋早代六靶零 diff）。expect＝8 全同构
				// （INSTALL＋EP＋GATE＋ENTRY(L2)＋TARGET＋PLACE＋FLY×2；endFix 制式无 FLYMOVE）。
				"inf-20100227-1433", "inf-20100313", "inf-20100316", "inf-20100320",
				"inf-20100321", "inf-20100325-1640", "inf-20100327", "inf-20100330-1611",
				"inf-20100413-1953", "inf-20100414", "inf-20100415", "inf-20100420",
				"inf-20100607", "inf-20100608", "inf-20100611", "inf-20100615",
				"inf-20100616-1808", "inf-20100617-1205", "inf-20100617-1531", "inf-20100618",
				"inf-20100624", "inf-20100625-0922", "inf-20100625-1917", "inf-20100627",
				"inf-20100629",
				// 5M 批＝Alpha 段 47 原始靶（anchor_gen group_Q＋5M Alpha 泛化：hooks (F)V 代形／
				// carriedInvField 双面／slotFields 父子合并／slotCanPlace 超类链；0130/0223/0110
				// 金门 FAIL=0＋0420 draft 零 diff 复产在册）。expect 初值＝5J 同构，冒烟实况校正。
				"a1.0.1_01", "a1.0.2_01", "a1.0.2_02", "a1.0.3", "a1.0.4", "a1.0.5-2149",
				"a1.0.5_01", "a1.0.6", "a1.0.6_01", "a1.0.6_03", "a1.0.7", "a1.0.8_01",
				"a1.0.9", "a1.0.10", "a1.0.11", "a1.0.12", "a1.0.13", "a1.0.13_01-1038",
				"a1.0.13_01-1444", "a1.0.14-1603", "a1.0.14-1659", "a1.0.15", "a1.0.16",
				"a1.0.16_01", "a1.0.16_02", "a1.0.17_02", "a1.0.17_03", "a1.0.17_04",
				"a1.1.0-101847", "a1.1.0-131933", "a1.1.1", "a1.1.2_01", "a1.2.0-2057",
				"a1.2.0_01", "a1.2.0_02", "a1.2.1_01", "a1.2.2-1624", "a1.2.2-1938",
				"a1.2.3", "a1.2.3_01-0956", "a1.2.3_01-0958", "a1.2.3_02", "a1.2.3_04",
				"a1.2.3_05", "a1.2.4_01", "a1.2.5", "a1.2.6",
				// 5N 批＝Beta 段 25 原始靶（anchor_gen group_R Beta 形：金标准 b1.6.6 逐键
				// FAIL=0 新门＋老三金门/0420 回归在册；L1 保 CLICK＝b1.6.6 制式，b1.2_02-20110517/
				// b1.3_01-pcg 用户裁定不做）。expect＝INSTALL(2/3)＋HURT＋CLICK＋GATE＋ENTRY＋TARGET
				// ＋PLACE＋FLY(3)（b1.6.6 同构 12；早代双注入点＝11）。
				"b1.0", "b1.0_01", "b1.0.2", "b1.1-1245", "b1.1-1255", "b1.1_01", "b1.1_02",
				"b1.2", "b1.2_01", "b1.2_02", "b1.3-1713", "b1.3-1733", "b1.3-1750", "b1.3_01",
				"b1.4-1507", "b1.4-1634", "b1.4_01", "b1.5", "b1.5_01", "b1.6", "b1.6.1",
				"b1.6.2", "b1.6.3", "b1.6.4", "b1.6.5",
				// 5O 批＝Indev/Infdev/Alpha 缺口 47 靶（1 原始 in-20100104-2258＋46 高仿还原件，
				// 用户裁定 2026-12-21 扩；本批＝静态产线，窗留后续口令）。expect＝实况校正制式。
				"in-20091223-0040", "in-20091231-2033", "in-20091231-2147", "in-20100104-2154",
				"in-20100104-2258", "in-20100106-2158", "in-20100106-2220", "in-20100107-1851",
				"in-20100107-1947", "in-20100107-2010", "in-20100109-1939", "in-20100109-2003",
				"in-20100111-2207", "in-20100112-0826", "in-20100113-2015", "in-20100114",
				"in-20100122-2251", "in-20100128-2200", "in-20100129-1447", "in-20100129-2332",
				"in-20100131-2156", "in-20100131-2229", "in-20100131-2236", "in-20100131-2241",
				"in-20100204-1541", "in-20100204-2027", "in-20100205-1558", "in-20100205-2241",
				"in-20100206-1437", "in-20100206-2034", "in-20100207-1647", "in-20100211-2327",
				"in-20100218-0011", "inf-20100227-1414", "inf-20100325-1545", "inf-20100330-1203",
				"inf-20100616-2210", "a1.0.1", "a1.0.2", "a1.0.5-2133", "a1.0.6_02", "a1.0.8",
				"a1.0.17", "a1.0.17_01", "a1.1.0-101840", "a1.2.1", "a1.2.2-1617",
				// 5Q 批＝早期段 12 原始靶（用户裁定 2026-12-22：0.0.20a～0.0.23a blockScan＋飞行腿、
				// 0.0.15a～0.0.19a 飞行腿；anchor_gen --classic-early 产线直出，案卷 §1.7 四段表
				// 三态自洽门＝A 面 6 枚 L2 native＋B 面 6 枚 L2 负）。expect＝INSTALL＋FLYTICK＋
				// FLYFACTOR 各 3（flagOnly 无控制器面；尾缀制式无 superTick/FLYMOVE）。
				"c0.0.20a_01", "c0.0.20a_02", "c0.0.21a-2008", "c0.0.21a_01", "c0.0.22a_05",
				"c0.0.23a_01", "c0.0.15a-05311904", "c0.0.16a_02-081047", "c0.0.17a",
				"c0.0.18a_02", "c0.0.19a_04", "c0.0.19a_06-0137",
					// 5R＝pre-0.0.15a 段三枚原始件（用户裁定 2026-12-25＝全覆盖）：14a_08 MI 形
					// ＋13a_03 数组键形＋12a_03 poll 自泵形；皆 flagOnly＋FLY×2＝各 3。
					"c0.0.14a_08", "c0.0.13a_03", "c0.0.12a_03-200018",
					// 5S＝Beta 段原始件补洞七靶（用户裁定 2026-12-25；本批入表时漏登冒烟 ids，
					// 2026-12-26 发版前对账补正）。b1.7 系＝group_R 全形（b1.3+ 代 12 同构）；
					// pre 四枚＝L1-native wear GATE＋NEUTRAL＝各 2（5F-2 制式）。
					"b1.7", "b1.7_01", "b1.7.2", "b1.8-pre1-081459", "b1.8-pre2-121559",
					"b1.9-pre3-1350", "b1.9-pre4-1415" };
		// 0223＝5（INSTALL+GATE+DMG+ENTRY(L2)+TARGET；wear 首登容器代）。
		// b1.6.6＝8（INSTALL×3＋HURT＋CLICK＋GATE＋ENTRY(L2)＋TARGET＝b1.7.3 同构，引擎首靶）。
		// 5B 批：七引擎靶各＋1＝PLACE（0130 5、0223 6、0630×2 各 8、a1.1.2 9、b1.7.3/b1.6.6 9）。
		// 5C 批：beta 双靶各＋3＝FLYTICK＋FLYMOVE＋FLYFACTOR（b1.7.3/b1.6.6 12）。
		// 5C-2 批：0630×2/a1.1.2 各＋3（beta 制式全同构）＝11/11/12；Indev 双靶 endFix 制式
		// 无 FLYMOVE＝各＋2（0130 7、0223 8）。
		// 5F-2：前 8 枚（b1.8-pre1～pre4-1434）＋NEUTRAL＝各 2；pre5＋ 原生过滤在位＝不登保持 1。
		// 5H-i：0110 两腿批＝＋PLACE＋FLY(2)＝5（同 0111/0122 制）。
		// 5P：Classic 双锚补 flyRefs（endFix 制式无 FLYMOVE＝FLY×2）；0.30-c 窗 FAIL 案勘正＝
		// directCtor 原生创造靶补 install 侦测钩一枚（isInstance 短路只 mark）⇒expect ＋INSTALL：
		// -c 3、-s 3、c0.28_01 3。
		int[] expect = {
				3, 3, 3, 3, 3, 3, 0, 5, 7, 8, 11, 11, 12, 12, 12, 4,
				5, 5, 5, 2, 2, 2, 2, 2, 2, 2, 2, 1,
				1, 1, 1, 1, 1, 1, 8, 8, 8, 8, 8, 8,
				8, 8, 8, 8, 8, 8, 8, 5, 5, 5, 5, 8,
				8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8,
				8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8, 8,
				9, 9, 9, 9, 9, 10, 10, 10, 10, 10, 10, 10,
				10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10,
				10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10,
				10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10,
				// 5N＝Beta 段 25 靶（expect 见 ids 注：早代 11×10／b1.3+ 12×15）
				11, 11, 11, 11, 11, 11, 11, 11, 11, 11, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12,
				12, 12, 12, 12, 12,
				// 5O＝47 靶实况校正（采集轮 2026-12-21）：早 0.31 L2 零产＝3；picker 代 4~7；
				// 0124 后 container 代 6~9；infdev 高仿＝9；alpha 高仿＝9~11（代际键面漂移实况）。
				3, 7, 7, 7, 7, 4, 4, 4, 4, 4, 5, 5, 7, 7, 7, 7, 6, 6, 6, 5, 9, 9, 9, 9, 6, 5,
				8, 8, 8, 9, 9, 9, 8, 9, 9, 9, 9, 9, 9, 11, 11, 10, 11, 11, 11, 10, 11,
				// 5Q＝早期段 12 靶（flagOnly＋FLY×2＝各 3）。
				3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3,
				// 5R＝pre-0.0.15a 三靶（flagOnly＋FLYTICK＋FLYFACTOR＝各 3）。
				3, 3, 3,
				// 5S＝七靶：b1.7 系 12×3（group_R 全形）＋pre 早构建 2×4（L1-native＋NEUTRAL）。
				12, 12, 12, 2, 2, 2, 2 };
		// CI 子集制式：ANCHOR_SMOKE_ONLY=id1,id2,… 时只验列表内靶（CDN 钉件少，全表 jar 不可得）。
		String only = System.getenv("ANCHOR_SMOKE_ONLY");
		java.util.Set<String> onlySet = null;
		if (only != null && !only.isEmpty()) onlySet = new java.util.HashSet<String>(java.util.Arrays.asList(only.split(",")));
		for (int k = 0; k < ids.length; k++) {
			if (onlySet != null && !onlySet.contains(ids[k])) continue;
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
			} else if (!verifyL3(a, jar)) {
				// L3 形状失败已在 verifyL3 内 fail。
			} else {
				System.out.println("PASS " + a.version + " (" + hits + " point(s)"
						+ (a.l2Available ? ", L2 " + a.l2Mode : "")
						+ (a.l3Available ? ", L3 " + a.l3Gen : "") + ")");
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

	/** owner + "name:desc" → MethodRef（containerRefs 字母面参数化用）。 */
	private static Anchor.MethodRef mref(String owner, String nameDesc) {
		int c = nameDesc.indexOf(':');
		return new Anchor.MethodRef(owner + "|" + nameDesc.substring(0, c) + "|" + nameDesc.substring(c + 1));
	}

	/** "owner|name:desc" 或 "owner|name|desc" → MethodRef（guiTexRect/texGetMethod 三元面）。 */
	private static Anchor.MethodRef refOf(String triple) {
		int p = triple.indexOf('|');
		String rest = triple.substring(p + 1);
		int q = rest.indexOf('|');
		if (q >= 0) {
			rest = rest.substring(0, q) + ":" + rest.substring(q + 1);
		}
		return mref(triple.substring(0, p), rest);
	}

	/** containerClick 等值兼容面：三元 "owner|name:desc" 直解，短形 "name:desc" 挂 owner。 */
	private static Anchor.MethodRef tri(String owner, String nameDesc) {
		return nameDesc.indexOf('|') >= 0 ? refOf(nameDesc) : mref(owner, nameDesc);
	}

	/** "name:desc" → [name, desc]。 */
	private static String[] splitNameDesc(String nameDesc) {
		int c = nameDesc.indexOf(':');
		return new String[] { nameDesc.substring(0, c), nameDesc.substring(c + 1) };
	}

	private static int verify(Anchor a, File jar) throws Exception {
		JarFile jf = new JarFile(jar);
		try {
			// 类在位（5F-1 native 段锚无 L1 面＝mainClass null，跳检只走 GATE 断言；
			// 5Q flagOnly 早期段＝controllerBase/creativeClass 双缺，逐件跳检）。
			if (a.mainClass != null) {
				entry(jf, a.mainClass);
				if (a.controllerBase != null) {
					entry(jf, a.controllerBase);
				}
				if (a.creativeClass != null) {
					entry(jf, a.creativeClass);
				}
			}
			int hits = 0;
			String mcField = a.mainControllerField;
			final String fname;
			final String fdesc;
			if (mcField != null) {
				int c = mcField.indexOf(':');
				fname = mcField.substring(0, c);
				fdesc = mcField.substring(c + 1);
			} else {
				fname = null;
				fdesc = null;
			}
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
			if (a.wearSuppress && a.wearAnchor != null) {
				// GATE 形状（Phase 3 spec §3 条款 4）：damageItem 法在且体内 PUTFIELD 耐久字段；
				// 5F-1 nativeGate 在位＝另验原生读三面（EP 在位＋cap 字段＋旗标 Z 字段）。
				if (methodWearShape(jf, a)
						&& (a.wearNativeCapField == null || nativeGateShape(jf, a))) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": GATE " + a.wearAnchor.owner + "."
							+ a.wearAnchor.name + a.wearAnchor.desc + " /d=" + a.wearDamageField);
				}
			}
			if (a.neutralAnchor != null) {
				// 5F-2r NEUTRAL＋NWRAP 双织点（与 transformer 注册判据同面＝四键齐）：World 咽喉
				// 法在＋圈体形制（CHECKCAST EP→ASTORE→回跳 GOTO 前紧邻 IINC＋List 遍历）＋
				// 玩家表字段在位＋体内无 capField 读＋mob 宿主法在（deleg 恰一次＋seen(LX;)Z＋16.0）。
				if (methodExists(jf, a.neutralAnchor) && containsNeutralLoop(jf, a)
						&& fieldExists(jf, a.neutralAnchor.owner,
								Anchor.fieldName(a.neutralListField), "Ljava/util/List;")
						&& containsMobHost(jf, a)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": NEUTRAL " + a.neutralAnchor.owner + "."
							+ a.neutralAnchor.name + a.neutralAnchor.desc
							+ " /mob=" + (a.neutralMobAnchor == null ? "ABSENT"
									: a.neutralMobAnchor.owner + "." + a.neutralMobAnchor.name));
				}
			}
			if (a.dmgBypassMethod != null) {
				// 0130 r5 批：DMG 伤害闸旁路——宿主法存在＋早退形（getfield gate:Z/ifne/RETURN，
				// 0223 起返 Z 代＝ifne/ICONST_0/IRETURN 对，containsDmgGate 双形并收）。
				if (methodExists(jf, a.dmgBypassMethod) && containsDmgGate(jf, a)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": DMG host/gate " + a.dmgBypassMethod.owner + "."
							+ a.dmgBypassMethod.name + a.dmgBypassMethod.desc);
				}
			}
			if (a.l3Available && a.l3EntryMethod != null) {
				// ENTRY 注入点＝runTick 键分支宿主方法存在（指令对形状由 verifyL3 把）。
				if (methodExists(jf, a.l3EntryMethod)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": ENTRY " + a.l3EntryMethod.owner + "."
							+ a.l3EntryMethod.name + a.l3EntryMethod.desc);
				}
			}
			if (!a.l3Available && a.l2Available
					&& ("rebuild".equals(a.l2Mode) || "container".equals(a.l2Mode))
					&& a.l2EntryMethod != null) {
				// 0130 换轨（design-0130 §2）：ENTRY 注入点＝主类 runTick 法存在（指令对由 verifyL2 把）。
				if (methodExists(jf, a.l2EntryMethod)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": ENTRY(L2) " + a.l2EntryMethod.owner + "."
							+ a.l2EntryMethod.name + a.l2EntryMethod.desc);
				}
			}
			if (a.entityTargetMethod != null) {
				// TARGET 注入点＝raytrace 宿主法在且 instanceof creative+IFNE 门对健在。
				if (methodExists(jf, a.entityTargetMethod) && containsGatePair(jf, a.entityTargetMethod,
						a.creativeClass)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": TARGET " + a.entityTargetMethod.owner + "."
							+ a.entityTargetMethod.name + a.entityTargetMethod.desc + " gate pair");
				}
			}
			// r09 ARM 注入点＝玩家构造器在（X=100 原生基岩豁免自动武装）。
			if (a.l3Available && a.l3PlayerCtor != null) {
				if (methodExists(jf, a.l3PlayerCtor)) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": ARM " + a.l3PlayerCtor.owner + "."
							+ a.l3PlayerCtor.name + a.l3PlayerCtor.desc);
				}
			}
			// r11 控制器换发＝PCC 残件 ctor(owner=主类)V 在（tiny：0630=bt / a1.1.2=il）。
			if (a.l3Available && a.l3ControllerClass != null) {
				if (methodExists(jf, new Anchor.MethodRef(
						a.l3ControllerClass + "|<init>|(L" + a.mainClass + ";)V"))) {
					hits++;
				} else {
					System.out.println("  miss " + a.version + ": PCC ctor " + a.l3ControllerClass);
				}
			}
			// 5B PLACE 注入点＝宿主法在＋体内 INVOKEVIRTUAL placeUse 健在（放置分派点，design-phase5 §2）。
			if (a.placeHost != null) {
				if (jf.getEntry(a.placeHost.owner + ".class") != null
						&& methodExists(jf, a.placeHost)
						&& containsInvoke(jf, a.placeHost, a.placeUse, Opcodes.INVOKEVIRTUAL)) {
					hits++;
					// 5F-0c2：swing 三键在位面（形 B 代动画补触发链，缺件＝钩内静默灭动画）。
					if (a.placeSwingMc != null) {
						String erCls = Anchor.fieldDesc(a.placeSwingMc).substring(1,
								Anchor.fieldDesc(a.placeSwingMc).length() - 1);
						if (!fieldExists(jf, a.placeHost.owner, Anchor.fieldName(a.placeSwingMc),
								Anchor.fieldDesc(a.placeSwingMc))
								|| !fieldExists(jf, erCls, Anchor.fieldName(a.placeSwingIr),
										Anchor.fieldDesc(a.placeSwingIr))
								|| !methodExists(jf, a.placeSwingMethod)) {
							System.out.println("  miss " + a.version + ": PLACE swing chain "
									+ a.placeSwingMc + "/" + a.placeSwingIr + "/" + a.placeSwingMethod);
						}
					}
				} else {
					System.out.println("  miss " + a.version + ": PLACE " + a.placeHost.owner + "."
							+ a.placeHost.name + a.placeHost.desc + " -> " + a.placeUse.owner + "."
							+ a.placeUse.name + a.placeUse.desc);
				}
			}
			// 5C FLY 注入点＝FLYTICK（spTick 体内 updateCall VIRTUAL＋superTick SPECIAL 双点）
			// ＋FLYMOVE（moveHost 体内 moveCall VIRTUAL）＋字段面在位（movementInput/jump/
			// sneak/motY/onGround 按锚 desc，design-phase5 §3——与 transformer 作废判据同面）。
			if (a.flySpTick != null) {
				// 5R 键态异形（pre-14a）：poll＝tick 体内 Keyboard.isKeyDown STATIC 在位＋无字段；
				// 数组＝Player 持 [Z 字段；两形 updateCall/movementInputField 皆缺位。
				boolean r5Poll = a.flyJumpPollKeys != null && !a.flyJumpPollKeys.isEmpty();
				boolean r5Arr = a.flyJumpKeysArray != null && !a.flyJumpKeysArray.isEmpty();
				boolean r5 = r5Poll || r5Arr;
				String inCls = r5 ? null : Anchor.fieldDesc(a.flyInputField).substring(1,
						Anchor.fieldDesc(a.flyInputField).length() - 1);
				// 5C-2 代形：Indev 无 FLYMOVE 罩层（endFix 制式）＝物理字段宿主沿 spTick 超链上溯；
				// sneak 缺件代＝null 跳检；motY desc 读锚（F/D 双面）；factorCall owner 可显式
				// （0130＝EntityLiving 声明但宿主＝AILiving）。
				String physOwner = a.flyMoveHost != null ? a.flyMoveHost.owner : a.flySpTick.owner;
				String facOwner = a.flyFactorOwner != null ? a.flyFactorOwner
						: a.flyMoveMethod.owner;
				boolean jumpOk = r5Poll
						? containsInvoke(jf, a.flySpTick,
								mref("org/lwjgl/input/Keyboard", "isKeyDown:(I)Z"), Opcodes.INVOKESTATIC)
						: (r5Arr && fieldExists(jf, a.flySpTick.owner,
								Anchor.fieldName(a.flyJumpKeysArray), "[Z"))
						|| (!r5 && fieldExists(jf, inCls, Anchor.fieldName(a.flyJumpField), "Z"));
				boolean flyOk = methodExists(jf, a.flySpTick)
						&& (r5 ? a.flyUpdateCall == null
								: containsInvoke(jf, a.flySpTick, a.flyUpdateCall, Opcodes.INVOKEVIRTUAL))
						&& (a.flySuperTick == null || containsInvoke(jf, a.flySpTick,
								a.flySuperTick, Opcodes.INVOKESPECIAL))
						&& (a.flyMoveHost == null || (methodExists(jf, a.flyMoveHost)
								&& containsInvoke(jf, a.flyMoveHost,
										mref(a.flyMoveHost.owner, a.flyMoveCall), Opcodes.INVOKEVIRTUAL)))
						&& (r5 || fieldExists(jf, a.flySpTick.owner, Anchor.fieldName(a.flyInputField),
								Anchor.fieldDesc(a.flyInputField)))
						&& jumpOk
						&& (a.flySneakField == null || a.flySneakField.isEmpty() || r5
								|| fieldExists(jf, inCls, Anchor.fieldName(a.flySneakField), "Z"))
						&& fieldExists(jf, physOwner, Anchor.fieldName(a.flyMotYField),
								Anchor.fieldDesc(a.flyMotYField))
						&& fieldExists(jf, physOwner, Anchor.fieldName(a.flyOnGroundField), "Z")
						&& methodExists(jf, a.flyMoveMethod)
						&& containsInvoke(jf, a.flyMoveMethod,
								mref(facOwner, a.flyFactorCall), Opcodes.INVOKEVIRTUAL);
				if (flyOk) {
					hits += a.flyMoveHost == null ? 2 : 3;
				} else {
					System.out.println("  miss " + a.version + ": FLY " + a.flySpTick.owner + "."
							+ a.flySpTick.name + "/" + a.flyMoveMethod.name + " sites or fields");
				}
			}
			// 5Q ARM 纯键驱动（L3 available=false 但 playerCtor 在位）＝形状在册
			// （法存在；hits 计数不变，真门＝transformer armTail shapeOk＋实跑窗）。
			if (!a.l3Available && a.l3PlayerCtor != null && !methodExists(jf, a.l3PlayerCtor)) {
				System.out.println("  miss " + a.version + ": ARM playerCtor absent");
			}
			// 5Q PANEL 形状在册（法存在；hits 不变，真门＝transformer panelAdapt shapeOk＋窗）。
			if (a.l2PanelHost != null && (!methodExists(jf, a.l2PanelHost)
					|| a.l2PanelFill != null && !methodExists(jf, a.l2PanelFill))) {
				System.out.println("  miss " + a.version + ": PANEL host/fill absent");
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
			// 5Q 早期盘 blockScan（native＋扩列制）：注册表数组键必备且形状对（静态自指数组）。
			if (a.l2BlockScan) {
				if (a.l2TileArray == null || !hasField(jf, a.l2TileArray)) {
					fail(a.version, "L2 tileArray absent: " + a.l2TileArray);
					ok = false;
				}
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
			// 0130 换轨面（design-0130 §4-8）：@633 指令对＋b/j 成员面＋原生盘 ctor＋c/c 无 init。
			if (a.l2EntryGui != null) {
				if (!containsEntrySeq(jf, a.l2EntryMethod, a.l2EntryGui, a.l2EntryCtorDesc,
						a.l2DisplayMethod.name, a.l2DisplayMethod.desc)) {
					fail(a.version, "L2 ENTRY seq absent: new " + a.l2EntryGui + "→display in "
							+ a.l2EntryMethod.owner + "." + a.l2EntryMethod.name);
					ok = false;
				}
				// drawScreen 字母面参数化（0223=a(IIF)V 带 partialTicks，本窗 javap；0130 缺省 a(II)V）。
				String draw = "a:(II)V";
				if (a.l2ContainerRefs != null && a.l2ContainerRefs.get("drawScreen") != null) {
					draw = (String) a.l2ContainerRefs.get("drawScreen");
				}
				// 5J 字母无关：基座 click/key/init 三法不硬编字母＝按 desc 存在断言
				// （与产线 S 层判据同形；Indev 金面字母恰 a＝零回归）。
				Anchor.MethodRef[] jm = {
						mref(a.l2PickerBase, draw),
						new Anchor.MethodRef(a.l2EntryGui + "|<init>|" + a.l2EntryCtorDesc),
				};
				for (Anchor.MethodRef m : jm) {
					if (!methodExists(jf, m)) {
						fail(a.version, "L2 member absent: " + m.owner + "." + m.name + m.desc);
						ok = false;
					}
				}
				String[] baseDescs = { "(III)V", "(CI)V", "(L" + a.mainClass + ";II)V" };
				for (String bd : baseDescs) {
					if (!methodExistsDesc(jf, a.l2PickerBase, bd)) {
						fail(a.version, "L2 member desc absent: " + a.l2PickerBase + bd);
						ok = false;
					}
				}
				if (a.l2EntryInventoryField != null) {
					String inv = Anchor.refField(a.l2EntryInventoryField);
					if (!fieldExists(jf, Anchor.refOwner(a.l2EntryInventoryField),
							Anchor.fieldName(inv), Anchor.fieldDesc(inv))) {
						fail(a.version, "L2 entryInventoryField absent: " + a.l2EntryInventoryField);
						ok = false;
					}
				}
				// 5M 后 Alpha 代（(LI;[LK;)V 双栈参形）：F3 段栈字段存在性。
				if (a.l2EntryStacksField != null) {
					String stk = Anchor.refField(a.l2EntryStacksField);
					if (!fieldExists(jf, Anchor.refOwner(a.l2EntryStacksField),
							Anchor.fieldName(stk), Anchor.fieldDesc(stk))) {
						fail(a.version, "L2 entryStacksField absent: " + a.l2EntryStacksField);
						ok = false;
					}
				}
				if (a.creativeCtor == false && creativeHasInit(jf, a.creativeClass)) {
					fail(a.version, "L1 creativeClass has <init> (剥构造器窗前提破)");
					ok = false;
				}
			}
			// r7 容器批（design-0130c §2）：容器形盘直链成员面校验（GuiContainer 谱五件）。
			if ("container".equals(a.l2Mode)) {
				Map<String, Object> cr = a.l2ContainerRefs;
				if (cr == null) {
					fail(a.version, "L2 containerRefs absent");
					ok = false;
				} else {
					String gc = (String) cr.get("guiContainer");
					String sc = (String) cr.get("slotClass");
					String ii = (String) cr.get("invIface");
					String stk = (String) cr.get("stackClass");
					String blk = (String) cr.get("blockClass");
					String[] cls = { gc, sc, ii, stk, blk };
					for (String cn : cls) {
						if (cn != null && jf.getEntry(cn + ".class") == null) {
							fail(a.version, "L2 container class absent: " + cn);
							ok = false;
						}
					}
					if (methodExists(jf, new Anchor.MethodRef(
							sc + "|<init>|" + (String) cr.get("slotCtorDesc")))) {
						// Slot ctor 直链面命中。
					} else {
						fail(a.version, "L2 slot ctor absent: " + sc + "." + cr.get("slotCtorDesc"));
						ok = false;
					}
					// h 覆写/字段面：背景＋前景钩在位（字母面参数化——0130=d/c，0223=d/e_，
					// 本窗 javap c/a/j 实物：c()＝public final ()Z 异型不撞）。5J 字母无关：
					// 宽高/槽表字段＝guiFields.width/height＋containerSlotsField 锚面直读
					// （Indev 金面 a/i/j＝同值零回归）。
					String bg = (String) cr.get("bgHook");
					String fg = (String) cr.get("fgHook");
					if (bg == null) {
						bg = "d:()V";
					}
					if (fg == null) {
						fg = "c:()V";
					}
					if (!methodExists(jf, mref(gc, bg)) || !methodExists(jf, mref(gc, fg))) {
						fail(a.version, "L2 GuiContainer hooks absent: " + gc + "." + bg + "/" + fg);
						ok = false;
					}
					String contCls = (String) cr.get("containerClass");
					if (contCls == null) {
						// 无包装代（0130/0223/5J Indev-Infdev 谱）：宽高/槽表字段＝锚面直读
						// （guiFields.width/height＋containerSlotsField；金面 a/i/j 同值零回归）。
						Map<String, Object> gwm = (Map<String, Object>) cr.get("guiFields");
						String[] gwf = splitNameDesc((String) gwm.get("width"));
						String[] ghf = splitNameDesc((String) gwm.get("height"));
						String[] gsf = splitNameDesc((String) cr.get("containerSlotsField"));
						if (!fieldExists(jf, gc, gwf[0], "I") || !fieldExists(jf, gc, ghf[0], "I")
								|| !fieldExists(jf, gc, gsf[0], gsf[1])) {
							fail(a.version, "L2 GuiContainer fields absent: " + gc + "." + gwf[0] + "/"
									+ ghf[0] + "/" + gsf[0] + ":" + gsf[1]);
							ok = false;
						}
					} else {
						// beta 容器代（b1.6.6 首靶）＝G 直收容器引用；字母面逐代漂移
						// （b1.0＝a/h/i 对 b1.6.6＝a/i/j 活证）＝guiFields 锚面直读，不硬编码。
						Map<String, Object> gwm2 = (Map<String, Object>) cr.get("guiFields");
						String[] gwf2 = splitNameDesc((String) gwm2.get("width"));
						String[] ghf2 = splitNameDesc((String) gwm2.get("height"));
						String[] gcf2 = splitNameDesc((String) gwm2.get("container"));
						if (!fieldExists(jf, gc, gwf2[0], "I") || !fieldExists(jf, gc, ghf2[0], "I")
								|| !fieldExists(jf, gc, gcf2[0], gcf2[1])) {
							fail(a.version, "L2 GuiContainer fields absent: " + gc + "." + gwf2[0] + "/"
									+ ghf2[0] + "/" + gcf2[0] + ":" + gcf2[1]);
							ok = false;
						}
					}
					// ItemStack 构造直链面＝表驱动对榫引擎消费面（CreativeContainerCore
					// 仅登键才反射）：stackCtorBlock 在登＝(Lblk;I)V 断言；stackCtorId 在登
					// ＝(I)V 断言（b1.6.6 Container 代无 id  ctor＝不登不炸；0128 无单参
					// (Lblk;)V＝picker blockCtor 代专属面，容器代摘除硬断）。
					String scb = (String) cr.get("stackCtorBlock");
					String sci = (String) cr.get("stackCtorId");
					if ((scb != null && !methodExists(jf, new Anchor.MethodRef(
							stk + "|<init>|" + scb)))
							|| (sci != null && !methodExists(jf, new Anchor.MethodRef(
									stk + "|<init>|" + sci)))) {
						fail(a.version, "L2 stack ctors absent per table: " + stk + "." + scb + "/" + sci);
						ok = false;
					}
					if (Boolean.TRUE.equals(cr.get("engine"))) {
						// 引擎靶（design-container-engine §3/§5）：代形二分——
						// Container 代（b1.6.6）＝覆写路（doClick 族＋槽表在 Container＋光标方法面）；
						// 无包装代（0130/0223 切引擎）＝CSLOT 路（槽表在 GuiContainer＋光标字段面＋slotCanPlace）。
						if (contCls != null) {
							if (!methodExists(jf, tri(contCls, (String) cr.get("containerClick")))
									|| !methodExists(jf, tri(contCls, (String) cr.get("containerCanInteract")))
									|| (cr.get("containerDrag") != null && !methodExists(jf,
											tri(contCls, (String) cr.get("containerDrag"))))
									|| !methodExists(jf, tri(contCls, (String) cr.get("containerAddMethod")))) {
								fail(a.version, "L2 engine container methods absent: " + contCls);
								ok = false;
							}
							String[] esf = splitNameDesc((String) cr.get("containerSlotsField"));
							if (!fieldExists(jf, contCls, esf[0], esf[1])) {
								fail(a.version, "L2 engine containerSlots absent: " + contCls + "." + esf[0]);
								ok = false;
							}
							String cg = (String) cr.get("carriedGet");
							String cs = (String) cr.get("carriedSet");
							if (cg == null || cs == null || !methodExists(jf, refOf(cg)) || !methodExists(jf, refOf(cs))) {
								fail(a.version, "L2 engine carried methods absent");
								ok = false;
							}
						} else {
							String[] esf = splitNameDesc((String) cr.get("containerSlotsField"));
							if (!fieldExists(jf, gc, esf[0], esf[1])) {
								fail(a.version, "L2 engine guiSlots absent: " + gc + "." + esf[0] + ":" + esf[1]);
								ok = false;
							}
							if (a.l2ClickMethod == null || !methodExists(jf, a.l2ClickMethod)) {
								fail(a.version, "L2 engine CSLOT host absent");
								ok = false;
							}
							if (a.l2CarriedField != null) {
								if (!fieldExists(jf, gc, Anchor.fieldName(a.l2CarriedField),
										Anchor.fieldDesc(a.l2CarriedField))) {
									fail(a.version, "L2 engine carried field absent: " + gc + "." + a.l2CarriedField);
									ok = false;
								}
							} else if (a.l2CarriedInvField != null) {
								// 5M 后 Alpha 代（a1.0.17+）：carried＝InventoryPlayer 字段面
								// （owner|name:desc）＋playerInventoryField（owner|name|desc）链同锚必备。
								String civ = a.l2CarriedInvField;
								int cp = civ.indexOf('|');
								String[] cn = splitNameDesc(civ.substring(cp + 1));
								String pif = (String) cr.get("playerInventoryField");
								if (cp < 0 || !fieldExists(jf, civ.substring(0, cp), cn[0], cn[1])
										|| pif == null) {
									fail(a.version, "L2 engine carriedInv/pif absent: " + civ + " / " + pif);
									ok = false;
								} else {
									int q1 = pif.indexOf('|');
									int q2 = pif.indexOf('|', q1 + 1);
									if (q2 < 0 || !fieldExists(jf, pif.substring(0, q1),
											pif.substring(q1 + 1, q2), pif.substring(q2 + 1))) {
										fail(a.version, "L2 engine playerInventoryField absent: " + pif);
										ok = false;
									}
								}
							} else {
								fail(a.version, "L2 engine carried keys absent (both)");
								ok = false;
							}
							String[] scp = splitNameDesc((String) cr.get("slotCanPlace"));
							if (!methodExistsChain(jf, sc, scp[0], scp[1])) {
								fail(a.version, "L2 engine slotCanPlace absent: " + sc + "." + cr.get("slotCanPlace"));
								ok = false;
							}
							Map<String, Object> gf = (Map<String, Object>) cr.get("guiFields");
							String[] mcs = splitNameDesc((String) gf.get("mc"));
							if (!fieldExists(jf, gc, mcs[0], mcs[1])) {
								fail(a.version, "L2 engine guiFields.mc absent: " + gc + "." + mcs[0] + ":" + mcs[1]);
								ok = false;
							}
						}
						Map<String, Object> im = (Map<String, Object>) cr.get("invMethods");
						for (Object md : im.values()) {
							if (!methodExists(jf, mref(ii, (String) md))) {
								fail(a.version, "L2 engine invMethod absent: " + md);
								ok = false;
							}
						}
						if (!methodExists(jf, refOf((String) cr.get("guiTexRect")))
								|| !methodExists(jf, refOf((String) cr.get("guiGradient")))
								|| !methodExists(jf, refOf((String) cr.get("guiDrawString")))) {
							fail(a.version, "L2 engine draw-channel methods absent");
							ok = false;
						}
						if (cr.get("texGetMethod") != null) {
							if (!methodExists(jf, refOf((String) cr.get("texGetMethod")))) {
								fail(a.version, "L2 engine texGet absent");
								ok = false;
							}
						} else {
							// 无包装代纹理＝rebuildRefs tmField/tmLoadMethod 通道（0223 r2 制式复用）。
							Map<String, Object> rr = a.l2RebuildRefs;
							String[] tmf = splitNameDesc((String) rr.get("tmField"));
							if (!fieldExists(jf, a.mainClass, tmf[0], tmf[1])
									|| !methodExists(jf, mref(tmf[1].substring(1, tmf[1].length() - 1),
											(String) rr.get("tmLoadMethod")))) {
								fail(a.version, "L2 engine tm-channel absent: " + a.mainClass + "." + tmf[0]);
								ok = false;
							}
						}
						String[] gfs = splitNameDesc((String) cr.get("screenField"));
						if (!fieldExists(jf, a.mainClass, gfs[0], gfs[1]) || a.l2WheelCall == null) {
							fail(a.version, "L2 engine screenField/wheelCall absent");
							ok = false;
						}
						// 5I-3 勘正门（四窗目验案）：WHEEL 织入宿主＝wheelHost 在登否则
						// entryMethod（织入端回退同宿主）——宿主法在＋体内含轮读点，
						// 拦「盲挂无读点宿主⇒整类作废连坐 ENTRY＋FLYTICK」。
						if (!wheelHostOk(jf, a, cr)) {
							fail(a.version, "L2 engine WHEEL host read-point absent");
							ok = false;
						}
						if (!stackFaceOk(jf, cr, stk)) {
							fail(a.version, "L2 engine stack fields absent: " + stk);
							ok = false;
						}
					} else {
					if (a.l2ClickMethod == null || !methodExists(jf, a.l2ClickMethod)) {
						fail(a.version, "L2 CSLOT host absent: " + (a.l2ClickMethod == null
								? "clickMethod ref missing" : a.l2ClickMethod.owner + "."
										+ a.l2ClickMethod.name + a.l2ClickMethod.desc));
						ok = false;
					}
					if (a.l2CarriedField == null
							|| !fieldExists(jf, gc, Anchor.fieldName(a.l2CarriedField),
									Anchor.fieldDesc(a.l2CarriedField))) {
						fail(a.version, "L2 carried field absent: " + gc + "." + a.l2CarriedField);
						ok = false;
					}
					if (a.l2WheelCall == null || a.l2ScreenField == null
							|| !fieldExists(jf, a.mainClass, Anchor.fieldName(a.l2ScreenField),
									Anchor.fieldDesc(a.l2ScreenField))) {
						fail(a.version, "L2 WHEEL refs absent: " + a.mainClass + "." + a.l2ScreenField);
						ok = false;
					}
					if (!wheelHostOk(jf, a, cr)) {
						fail(a.version, "L2 WHEEL host read-point absent");
						ok = false;
					}
					// ItemStack count/id 字段直写面（creativeClick 仲裁体所需；5J 字母无关＝锚面直读）。
					if (!stackFaceOk(jf, cr, stk)) {
						fail(a.version, "L2 stack count/id fields absent: " + stk);
						ok = false;
					}
					}
				}
			}
			// 5F-0b 盘键组全键面（rebuild 形制）。
			if ("rebuild".equals(a.l2Mode) && a.l2RebuildRefs != null) {
				boolean[] okr = { ok };
				verifyPickerRefs(jf, a, okr);
				ok = okr[0];
				// 5H（design-picker-engine §2.2）：pickerRefs 键组在册即断言（薄壳直链面＝
				// 抄锚错面在冒烟门拦截，engine 开合只影响运行期换道不影响形状）。
				if (a.l2PickerRefs != null) {
					boolean[] okp = { ok };
					verifyPickerEngine(jf, a, okp);
					ok = okp[0];
				}
				// 5F-0e 勘正批：rebuild 形制 CSLOT 面（0124-1 初代容器 b/s.a(III)V 首插守卫）——
				// 键在位才断言（其余 rebuild 靶无 clickMethod＝不织零触碰）：宿主法在＋
				// carriedField 在宿主类字段区（守卫形状件 GETFIELD 的静态对榫面）。
				if (a.l2ClickMethod != null) {
					if (!methodExists(jf, a.l2ClickMethod)) {
						fail(a.version, "L2 rebuild CSLOT host absent: " + a.l2ClickMethod.owner + "."
								+ a.l2ClickMethod.name + a.l2ClickMethod.desc);
						ok = false;
					}
					if (a.l2CarriedField == null || !fieldExists(jf, a.l2ClickMethod.owner,
							Anchor.fieldName(a.l2CarriedField), Anchor.fieldDesc(a.l2CarriedField))) {
						fail(a.version, "L2 rebuild CSLOT carried field absent: "
								+ a.l2ClickMethod.owner + "." + a.l2CarriedField);
						ok = false;
					}
				}
				// 5F-0f：rebuild ghostSlot 引擎靶（0124-1）全键面断言——薄壳直链面＝guiContainer 无参
				// ctor／原生 Slot ctor（final 旁门＝直链非继承）／bg-fg 钩／a-i-j 字段／基座 c-d-b-g／
				// slotFields／IInventory 五法表／ItemStack 双 ctor＋a-c 字段／绘制三通道。
				if (a.l2ContainerRefs != null && Boolean.TRUE.equals(a.l2ContainerRefs.get("engine"))) {
					Map<String, Object> cr = a.l2ContainerRefs;
					String gc = (String) cr.get("guiContainer");
					String sc = (String) cr.get("slotClass");
					String ii = (String) cr.get("invIface");
					String stk = (String) cr.get("stackClass");
					String blk = (String) cr.get("blockClass");
					String[] cls = { gc, sc, ii, stk, blk };
					for (String cn : cls) {
						if (cn != null && jf.getEntry(cn + ".class") == null) {
							fail(a.version, "L2 ghost engine class absent: " + cn);
							ok = false;
						}
					}
					if (!methodExists(jf, new Anchor.MethodRef(gc + "|<init>|()V"))
							|| !methodExists(jf, new Anchor.MethodRef(
									sc + "|<init>|" + (String) cr.get("slotCtorDesc")))) {
						fail(a.version, "L2 ghost engine ctors absent: " + gc + "()V/" + sc + "."
								+ cr.get("slotCtorDesc"));
						ok = false;
					}
					if (!methodExists(jf, mref(gc, (String) cr.get("bgHook")))
							|| !methodExists(jf, mref(gc, (String) cr.get("fgHook")))) {
						fail(a.version, "L2 ghost engine hooks absent: " + gc + "." + cr.get("bgHook")
								+ "/" + cr.get("fgHook"));
						ok = false;
					}
					if (!fieldExists(jf, gc, "a", "I") || !fieldExists(jf, gc, "i", "I")
							|| !fieldExists(jf, gc, "j", "Ljava/util/List;")) {
						fail(a.version, "L2 ghost engine gui a/i/j absent: " + gc);
						ok = false;
					}
					Map<String, Object> gf = (Map<String, Object>) cr.get("guiFields");
					String[] mcs = splitNameDesc((String) gf.get("mc"));
					String[] swf = splitNameDesc((String) gf.get("screenW"));
					String[] shf = splitNameDesc((String) gf.get("screenH"));
					String[] fft = splitNameDesc((String) gf.get("font"));
					String pb = a.l2PickerBase; // screenW/H/mc/font 声明面＝基座 b/i（field() 沿链可及）
					if (!fieldExists(jf, pb, mcs[0], mcs[1]) || !fieldExists(jf, pb, swf[0], swf[1])
							|| !fieldExists(jf, pb, shf[0], shf[1]) || !fieldExists(jf, pb, fft[0], fft[1])) {
						fail(a.version, "L2 ghost engine base fields absent: " + pb);
						ok = false;
					}
					Map<String, Object> sf = (Map<String, Object>) cr.get("slotFields");
					for (Object fd : sf.values()) {
						String[] fs = splitNameDesc((String) fd);
						if (!fieldExists(jf, sc, fs[0], fs[1])) {
							fail(a.version, "L2 ghost engine slot field absent: " + sc + "." + fs[0]);
							ok = false;
						}
					}
					Map<String, Object> im = (Map<String, Object>) cr.get("invMethods");
					for (Object md : im.values()) {
						if (!methodExists(jf, mref(ii, (String) md))) {
							fail(a.version, "L2 ghost engine invMethod absent: " + ii + "." + md);
							ok = false;
						}
					}
					if (!methodExists(jf, new Anchor.MethodRef(stk + "|<init>|(I)V"))
							|| !methodExists(jf, new Anchor.MethodRef(stk + "|<init>|(L" + blk + ";I)V"))
							|| !fieldExists(jf, stk, "a", "I") || !fieldExists(jf, stk, "c", "I")) {
						fail(a.version, "L2 ghost engine stack face absent: " + stk);
						ok = false;
					}
					if (!methodExists(jf, refOf((String) cr.get("guiTexRect")))
							|| !methodExists(jf, refOf((String) cr.get("guiGradient")))
							|| !methodExists(jf, refOf((String) cr.get("guiDrawString")))) {
						fail(a.version, "L2 ghost engine draw channels absent");
						ok = false;
					}
				}
			}
		} finally {
			jf.close();
		}
		return ok;
	}

	/** 5F-0b：rebuild 形制盘键组全键断言（库存链/图标链/纹理通道/光照/基座成员面）——
	 *  由 verifyL2 末尾调用，失败自记 fail。 */
	private static void verifyPickerRefs(JarFile jf, Anchor a, boolean[] ok) throws Exception {
		Map<String, Object> rr = a.l2RebuildRefs;
		String[] wf = splitNameDesc((String) rr.get("worldField"));
		if (!fieldExists(jf, a.mainClass, wf[0], wf[1])) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 worldField absent: " + a.mainClass + "." + wf[0]);
		}
		String wCls = wf[1].substring(1, wf[1].length() - 1);
		String[] pf = splitNameDesc((String) rr.get("playerField"));
		if (!fieldExists(jf, wCls, pf[0], pf[1])) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 playerField absent: " + wCls + "." + pf[0]);
		}
		String pCls = (String) rr.get("playerClass");
		String[] invf = splitNameDesc((String) rr.get("inventoryField"));
		if (pCls == null || !fieldExists(jf, pCls, invf[0], invf[1])) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 inventoryField absent: " + pCls + "." + invf[0]);
		}
		String invCls = (String) rr.get("inventoryClass");
		String[] saf = splitNameDesc((String) rr.get("stackArrayField"));
		String[] sef = splitNameDesc((String) rr.get("selectedField"));
		if (invCls == null || !fieldExists(jf, invCls, saf[0], saf[1])
				|| !fieldExists(jf, invCls, sef[0], sef[1])) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 inventory fields absent: " + invCls);
		}
		String stk = (String) rr.get("stackClass");
		if (stk == null || jf.getEntry(stk + ".class") == null
				|| !methodExists(jf, new Anchor.MethodRef(
						stk + "|<init>|" + (String) rr.get("stackCtorDesc")))) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 stack class/ctor absent: " + stk);
		}
		String blk0 = (String) rr.get("blockClass");
		// 5H 勘正（1231 代差）：落格 blockCtor 制＝(LBlock;)V 构造必在位（可读源双榫在册）。
		if ("blockCtor".equals(rr.get("stackWriteMode"))
				&& (blk0 == null || !methodExists(jf, new Anchor.MethodRef(
						stk + "|<init>|(L" + blk0 + ";)V")))) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 stack blockCtor absent: " + stk + "(L" + blk0 + ";)V");
		}
		String blk = (String) rr.get("blockClass");
		String[] bid = splitNameDesc((String) rr.get("blockIdField"));
		String[] baf = splitNameDesc((String) rr.get("blockArrayField"));
		if (blk == null || jf.getEntry(blk + ".class") == null
				|| !fieldExists(jf, blk, bid[0], bid[1])
				|| !fieldExists(jf, blk, baf[0], baf[1])) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 block id/array absent: " + blk);
		}
		String rb = (String) rr.get("renderBlocksClass");
		String ic = (String) rr.get("iconsClass");
		String[] icf = splitNameDesc((String) rr.get("iconsField"));
		if (rb == null || ic == null || jf.getEntry(rb + ".class") == null
				|| !fieldExists(jf, ic, icf[0], icf[1])
				|| !methodExists(jf, new Anchor.MethodRef(rb + "|<init>|(L" + ic + ";)V"))
				|| !methodExists(jf, mref(rb, (String) rr.get("iconDrawMethod")))) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 renderBlocks/icons chain absent: " + rb + "/" + ic);
		}
		String[] tmf = splitNameDesc((String) rr.get("tmField"));
		if (!fieldExists(jf, a.mainClass, tmf[0], tmf[1])
				|| !methodExists(jf, mref(tmf[1].substring(1, tmf[1].length() - 1),
						(String) rr.get("tmLoadMethod")))) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 tm channel absent: " + a.mainClass + "." + tmf[0]);
		}
		String rh = (String) rr.get("renderHelperClass");
		if (rh == null || !methodExists(jf, mref(rh, (String) rr.get("lightOnMethod")))
				|| !methodExists(jf, mref(rh, (String) rr.get("lightOffMethod")))) {
			AnchorSmokeTest.ok_fail(ok, a, "L2 renderHelper absent: " + rh);
		}
		Anchor.MethodRef[] bm = {
				mref(a.l2PickerBase, "a:(II)V"),
				new Anchor.MethodRef(a.l2PickerBase + "|a|(III)V"),
				new Anchor.MethodRef(a.l2PickerBase + "|a|(CI)V"),
				new Anchor.MethodRef(a.l2PickerBase + "|a|(L" + a.mainClass + ";II)V"),
		};
		for (Anchor.MethodRef m : bm) {
			if (!methodExists(jf, m)) {
				AnchorSmokeTest.ok_fail(ok, a, "L2 pickerBase member absent: " + m.owner + "."
						+ m.name + m.desc);
			}
		}
	}

	static void ok_fail(boolean[] ok, Anchor a, String msg) {
		ok[0] = false;
		fail(a.version, msg);
	}

	/** 5H picker 引擎靶断言（design-picker-engine §2.2，薄壳直链面＝PickerCore 反射面同形）：
	 *  基座字段五键（screenMc/screenWidth/screenHeight/inputFlag/screenFont 沿链在位）、
	 *  draw/click 覆写面（基座声明）、绘图助手静态三元（rectHook/textHook＝声明宿主 owner）、
	 *  基座无参 ctor（薄壳 super 直链）。 */
	private static void verifyPickerEngine(JarFile jf, Anchor a, boolean[] ok) throws Exception {
		Map<String, Object> pr = a.l2PickerRefs;
		String pb = a.l2PickerBase;
		String[][] fs = {
				splitNameDesc((String) pr.get("screenMc")),
				splitNameDesc((String) pr.get("screenWidth")),
				splitNameDesc((String) pr.get("screenHeight")),
				splitNameDesc((String) pr.get("inputFlag")),
				splitNameDesc((String) pr.get("screenFont")),
		};
		String[] fn = { "screenMc", "screenWidth", "screenHeight", "inputFlag", "screenFont" };
		for (int i = 0; i < fs.length; i++) {
			if (!fieldExists(jf, pb, fs[i][0], fs[i][1])) {
				ok_fail(ok, a, "5H picker field absent: " + pb + "." + fs[i][0] + " (" + fn[i] + ")");
			}
		}
		if (!methodExists(jf, mref(pb, (String) pr.get("drawHook")))
				|| !methodExists(jf, mref(pb, (String) pr.get("clickHook")))) {
			ok_fail(ok, a, "5H picker hooks absent: " + pb + "." + pr.get("drawHook") + "/"
					+ pr.get("clickHook"));
		}
		if (!methodExists(jf, refOf((String) pr.get("rectHook")))
				|| !methodExists(jf, refOf((String) pr.get("textHook")))) {
			ok_fail(ok, a, "5H picker draw helpers absent: " + pr.get("rectHook") + "/"
					+ pr.get("textHook"));
		}
		String bc = pr.get("baseCtor") == null ? "()V" : (String) pr.get("baseCtor");
		if (!methodExists(jf, new Anchor.MethodRef(pb + "|<init>|" + bc))) {
			ok_fail(ok, a, "5H picker base ctor absent: " + pb + bc);
		}
	}

	/** TARGET 门对：法体内 `instanceof <creative>` 后紧邻 IFNE（@428 形态；@103 系 IFEQ 不算）。 */
	private static boolean containsGatePair(JarFile jf, Anchor.MethodRef m, final String creative)
			throws Exception {
		if (jf.getEntry(m.owner + ".class") == null) {
			return false;
		}
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final boolean[] found = { false };
			final int[] st = { 0 };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!m.name.equals(name) || !m.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitTypeInsn(int op, String type) {
							st[0] = op == Opcodes.INSTANCEOF && creative.equals(type) ? 1 : 0;
						}

						@Override
						public void visitJumpInsn(int op, org.objectweb.asm.Label label) {
							if (st[0] == 1 && op == Opcodes.IFNE) {
								found[0] = true;
							}
							st[0] = 0;
						}

						@Override
						public void visitInsn(int op) {
							st[0] = 0;
						}

						@Override
						public void visitVarInsn(int op, int v) {
							st[0] = 0;
						}

						@Override
						public void visitFieldInsn(int op, String o, String n, String d) {
							st[0] = 0;
						}

						@Override
						public void visitMethodInsn(int op, String o, String n, String d, boolean itf) {
							st[0] = 0;
						}
					};
				}
			}, 0);
			return found[0];
		} finally {
			in.close();
		}
	}

	/** Phase 3 3B 冒烟扩展（spec §4 冒烟行）：L3 形状断言——容器面十类在位、id 抽象面
	 *  （a(F)V/a(III)V/j:Ldw;）、dw doClick、gp ctor、lw 八法、iz 关键法、ue ctor、
	 *  ENTRY 指令对（NEW guiInventory→INVOKESPECIAL ctor→INVOKEVIRTUAL display 同法序在）。 */
	private static boolean verifyL3(Anchor a, File jar) throws Exception {
		if (!a.l3Available) {
			return true;
		}
		if ("unwrapped".equals(a.l3Gen)) {
			return verifyL3Infdev(a, jar);
		}
		if ("alpha".equals(a.l3Gen)) {
			return verifyL3Alpha(a, jar);
		}
		boolean ok = true;
		JarFile jf = new JarFile(jar);
		try {
			String[] classes = { a.l3EntryGui, "id", "dw", "gp", "lw", "iz", "da", "gs", "ix", "gm" };
			for (String cls : classes) {
				if (jf.getEntry(cls + ".class") == null) {
					fail(a.version, "L3 class absent: " + cls);
					ok = false;
				}
			}
			Anchor.MethodRef[] must = {
					new Anchor.MethodRef("id|a|(F)V"), new Anchor.MethodRef("id|a|(IIF)V"),
					new Anchor.MethodRef("id|a|(III)V"),
					new Anchor.MethodRef("gp|<init>|(Llw;III)V"),
					new Anchor.MethodRef("lw|a|()I"), new Anchor.MethodRef("lw|f_|(I)Liz;"),
					new Anchor.MethodRef("lw|a|(II)Liz;"), new Anchor.MethodRef("lw|a|(ILiz;)V"),
					new Anchor.MethodRef("lw|c|()Ljava/lang/String;"), new Anchor.MethodRef("lw|d|()I"),
					new Anchor.MethodRef("lw|y_|()V"), new Anchor.MethodRef("lw|a_|(Lgs;)Z"),
					new Anchor.MethodRef("iz|a|(I)Liz;"), new Anchor.MethodRef("iz|k|()Liz;"),
					new Anchor.MethodRef("iz|c|()I"), new Anchor.MethodRef("iz|i|()I"),
					new Anchor.MethodRef(a.l3EntryGui + "|<init>|" + a.l3EntryCtorDesc),
					new Anchor.MethodRef("ix|i|()Liz;"), new Anchor.MethodRef("ix|b|(Liz;)V"),
			};
			for (Anchor.MethodRef m : must) {
				if (!methodExists(jf, m)) {
					fail(a.version, "L3 method absent: " + m.owner + "." + m.name + m.desc);
					ok = false;
				}
			}
			if (!methodExists(jf, new Anchor.MethodRef("iz|<init>|(Lgm;)V"))) {
				fail(a.version, "L3 method absent: iz.<init>(Lgm;)V");
				ok = false;
			}
			if (!methodExists(jf, new Anchor.MethodRef("dw|a|(IIZLgs;)Liz;"))) {
				fail(a.version, "L3 method absent: dw.doClick(IIZLgs)Liz;");
				ok = false;
			}
			if (!containsEntrySeq(jf, a)) {
				fail(a.version, "L3 ENTRY seq absent: new " + a.l3EntryGui + "→display in "
						+ a.l3EntryMethod.owner + "." + a.l3EntryMethod.name);
				ok = false;
			}
		} finally {
			jf.close();
		}
		return ok;
	}

	/** 3C unwrapped（0630×2，design-3c.md B11）：hj 骨架＋kd 七法＋hw split＋ga ctor＋aw.i()。 */
	private static boolean verifyL3Infdev(Anchor a, File jar) throws Exception {
		boolean ok = true;
		JarFile jf = new JarFile(jar);
		try {
			String[] classes = { a.l3EntryGui, "hj", "gq", "kd", "hw", "dc", "aw", "dd", "ht", "ge", "gs" };
			for (String cls : classes) {
				if (jf.getEntry(cls + ".class") == null) {
					fail(a.version, "L3 class absent: " + cls);
					ok = false;
				}
			}
			Anchor.MethodRef[] must = {
					new Anchor.MethodRef("hj|a|(IIF)V"), new Anchor.MethodRef("hj|a|(F)V"),
					new Anchor.MethodRef("hj|a|(III)V"), new Anchor.MethodRef("hj|b|(III)V"),
					new Anchor.MethodRef("gq|<init>|(Lhj;Lkd;III)V"),
					new Anchor.MethodRef("kd|a|()I"), new Anchor.MethodRef("kd|a|(I)Lhw;"),
					new Anchor.MethodRef("kd|a|(II)Lhw;"), new Anchor.MethodRef("kd|a|(ILhw;)V"),
					new Anchor.MethodRef("kd|b|()Ljava/lang/String;"), new Anchor.MethodRef("kd|c|()I"),
					new Anchor.MethodRef("kd|d|()V"),
					new Anchor.MethodRef("hw|a|(I)Lhw;"), new Anchor.MethodRef("hw|c|()I"),
					new Anchor.MethodRef("hw|<init>|(Lge;I)V"), new Anchor.MethodRef("hw|<init>|(Lgs;I)V"),
					new Anchor.MethodRef(a.l3EntryGui + "|<init>|" + a.l3EntryCtorDesc),
					new Anchor.MethodRef("aw|i|()V"),
			};
			for (Anchor.MethodRef m : must) {
				if (!methodExists(jf, m)) {
					fail(a.version, "L3 method absent: " + m.owner + "." + m.name + m.desc);
					ok = false;
				}
			}
			if (!containsEntrySeq(jf, a)) {
				fail(a.version, "L3 ENTRY seq absent: new " + a.l3EntryGui + "→display in "
						+ a.l3EntryMethod.owner + "." + a.l3EntryMethod.name);
				ok = false;
			}
			// r07 原生 gameMode 门：gi.X:B 字段在（install 反射写 100＝基岩豁免；零织入）。
			if (!fieldExists(jf, "gi", Anchor.fieldName(a.l3GameModeField),
					Anchor.fieldDesc(a.l3GameModeField))) {
				fail(a.version, "L3 gameMode field absent: gi." + a.l3GameModeField);
				ok = false;
			}
		} finally {
			jf.close();
		}
		return ok;
	}

	/** 3C alpha（a1.1.2，design-3c.md B11）：ee 骨架＋gh 七法＋ev copy/split＋lo ctor＋Minecraft.i()。 */
	private static boolean verifyL3Alpha(Anchor a, File jar) throws Exception {
		boolean ok = true;
		JarFile jf = new JarFile(jar);
		try {
			String[] classes = { a.l3EntryGui, "ee", "dk", "mm", "gh", "ev", "bh", "lo",
					"net/minecraft/client/Minecraft", "bi", "eu", "ly", "di", "bc" };
			for (String cls : classes) {
				if (jf.getEntry(cls + ".class") == null) {
					fail(a.version, "L3 class absent: " + cls);
					ok = false;
				}
			}
			Anchor.MethodRef[] must = {
					new Anchor.MethodRef("ee|a|(IIF)V"), new Anchor.MethodRef("ee|a|(F)V"),
					new Anchor.MethodRef("ee|a|(III)V"), new Anchor.MethodRef("ee|b|(III)V"),
					new Anchor.MethodRef("mm|<init>|(Lee;Lgh;III)V"),
					new Anchor.MethodRef("gh|c|()I"), new Anchor.MethodRef("gh|c|(I)Lev;"),
					new Anchor.MethodRef("gh|a|(II)Lev;"), new Anchor.MethodRef("gh|a|(ILev;)V"),
					new Anchor.MethodRef("gh|d|()Ljava/lang/String;"), new Anchor.MethodRef("gh|e|()I"),
					new Anchor.MethodRef("gh|j_|()V"),
					new Anchor.MethodRef("ev|a|(I)Lev;"), new Anchor.MethodRef("ev|e|()Lev;"),
					new Anchor.MethodRef("ev|c|()I"), new Anchor.MethodRef("ev|<init>|(Ldi;I)V"),
					new Anchor.MethodRef("ev|<init>|(Lly;I)V"),
					new Anchor.MethodRef("bc|a|(I)Z"), new Anchor.MethodRef("ly|f|()I"),
					new Anchor.MethodRef(a.l3EntryGui + "|<init>|" + a.l3EntryCtorDesc),
					new Anchor.MethodRef("net/minecraft/client/Minecraft|i|()V"),
			};
			for (Anchor.MethodRef m : must) {
				if (!methodExists(jf, m)) {
					fail(a.version, "L3 method absent: " + m.owner + "." + m.name + m.desc);
					ok = false;
				}
			}
			if (!containsEntrySeq(jf, a)) {
				fail(a.version, "L3 ENTRY seq absent: new " + a.l3EntryGui + "→display in "
						+ a.l3EntryMethod.owner + "." + a.l3EntryMethod.name);
				ok = false;
			}
			// r10 标题反射面：bh.g:Lkd; 字段＋kd 无阴影核心 a(String,IIIZ)V 在位。
			if (!fieldExists(jf, "bh", Anchor.fieldName(a.l3FontField),
					Anchor.fieldDesc(a.l3FontField))) {
				fail(a.version, "L3 font field absent: bh." + a.l3FontField);
				ok = false;
			}
			String fd = a.l3FontDrawMethod;
			int cc = fd.indexOf(':');
			if (!methodExists(jf, new Anchor.MethodRef(
					"kd|" + fd.substring(0, cc) + "|" + fd.substring(cc + 1)))) {
				fail(a.version, "L3 font draw absent: kd." + a.l3FontDrawMethod);
				ok = false;
			}
		} finally {
			jf.close();
		}
		return ok;
	}

	/** ENTRY 指令对（序检非邻接检——邻接由 transformer 状态机严格把，冒烟只验形状母本健在）。 */
	private static boolean containsEntrySeq(JarFile jf, Anchor a) throws Exception {
		return containsEntrySeq(jf, a.l3EntryMethod, a.l3EntryGui, a.l3EntryCtorDesc,
				Anchor.methodName(a.l3DisplayMethod), Anchor.methodDesc(a.l3DisplayMethod));
	}

	private static boolean containsEntrySeq(JarFile jf, final Anchor.MethodRef em, final String gui,
			final String ctorDesc, final String dispName, final String dispDesc) throws Exception {
		if (jf.getEntry(em.owner + ".class") == null) {
			return false;
		}
		InputStream in = jf.getInputStream(jf.getEntry(em.owner + ".class"));
		try {
			final int[] st = { 0 };
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!em.name.equals(name) || !em.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitTypeInsn(int op, String type) {
							if (op == Opcodes.NEW && gui.equals(type)) {
								st[0] = 1;
							}
						}

						@Override
						public void visitMethodInsn(int op, String owner, String mn, String md, boolean itf) {
							if (st[0] == 1 && op == Opcodes.INVOKESPECIAL && gui.equals(owner)
									&& "<init>".equals(mn) && ctorDesc.equals(md)) {
								st[0] = 2;
							} else if (st[0] == 2 && op == Opcodes.INVOKEVIRTUAL
									&& dispName.equals(mn) && dispDesc.equals(md)) {
								found[0] = true;
								st[0] = 0;
							} else {
								st[0] = 0;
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

	/** DMG 早退四连形：GETFIELD 闸字段(x:Z) → IFNE → RETURN（0130 a/b/d.a(EL;I)V @4-10）。 */
	private static boolean containsDmgGate(JarFile jf, Anchor a) throws Exception {
		Anchor.MethodRef dm = a.dmgBypassMethod;
		if (jf.getEntry(dm.owner + ".class") == null) {
			return false;
		}
		InputStream in = jf.getInputStream(jf.getEntry(dm.owner + ".class"));
		try {
			final int[] st = { 0 };
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!dm.name.equals(name) || !dm.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitFieldInsn(int op, String owner, String fn, String fd) {
							st[0] = op == Opcodes.GETFIELD
									&& Anchor.fieldName(a.dmgGateField).equals(fn)
									&& Anchor.fieldDesc(a.dmgGateField).equals(fd) ? 1 : 0;
						}

						@Override
						public void visitJumpInsn(int op, org.objectweb.asm.Label label) {
							st[0] = st[0] == 1 && op == Opcodes.IFNE ? 2 : 0;
						}

						@Override
						public void visitInsn(int op) {
							if (st[0] == 2 && op == Opcodes.RETURN) {
								found[0] = true; // V 代裸 RETURN 早退（0130 形）
								st[0] = 0;
							} else if (st[0] == 2 && op == Opcodes.ICONST_0) {
								st[0] = 3; // Z 代早退对前沿（0223：false 返回）
							} else if (st[0] == 3 && op == Opcodes.IRETURN) {
								found[0] = true;
								st[0] = 0;
							} else {
								st[0] = 0;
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

	/** 剥构造器窗前提：c/c 类体无 <init>（design-0130 §1，allocateInstance 路线根基）。 */
	private static boolean creativeHasInit(JarFile jf, String cls) throws Exception {
		if (jf.getEntry(cls + ".class") == null) {
			throw new RuntimeException("class absent: " + cls);
		}
		InputStream in = jf.getInputStream(jf.getEntry(cls + ".class"));
		try {
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if ("<init>".equals(name)) {
						found[0] = true;
					}
					return null;
				}
			}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
			return found[0];
		} finally {
			in.close();
		}
	}

	/** 分派点形状（5B PLACE／5C FLY 共用）：宿主法体内有 opcode u.owner.u.name u.desc
	 *  （与 transformer 换发/插桩判据同面——不符 transformer 整类作废）。 */
	/** 5I-3 勘正门：WHEEL 织入宿主＝containerRefs.wheelHost 在登否则 l2EntryMethod
	 *  （AnchorTransformer 注册回退同宿主）——宿主法在＋体内含 wheelCall（getEventDWheel）
	 *  读点＝wheelSteal 形状判据的静态对榫面。 */
	private static boolean wheelHostOk(JarFile jf, Anchor a, Map<String, Object> cr) throws Exception {
		Object wh = cr == null ? null : cr.get("wheelHost");
		Anchor.MethodRef host = wh != null ? refOf((String) wh) : a.l2EntryMethod;
		return host != null && a.l2WheelCall != null && methodExists(jf, host)
				&& containsInvoke(jf, host, a.l2WheelCall, Opcodes.INVOKESTATIC);
	}

	private static boolean containsInvoke(JarFile jf, Anchor.MethodRef host, final Anchor.MethodRef u,
			final int opcode) throws Exception {
		InputStream in = jf.getInputStream(jf.getEntry(host.owner + ".class"));
		try {
			final boolean[] found = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!host.name.equals(name) || !host.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitMethodInsn(int op, String owner, String mn, String md, boolean itf) {
							if (op == opcode && u.owner.equals(owner)
									&& u.name.equals(mn) && u.desc.equals(md)) {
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

	/** 5F-1 nativeGate 断言（与 transformer 织入判据同面）：EP 类在位＋capField 沿链在位
	 *  （desc＝LPC;）＋PC 类旗标 Z 字段在位＋damageItem desc 带实体形参（(IL…;)V）。 */
	private static boolean nativeGateShape(JarFile jf, Anchor a) throws Exception {
		String pc = a.wearNativePlayer;
		if (jf.getEntry(pc + ".class") == null) {
			return false;
		}
		String capDesc = Anchor.fieldDesc(a.wearNativeCapField);
		if (!fieldExists(jf, pc, Anchor.fieldName(a.wearNativeCapField), capDesc)) {
			return false;
		}
		String flagCls = capDesc.substring(1, capDesc.length() - 1);
		if (jf.getEntry(flagCls + ".class") == null
				|| !fieldExists(jf, flagCls, Anchor.fieldName(a.wearNativeCapFlag), "Z")) {
			return false;
		}
		String d = a.wearAnchor.desc;
		return d.startsWith("(IL") && d.endsWith(";)V");
	}

	/** 5F-2r NWRAP 宿主形制断言（neutralWrap 命中判据同面）：mobAnchor 法在、体内
	 *  INVOKEVIRTUAL mobCall（deleg）恰一次（＝换发位唯一）＋INVOKEVIRTUAL (LEntity;)Z
	 *  （canEntityBeSeen）在位＋LDC 16.0（＝pre5 EntityMob.findPlayerToAttack 实参）。 */
	private static boolean containsMobHost(JarFile jf, Anchor a) throws Exception {
		final Anchor.MethodRef m = a.neutralMobAnchor;
		final Anchor.MethodRef c = a.neutralMobCall;
		if (m == null || c == null || jf.getEntry(m.owner + ".class") == null
				|| !methodExists(jf, m)) {
			return false;
		}
		final String seenDesc = "(" + m.desc.substring(2) + ")Z";
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final int[] calls = { 0 };
			final boolean[] seen = { false };
			final boolean[] d16 = { false };
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!m.name.equals(name) || !m.desc.equals(desc)) {
						return null;
					}
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitMethodInsn(int op, String owner, String f, String d, boolean itf) {
							if (op == Opcodes.INVOKEVIRTUAL && c.owner.equals(owner)
									&& c.name.equals(f) && c.desc.equals(d)) {
								calls[0]++;
							} else if (op == Opcodes.INVOKEVIRTUAL && seenDesc.equals(d)) {
								seen[0] = true;
							}
						}

						@Override
						public void visitLdcInsn(Object v) {
							if (v instanceof Double && ((Double) v).doubleValue() == 16.0D) {
								d16[0] = true;
							}
						}
					};
				}
			}, 0);
			return calls[0] == 1 && seen[0] && d16[0];
		} finally {
			in.close();
		}
	}

	/** 5F-2 NEUTRAL 圈体形制断言（neutralSkip 缓冲态机的同形简化）：CHECKCAST EP 在位、
	 *  其后有 ASTORE、存在回跳至 CHECKCAST 之前的 GOTO（＝条件前置 for 形）且该 GOTO 前紧邻
	 *  指令＝IINC（IFNE 落点＝增量块前提；落条件块跳增＝死循环，b1.8 r02 活测冻结教训）、
	 *  List 接口遍历在位、体内无 capField 读（已读＝原生过滤在位＝不该登 neutral 键）。 */
	private static boolean containsNeutralLoop(JarFile jf, final Anchor a) throws Exception {
		final Anchor.MethodRef m = a.neutralAnchor;
		if (jf.getEntry(m.owner + ".class") == null) {
			return false;
		}
		final String ep = a.wearNativePlayer;
		final String cap = Anchor.fieldName(a.wearNativeCapField);
		InputStream in = jf.getInputStream(jf.getEntry(m.owner + ".class"));
		try {
			final boolean[] cast = { false };
			final boolean[] store = { false };
			final boolean[] back = { false };
			final boolean[] listIf = { false };
			final boolean[] capRead = { false };
			final int[] idx = { 0 };
			final int[] castIdx = { -1 };
			final int[] prev = { -1 }; // 上一条指令种别（label 不覆写）：10＝IINC
			new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
				@Override
				public MethodVisitor visitMethod(int acc, String name, String desc, String s, String[] e) {
					if (!m.name.equals(name) || !m.desc.equals(desc)) {
						return null;
					}
					final java.util.Map<Label, Integer> defs = new java.util.HashMap<Label, Integer>();
					return new MethodVisitor(Opcodes.ASM9) {
						@Override
						public void visitLabel(Label label) {
							defs.put(label, Integer.valueOf(idx[0]));
							idx[0]++;
						}

						@Override
						public void visitTypeInsn(int op, String type) {
							if (op == Opcodes.CHECKCAST && ep.equals(type) && !cast[0]) {
								cast[0] = true;
								castIdx[0] = idx[0];
							}
							prev[0] = 4;
							idx[0]++;
						}

						@Override
						public void visitVarInsn(int op, int v) {
							if (cast[0] && op == Opcodes.ASTORE) {
								store[0] = true;
							}
							prev[0] = 3;
							idx[0]++;
						}

						@Override
						public void visitJumpInsn(int op, Label label) {
							Integer def = defs.get(label);
							if (op == Opcodes.GOTO && def != null && cast[0]
									&& def.intValue() < castIdx[0]) {
								back[0] = prev[0] == 10; // GOTO 前紧邻须是 IINC 增量块
							}
							prev[0] = 7;
							idx[0]++;
						}

						@Override
						public void visitFieldInsn(int op, String owner, String f, String d) {
							if (cap.equals(f)) {
								capRead[0] = true;
							}
							prev[0] = 5;
							idx[0]++;
						}

						@Override
						public void visitMethodInsn(int op, String owner, String f, String d, boolean itf) {
							if (itf && "java/util/List".equals(owner)) {
								listIf[0] = true;
							}
							prev[0] = 6;
							idx[0]++;
						}

						@Override
						public void visitInsn(int op) {
							prev[0] = 1;
							idx[0]++;
						}

						@Override
						public void visitIntInsn(int op, int v) {
							prev[0] = 2;
							idx[0]++;
						}

						@Override
						public void visitLdcInsn(Object v) {
							prev[0] = 9;
							idx[0]++;
						}

						@Override
						public void visitIincInsn(int v, int inc) {
							prev[0] = 10;
							idx[0]++;
						}
					};
				}
			}, 0);
			return cast[0] && store[0] && back[0] && listIf[0] && !capRead[0];
		} finally {
			in.close();
		}
	}

	/** wear GATE 断言：方法存在＋体内 PUTFIELD owner.damageField:I（案卷 §9.5 指令形状锚）。 */
	private static boolean methodWearShape(JarFile jf, Anchor a) throws Exception {
		final Anchor.MethodRef m = a.wearAnchor;
		if (jf.getEntry(m.owner + ".class") == null) {
			return false;
		}
		final String dname = Anchor.fieldName(a.wearDamageField);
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
						public void visitFieldInsn(int op, String owner, String f, String d) {
							if (op == Opcodes.PUTFIELD && m.owner.equals(owner)
									&& dname.equals(f) && "I".equals(d)) {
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

	/** 字段在位断言（沿超类链——0130 g/a.M 系 EP 声明继承面，GETFIELD owner 可为子类）。 */
	private static boolean fieldExists(JarFile jf, String owner, final String name, final String desc)
			throws Exception {
		String cls = owner;
		while (cls != null && jf.getEntry(cls + ".class") != null) {
			InputStream in = jf.getInputStream(jf.getEntry(cls + ".class"));
			try {
				final boolean[] found = { false };
				final String[] sup = { null };
				new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
					@Override
					public void visit(int v, int acc, String s, String sig, String superName, String[] iface) {
						sup[0] = superName;
					}

					@Override
					public org.objectweb.asm.FieldVisitor visitField(int acc, String n, String d, String s, Object v) {
						if (name.equals(n) && desc.equals(d)) {
							found[0] = true;
						}
						return null;
					}
				}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
				if (found[0]) {
					return true;
				}
				cls = sup[0];
			} finally {
				in.close();
			}
		}
		return false;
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

	/** 5M 后 Alpha 代：slotCanPlace 可声明于父类 Slot＝沿超链按名＋desc 找（引擎
	 *  CreativeContainerCore.method 同链反射面）。 */
	private static boolean methodExistsChain(JarFile jf, String owner, final String name,
			final String desc) throws Exception {
		String cls = owner;
		while (cls != null && jf.getEntry(cls + ".class") != null) {
			final String[] sup = { null };
			final boolean[] found = { false };
			InputStream in = jf.getInputStream(jf.getEntry(cls + ".class"));
			try {
				new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
					@Override
					public void visit(int v, int acc, String s, String sig, String superName, String[] iface) {
						sup[0] = superName;
					}

					@Override
					public MethodVisitor visitMethod(int acc, String n, String d, String s, String[] e) {
						if (name.equals(n) && desc.equals(d)) {
							found[0] = true;
						}
						return null;
					}
				}, 0);
			} finally {
				in.close();
			}
			if (found[0]) {
				return true;
			}
			cls = sup[0];
		}
		return false;
	}

	/** 5J 字母无关：类沿超链存在某 desc 方法（不拘名）。 */
	private static boolean methodExistsDesc(JarFile jf, String owner, final String desc)			throws Exception {
		String cls = owner;
		while (cls != null && jf.getEntry(cls + ".class") != null) {
			InputStream in = jf.getInputStream(jf.getEntry(cls + ".class"));
			try {
				final boolean[] found = { false };
				final String[] sup = { null };
				new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
					@Override
					public void visit(int v, int acc, String s, String sig, String superName, String[] iface) {
						sup[0] = superName;
					}

					@Override
					public MethodVisitor visitMethod(int acc, String name, String d, String s, String[] e) {
						if (desc.equals(d)) {
							found[0] = true;
						}
						return null;
					}
				}, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
				if (found[0]) {
					return true;
				}
				cls = sup[0];
			} finally {
				in.close();
			}
		}
		return false;
	}

	/** 5J 字母无关：ItemStack count/id 字段面＝containerRefs.stackFields 锚面直读
	 *  （Indev 金面 a/c＝同值零回归）。 */
	@SuppressWarnings("unchecked")
	private static boolean stackFaceOk(JarFile jf, Map<String, Object> cr, String stk)
			throws Exception {
		Map<String, Object> stf = (Map<String, Object>) cr.get("stackFields");
		if (stf == null) {
			return false;
		}
		String[] cnt = splitNameDesc((String) stf.get("count"));
		String[] id = splitNameDesc((String) stf.get("id"));
		return fieldExists(jf, stk, cnt[0], "I") && fieldExists(jf, stk, id[0], "I");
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
						public void visitCode() {
							// 5Q flagOnly（早期段无控制器面）＝形状判据退化为「宿主法在位」
							// （与 AnchorTransformer.installTail visitCode 同制）。
							if (a.creativeClass == null && fname == null) {
								ok[0] = true;
							}
							super.visitCode();
						}

						@Override
						public void visitTypeInsn(int op, String type) {
							if (op == Opcodes.NEW && type.equals(a.creativeClass)) {
								ok[0] = true;
							}
						}

						@Override
						public void visitFieldInsn(int op, String owner, String f, String d) {
							if (op == Opcodes.PUTFIELD && fname != null && a.mainClass.equals(owner)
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
