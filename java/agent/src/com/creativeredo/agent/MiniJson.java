package com.creativeredo.agent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 零依赖 JSON 手解（承 MCWorldAgent B5 数据路线；只覆盖锚表用到的语法面）。 */
public final class MiniJson {

	private final String s;
	private int i;

	private MiniJson(String s) {
		this.s = s;
	}

	public static Object parse(String s) {
		MiniJson p = new MiniJson(s);
		p.ws();
		Object v = p.value();
		p.ws();
		if (p.i != p.s.length()) {
			throw new IllegalArgumentException("trailing chars at " + p.i);
		}
		return v;
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> obj(String s) {
		Object v = parse(s);
		if (!(v instanceof Map)) {
			throw new IllegalArgumentException("not a JSON object");
		}
		return (Map<String, Object>) v;
	}

	private Object value() {
		ws();
		char c = peek();
		if (c == '{') return object();
		if (c == '[') return array();
		if (c == '"') return string();
		if (c == 't') { literal("true"); return Boolean.TRUE; }
		if (c == 'f') { literal("false"); return Boolean.FALSE; }
		if (c == 'n') { literal("null"); return null; }
		return number();
	}

	private Map<String, Object> object() {
		Map<String, Object> m = new LinkedHashMap<String, Object>();
		expect('{');
		ws();
		if (peek() == '}') { i++; return m; }
		for (;;) {
			ws();
			String k = string();
			ws();
			expect(':');
			ws();
			m.put(k, value());
			ws();
			char c = next();
			if (c == '}') return m;
			if (c != ',') throw new IllegalArgumentException("expected , or } at " + (i - 1));
		}
	}

	private List<Object> array() {
		List<Object> l = new ArrayList<Object>();
		expect('[');
		ws();
		if (peek() == ']') { i++; return l; }
		for (;;) {
			l.add(value());
			ws();
			char c = next();
			if (c == ']') return l;
			if (c != ',') throw new IllegalArgumentException("expected , or ] at " + (i - 1));
		}
	}

	private String string() {
		expect('"');
		StringBuilder sb = new StringBuilder();
		for (;;) {
			char c = next();
			if (c == '"') break;
			if (c == '\\') {
				char e = next();
				switch (e) {
					case 'u':
						sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
						i += 4;
						break;
					case 'n': sb.append('\n'); break;
					case 't': sb.append('\t'); break;
					case 'r': sb.append('\r'); break;
					case 'b': sb.append('\b'); break;
					case 'f': sb.append('\f'); break;
					default: sb.append(e);
				}
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private Object number() {
		int start = i;
		while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) {
			i++;
		}
		return Double.valueOf(s.substring(start, i));
	}

	private void literal(String lit) {
		if (!s.startsWith(lit, i)) {
			throw new IllegalArgumentException("expected " + lit + " at " + i);
		}
		i += lit.length();
	}

	private char peek() {
		if (i >= s.length()) {
			throw new IllegalArgumentException("unexpected end");
		}
		return s.charAt(i);
	}

	private char next() {
		char c = peek();
		i++;
		return c;
	}

	private void expect(char c) {
		if (next() != c) {
			throw new IllegalArgumentException("expected " + c + " at " + (i - 1));
		}
	}

	private void ws() {
		while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
			i++;
		}
	}
}
