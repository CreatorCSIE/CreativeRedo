package com.creativeredo.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 锚表 JSON 的内存形状（spec §3 定稿字段面；L2/L3/wear 本批不读）。 */
public final class Anchor {

	public final String version;
	public final String jarSha1;
	public final String era;
	public final String strategy;
	public final String mainClass;
	public final String controllerBase;
	public final String creativeClass;
	public final boolean creativeCtor;
	public final String ctorDesc;
	/** 主类控制器字段 `name:desc`（0110=d.a:Lnet/minecraft/client/c/a;）。 */
	public final String mainControllerField;
	/** 控制器基类 Minecraft 字段 `name:desc`（0110=c/a.a）。 */
	public final String baseMcField;
	public final String flagField;
	public final List<String> manualFields;
	public final String hurtChain;
	/** 三元组 `owner|name|desc`：免伤重建挂点（EP 在前，只织 [0]）。 */
	public final List<MethodRef> hurtMethods;
	public final List<MethodRef> injectMethods;
	/** 可空：clickMouse 早修挂点（b1.7.3 取证：Test 件 b=true 使 leftClickCounter 永不归零）。 */
	public final MethodRef clickMethod;
	/** 可空：主类 leftClickCounter 字段 `name:desc`（b1.7.3=W:I）。 */
	public final String leftClickField;

	Anchor(Map<String, Object> root) {
		version = str(root.get("version"));
		jarSha1 = str(root.get("jarSha1")).toUpperCase();
		era = str(root.get("era"));
		strategy = str(root.get("strategy"));
		Map<String, Object> l1 = map(map(root.get("layers")).get("L1"));
		mainClass = str(l1.get("mainClass"));
		controllerBase = str(l1.get("controllerBase"));
		creativeClass = str(l1.get("creativeClass"));
		creativeCtor = Boolean.TRUE.equals(l1.get("creativeCtor"));
		ctorDesc = str(l1.get("ctorDesc"));
		mainControllerField = str(l1.get("mainControllerField"));
		baseMcField = str(l1.get("baseMcField"));
		flagField = str(l1.get("flagField"));
		manualFields = strList(l1.get("manualFields"));
		hurtChain = str(l1.get("hurtChain"));
		hurtMethods = refs(l1.get("hurtMethods"));
		injectMethods = refs(l1.get("injectMethods"));
		Object cm = l1.get("clickMethod");
		clickMethod = cm == null ? null : new MethodRef((String) cm);
		leftClickField = str(l1.get("leftClickField"));
	}

	/** `name:desc` → name。 */
	public static String fieldName(String nameDesc) {
		int c = nameDesc.indexOf(':');
		return c < 0 ? nameDesc : nameDesc.substring(0, c);
	}

	static String str(Object o) {
		return o == null ? null : (String) o;
	}

	@SuppressWarnings("unchecked")
	static Map<String, Object> map(Object o) {
		if (!(o instanceof Map)) {
			throw new IllegalArgumentException("expected JSON object");
		}
		return (Map<String, Object>) o;
	}

	static List<String> strList(Object o) {
		List<String> l = new ArrayList<String>();
		if (o instanceof List) {
			for (Object e : (List<?>) o) {
				l.add((String) e);
			}
		}
		return l;
	}

	static List<MethodRef> refs(Object o) {
		List<MethodRef> l = new ArrayList<MethodRef>();
		if (o instanceof List) {
			for (Object e : (List<?>) o) {
				l.add(new MethodRef((String) e));
			}
		}
		return l;
	}

	public static final class MethodRef {
		public final String owner;
		public final String name;
		public final String desc;

		MethodRef(String triple) {
			String[] p = triple.split("\\|");
			if (p.length != 3) {
				throw new IllegalArgumentException("bad method triple: " + triple);
			}
			owner = p[0];
			name = p[1];
			desc = p[2];
		}
	}
}
