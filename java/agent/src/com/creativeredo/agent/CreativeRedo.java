package com.creativeredo.agent;

import java.lang.instrument.Instrumentation;
import java.util.Map;

/**
 * CreativeRedo agent entry — premain/agentmain 双挂点。
 * 骨架批（Phase 0）：只落挂载链与参数面，织入器/锚表加载在 Phase 1+ 分批实装。
 * 纪律见 AGENTS.md：只改方法体、不碰类形状、缺字段走影子状态（ShadowState）。
 */
public final class CreativeRedo {

	private CreativeRedo() {
	}

	public static void premain(String args, Instrumentation inst) {
		install("premain", args, inst);
	}

	public static void agentmain(String args, Instrumentation inst) {
		install("agentmain", args, inst);
	}

	private static void install(String when, String args, Instrumentation inst) {
		Map<String, String> opts = Options.parse(args);
		boolean verbose = "true".equals(opts.get("verbose"));
		if (verbose) {
			System.out.println("[CreativeRedo] " + when + " attached; retransform="
					+ inst.isRetransformClassesSupported()
					+ "; redefine=" + inst.isRedefineClassesSupported());
		}
		// Phase 1+: 锚表加载（路线 A：registry/fingerprints/*.json）
		// Phase 1+: inst.addTransformer(new AnchorTransformer(opts), true) —— 首载即改（案卷 §9.1 时机裁定）
		// Phase 4 : 路线 B 形状匹配兜底（tools/ 串扫法自动化，案卷 §9.5）
	}
}
