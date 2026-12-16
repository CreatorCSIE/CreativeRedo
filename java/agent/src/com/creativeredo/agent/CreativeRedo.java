package com.creativeredo.agent;

import java.lang.instrument.Instrumentation;
import java.util.Map;

/**
 * CreativeRedo agent entry — premain/agentmain 双挂点。
 * 纪律见 AGENTS.md：只改方法体、不碰类形状、缺字段走影子状态（ShadowState）。
 * Phase 1：锚表装载＋SHA1 实物识别命中后注册 AnchorTransformer（首载即改，案卷 §9.1）；
 * directCtor 零织入基线锚不注册 transformer。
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
		AnchorRegistry.init(verbose);
		Anchor a = AnchorRegistry.current();
		if (a == null) {
			if (verbose) {
				System.out.println("[CreativeRedo] no anchor matched; agent inert");
			}
			return;
		}
		if (a.injectMethods.isEmpty() && !"rebuild".equals(a.hurtChain)
				&& !"rebuild".equals(a.l2Mode) && !"container".equals(a.l2Mode)
				&& !a.wearSuppress && a.neutralAnchor == null) {
			if (verbose) {
				System.out.println("[CreativeRedo] " + a.version
						+ ": zero-weave baseline (directCtor), no transformer");
			}
			return;
		}
		inst.addTransformer(new AnchorTransformer(a, verbose), true);
		if (verbose) {
			System.out.println("[CreativeRedo] transformer registered for " + a.version);
		}
	}
}
