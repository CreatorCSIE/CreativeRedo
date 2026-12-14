#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""4B 形状匹配器（路线 B 最小闭环，spec phase4 §2-4B）——L1 主面盲推导。

输入＝jar＋SHA1 闸门；零映射依赖（不用 tiny/named，只用字节码形状）。
判据五层（案卷 §8 手工版自动化）：
  1 JDK 类型    ：主类 implements Runnable / extends Applet（G1 分表）。
  2 LWJGL 调用面：主类 runTick 形法体含 Display.*/Keyboard.*/Mouse.*。
  3 字符串常量  ：ldc 版本串/资源路径（ProGuard 不洗 ldc）加分。
  4 内联 keycode：bipush 紧邻 isKeyDown（runTick 键分支活证）。
  5 指令形状    ：控制器构造链 NEW→INVOKESPECIAL→PUTFIELD f:L基类;
                  ＋旗标写入（ctor 内 iconst_1/0 + putfield b:Z）分 creative/survival。
输出＝Weak 级候选 draft（命中≠事实，转正仍走人工 javap＋活体，§9.5 边界 2）。
试验田＝a1.1.2 盲推导对账金标准（--gold）。
"""
import argparse
import hashlib
import re
import subprocess
import sys
import zipfile
from collections import defaultdict

BATCH = 60


def sha1_of(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest().upper()


def javap(jdk8, jar, args, names):
    out = []
    for i in range(0, len(names), BATCH):
        chunk = names[i:i + BATCH]
        p = subprocess.run(
            [str(jdk8) + "/javap.exe" if sys.platform == "win32" else str(jdk8) + "/javap",
             "-cp", jar] + args + chunk,
            capture_output=True, text=True, errors="replace")
        out.append(p.stdout)
    return "\n".join(out)


def class_names(jar):
    with zipfile.ZipFile(jar) as z:
        return [n[:-6].replace("/", ".") for n in z.namelist() if n.endswith(".class")]


# ---------- javap -p 解析：类表 ----------
CLS_RE = re.compile(r"^(?:public |final |abstract |)*(class|interface) ([\w.$]+)"
                    r"(?: extends ([\w.$]+))?(?: implements ([\w.$, ]+))? \{")
MEM_RE = re.compile(r"^  (?:(?:public|private|protected|static|final|abstract|synchronized|native|transient|volatile)\s+)*"
                    r"([\w.$\[\]<>, ]+?)\s+([\w$<>]+)\(([^)]*)\)(?:;|\s*\{)?\s*$")
FLD_RE = re.compile(r"^  (?:(?:public|private|protected|static|final|transient|volatile)\s+)*"
                    r"([\w.$\[\]]+) ([\w$]+);\s*$")


def parse_signatures(text):
    """返回 cls -> {super, ifaces, methods[(name,desc_ret,desc_args)], fields[(type,name)]}"""
    table = {}
    cur = None
    for line in text.splitlines():
        m = CLS_RE.match(line)
        if m:
            name = m.group(2)
            cur = table.setdefault(name, {"super": m.group(3), "ifaces": [],
                                          "methods": [], "fields": [], "abstract":
                                          "abstract class" in line})
            if m.group(4):
                cur["ifaces"] = [s.strip() for s in m.group(4).split(",")]
            continue
        if cur is None:
            if line.strip() == "}":
                cur = None
            continue
        if line.strip() == "}":
            cur = None
            continue
        mm = MEM_RE.match(line)
        if mm:
            cur["methods"].append((mm.group(2), mm.group(1), mm.group(3)))
            continue
        cm = re.match(r"^  (?:public|private|protected)\s+([\w$]+)\(([^)]*)\)\s*;", line)
        if cm:  # 构造器行＝名与括号无空格，MEM_RE 不吃
            cur["methods"].append(("<init>", "", cm.group(2)))
            continue
        fm = FLD_RE.match(line)
        if fm:
            cur["fields"].append((fm.group(1), fm.group(2)))
    return table


def short_desc(args):
    return "(" + args + ")"


# ---------- javap -c 分段 ----------
def split_code_sections(text):
    secs = {}
    cur = None
    buf = []
    for line in text.splitlines():
        m = re.match(r"^(?:public|private|protected|static|final|abstract|synchronized|class|interface).*?([\w.$]+)(?:<[\w.$<>]+>)?\s*\{?\s*$", line)
        if re.match(r"^(Compiled from|\S.*class \S+.*\{)", line):
            nm = re.search(r"class ([\w.$]+)", line)
            if nm:
                if cur:
                    secs[cur] = "\n".join(buf)
                cur = nm.group(1)
                buf = []
            continue
        if cur:
            buf.append(line)
    if cur:
        secs[cur] = "\n".join(buf)
    return secs


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--jar", required=True)
    ap.add_argument("--sha1", required=True)
    ap.add_argument("--jdk8", required=True, help="JDK8 bin 目录")
    ap.add_argument("--family", default="g2", choices=["g1", "g2"])
    ap.add_argument("--gold", help="金标准 registry JSON（试验田对账）")
    ap.add_argument("--out", required=True)
    a = ap.parse_args()

    actual = sha1_of(a.jar)
    if actual != a.sha1.upper():
        print("SHA1 GATE FAIL: jar=%s expect=%s" % (actual, a.sha1.upper()))
        sys.exit(2)
    names = class_names(a.jar)
    sig_txt = javap(a.jdk8, a.jar, ["-p"], names)
    table = parse_signatures(sig_txt)
    code_txt = javap(a.jdk8, a.jar, ["-p", "-c"], names)
    secs = split_code_sections(code_txt)

    ev = []
    # ---- 层1/2/3/4：主类识别 ----
    cands = []
    for nm, c in table.items():
        if "run" not in [m[0] for m in c["methods"]]:
            continue
        body = secs.get(nm, "")
        lwjgl = len(re.findall(r"(?:Display|Keyboard|Mouse)\.", body))
        ldc = len(re.findall(r"ldc.*// String", body))
        key = len(re.findall(r"bipush[^\n]*\n[^\n]*isKeyDown", body))
        score = lwjgl + ldc // 4 + key * 3
        if a.family == "g1":
            applet = c["super"] and c["super"].endswith("Applet")
            score += 50 if applet else -100
        if lwjgl >= 5 or (a.family == "g1" and c["super"] and c["super"].endswith("Applet")):
            cands.append((score, nm, lwjgl, ldc, key))
    cands.sort(reverse=True)
    if not cands:
        print("NO MAIN CANDIDATE"); sys.exit(3)
    main_cls = cands[0][1]
    ev.append("主类候选（层2 LWJGL 面/层3 ldc/层4 keycode）：%s" %
              ["%s(lw=%d ldc=%d key=%d)" % (c[1], c[2], c[3], c[4]) for c in cands[:4]])

    # ---- 层5：控制器构造链（全 jar 扫 putfield 主类引用字段＝构造点可在外类，a1.1.2 活例；
    #      外类写＝javap 打 owner，本类写＝owner 省略，0630 活例，两形皆吃）----
    main_int = main_cls.replace(".", "/")
    site_re = re.compile(r"putfield\s+#\d+\s+// Field (?:([\w./$]+)\.)?([\w$]+):L([\w./$]+);")
    putfield_sites = defaultdict(list)  # base -> [(host_method, field, newcls, owner_cls)]
    cur_cls = cur_m = last_new = None
    for line in code_txt.splitlines():
        hm = re.match(r"^\S.*\b(?:class|interface) ([\w.$]+)", line)
        if hm:
            cur_cls = hm.group(1)
            last_new = None
            continue
        mm = re.match(r"^  (?:\w+ )*([\w$<>]+)\(([^)]*)\)", line)
        if mm:
            cur_m = mm.group(1) + "(" + mm.group(2).replace(" ", "") + ")"
            last_new = None
        nm = re.search(r"new\s+#\d+\s+// class ([\w./$]+)", line)
        if nm:
            last_new = nm.group(1).replace("/", ".")
        pm = site_re.search(line)
        if pm and last_new:
            owner = (pm.group(1) or cur_cls or "").replace("/", ".")
            if owner == main_cls:
                putfield_sites[pm.group(3).replace("/", ".")].append((cur_m, pm.group(2), last_new, cur_cls))
            last_new = None
    if not putfield_sites:
        print("NO CONTROLLER SITE"); sys.exit(3)
    # 基类候选＝jar 内真有子类的非 JDK 引用型（控制器基类形状；JDK 型字段写点剔噪），
    # 取站点最多者
    def has_subs(b):
        return [nm for nm, c in table.items() if c["super"] == b]

    cand = [b for b in putfield_sites if not b.startswith("java.") and has_subs(b)]
    if not cand:
        print("NO CONTROLLER SITE"); sys.exit(3)
    base = max(cand, key=lambda b: len(putfield_sites[b]))
    sites = putfield_sites[base]
    ctrl_field = sites[0][1]
    mc_fields = dict((n, t) for t, n in table[main_cls]["fields"])
    ev.append("控制器链（层5 全 jar）：base=%s 字段=%s 构造点=%s" %
              (base, ctrl_field, sorted(set("%s.%s" % (s[3], s[0]) for s in sites))))

    # ---- 子类集＋旗标（ctor 写 base 声明的 boolean 字段分 creat/surv；
    #      fieldref owner 可能是子类自身＝javac 解析面，按字段名∈基类 Z 字段集匹配）----
    subs = [nm for nm, c in table.items() if c["super"] == base]
    zfields = {f for t, f in (table[base]["fields"] if base in table else []) if t == "boolean"}
    flag = None
    creative = survival = None
    writes = {}
    for nm in subs:
        ctor_body = secs.get(nm, "")
        w = re.findall(r"iconst_([01])\s*\n\s*putfield\s+#\d+\s+// Field [\w./$]+\.([\w$]+):Z", ctor_body)
        for bit, fname in w:
            if fname in zfields:
                flag = "%s:Z" % fname
                writes.setdefault(nm, bit)
    for nm, bit in writes.items():
        if bit == "1" and creative is None:
            creative = nm
        elif bit == "0" and survival is None:
            survival = nm

    def new_count(cls):
        return len(re.findall(r"new\s+#\d+\s+// class %s\b" % re.escape(cls.replace(".", "/")), code_txt))

    if creative is None and subs:  # 兜底＝全 jar 无构造点的子类（创造控制器被删代的活形状）
        zero = [nm for nm in subs if new_count(nm) == 0]
        if len(zero) == 1:
            creative = zero[0]
            ev.append("creative 兜底（无构造点子类）：%s" % creative)
    if survival is None and creative:
        live = [nm for nm in subs if nm != creative and new_count(nm) > 0]
        survival = live[0] if live else None
    if flag is None and zfields and len(zfields) == 1:
        flag = list(zfields)[0] + ":Z"
        ev.append("旗标兜底（基类唯一 boolean 字段）：%s" % flag)
    ev.append("子类=%s 旗标=%s creative=%s survival=%s writes=%s" % (subs, flag, creative, survival, writes))

    # ---- 策略槽：ctor 死活 × 全 jar new 计数 ----
    ctor_desc = None
    if creative and creative in table:
        simple = creative.split(".")[-1]
        for m_name, ret, args in table[creative]["methods"]:
            if m_name == "<init>" or (m_name == simple and ret in ("public", "private", "protected")):
                ctor_desc = "(" + args.replace(" ", "") + ")"
    new_cnt = new_count(creative) if creative else 0
    if ctor_desc and new_cnt == 0:
        strategy = "reflectNewInstance+putfield"
    elif ctor_desc is None:
        strategy = "allocateInstance+manualFields"
    else:
        strategy = "new-direct"
    ev.append("策略槽：creativeCtor=%s new(全jar)=%d ⇒ %s" % (bool(ctor_desc), new_cnt, strategy))

    # ---- baseMcField：基类中主类型字段 ----
    base_mc = [f for t, f in table[base]["fields"] if t == main_cls] if base in table else []
    base_mc = ("%s:%s" % (base_mc[0], "L" + main_cls + ";")) if base_mc else None

    # ---- hudMethod：基类 ()Z 唯一 ----
    hud = [(n) for n, r, args in (table[base]["methods"] if base in table else []) if r == "boolean" and args == ""]
    hud = hud[0] + ":()Z" if len(hud) == 1 else None

    # ---- injectMethods：SP/MP 构造点宿主（主类法体 NEW→PUTFIELD 所在法）----
    inject = ["%s|%s" % (s[3], s[0]) for s in sites]

    # ---- 输出 ----
    derived = {
        "mainClass": main_cls,
        "controllerBase": base,
        "creativeClass": creative,
        "survivalClass": survival,
        "flagField": flag,
        "mainControllerField": ("%s:L%s;" % (ctrl_field, base)) if ctrl_field else None,
        "ctorDesc": ctor_desc,
        "strategy": strategy,
        "baseMcField": base_mc,
        "hudMethod": hud,
        "injectMethods": inject,
    }
    lines = ["# 4B 形状匹配器 draft（Weak 候选，命中≠事实）", "",
             "jar=%s sha1=%s family=%s" % (a.jar, actual, a.family), ""]
    lines += ["- " + e for e in ev]
    lines += ["", "## 推导面", "```json", __import__("json").dumps(derived, indent=1, ensure_ascii=False), "```"]

    if a.gold:
        gold = __import__("json").load(open(a.gold, encoding="utf-8"))["layers"]["L1"]
        lines += ["", "## 对账金标准（试验田）", ""]
        lines += ["| 槽 | 金标准 | 盲推导 | 判定 |", "|---|---|---|---|"]
        hit = tot = 0

        def norm(v):
            return v.replace("/", ".") if isinstance(v, str) else v

        for k in ["mainClass", "controllerBase", "creativeClass", "survivalClass",
                  "flagField", "mainControllerField", "ctorDesc", "strategy",
                  "baseMcField", "hudMethod"]:
            g = norm(gold.get(k))
            d = norm(derived.get(k))
            if g is None:
                continue
            if k == "mainClass":
                ok = d and (g == d or d.split("$")[0].endswith(g.split(".")[-1]))
            elif k in ("flagField", "hudMethod", "strategy"):
                ok = d == g
            elif k == "ctorDesc":
                ok = d and g and d.strip("(L;)V") == g.strip("(L;)V")
            else:
                ok = d and d.split(".")[-1] == g.split(".")[-1].split("$")[0]
            hit += 1 if ok else 0
            tot += 1
            lines.append("| %s | %s | %s | %s |" % (k, g, d, "HIT" if ok else "MISS"))
        lines.append("")
        lines.append("**主面命中 %d/%d**" % (hit, tot))
    with open(a.out, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print("\n".join(lines[-4:]))
    print("wrote", a.out)


if __name__ == "__main__":
    main()
