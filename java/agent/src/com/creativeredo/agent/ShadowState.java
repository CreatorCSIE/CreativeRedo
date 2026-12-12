package com.creativeredo.agent;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 影子状态：目标类缺布尔字段时的替代存储（案卷 §9.1，1231「基类连布尔字段都没有」的解）。
 * retransform 不能加字段 ⇒ 被改写的方法体改读本表。键=游戏对象（弱引用，不阻 GC）。
 */
public final class ShadowState {

	private static final Map<Object, Boolean> CREATIVE =
			Collections.synchronizedMap(new WeakHashMap<Object, Boolean>());

	private ShadowState() {
	}

	public static void setCreative(Object target, boolean value) {
		CREATIVE.put(target, Boolean.valueOf(value));
	}

	public static boolean isCreative(Object target) {
		Boolean v = CREATIVE.get(target);
		return v != null && v.booleanValue();
	}
}
