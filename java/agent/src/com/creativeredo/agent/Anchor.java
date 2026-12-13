package com.creativeredo.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 锚表 JSON 的内存形状（Phase 1 spec §3 L1 字段面＋Phase 2 spec §3 L2 字段面；L3/wear 不读）。 */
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
	/** L2 picker 面（spec phase2 §3 定稿；缺层＝false）。 */
	public final boolean l2Available;
	public final String l2Mode;
	public final String l2PickerScreen;
	public final String l2PickerBase;
	public final String l2SupplyList;
	public final Anchor.MethodRef l2EntryMethod;
	public final Anchor.MethodRef l2DisplayMethod;
	public final String l2SlotWrite;
	public final Anchor.MethodRef l2RetargetMethod;
	public final String l2NewScreen;
	public final Anchor.MethodRef l2ShapeHost;
	public final String l2ShapeNew;
	public final Map<String, Object> l2RebuildRefs;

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
		Object l2o = map(root.get("layers")).get("L2");
		Map<String, Object> l2 = l2o instanceof Map ? map(l2o) : null;
		l2Available = l2 != null && Boolean.TRUE.equals(l2.get("available"));
		l2Mode = l2 == null ? null : str(l2.get("mode"));
		l2PickerScreen = l2 == null ? null : str(l2.get("pickerScreen"));
		l2PickerBase = l2 == null ? null : str(l2.get("pickerBase"));
		l2SupplyList = l2 == null ? null : str(l2.get("supplyList"));
		l2SlotWrite = l2 == null ? null : str(l2.get("slotWrite"));
		l2EntryMethod = l2 == null || l2.get("entryMethod") == null ? null : new MethodRef((String) l2.get("entryMethod"));
		l2DisplayMethod = l2 == null || l2.get("displayMethod") == null ? null : new MethodRef((String) l2.get("displayMethod"));
		l2RetargetMethod = l2 == null || l2.get("retargetMethod") == null ? null : new MethodRef((String) l2.get("retargetMethod"));
		l2NewScreen = l2 == null ? null : str(l2.get("newScreen"));
		l2ShapeHost = l2 == null || l2.get("shapeHost") == null ? null : new MethodRef((String) l2.get("shapeHost"));
		l2ShapeNew = l2 == null ? null : str(l2.get("shapeNew"));
		Object rr = l2 == null ? null : l2.get("rebuildRefs");
		l2RebuildRefs = rr instanceof Map ? map(rr) : null;
	}

	/** `name:desc` → name。 */
	public static String fieldName(String nameDesc) {
		int c = nameDesc.indexOf(':');
		return c < 0 ? nameDesc : nameDesc.substring(0, c);
	}

	/** `name:desc` → name（方法面同形助手）。 */
	public static String methodName(String nameDesc) {
		return fieldName(nameDesc);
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
