package com.creativeredo.agent;

import java.util.HashMap;
import java.util.Map;

/** agent 参数面解析：key=value;key=value（承 MCWorldAgent 惯例，JDK8 零依赖）。 */
public final class Options {

	private Options() {
	}

	public static Map<String, String> parse(String args) {
		Map<String, String> map = new HashMap<String, String>();
		if (args == null || args.length() == 0) {
			return map;
		}
		String[] pairs = args.split(";");
		for (int i = 0; i < pairs.length; i++) {
			int eq = pairs[i].indexOf('=');
			if (eq > 0) {
				map.put(pairs[i].substring(0, eq).trim(), pairs[i].substring(eq + 1).trim());
			}
		}
		return map;
	}
}
