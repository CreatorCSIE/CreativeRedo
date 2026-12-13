#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Phase 4A 锚表编译器骨架：tiny v2（official→named）＋javap 结构断言 → 候选锚槽分级。

纪律＝docs/architecture/phase4-demojification.md：
  F2 闸门：--jar 与 --sha1 双验，对不上拒绝产表。
  F5/F6：tiny 命中≠事实——每槽必过 javap 断言；失败分级 Weak/Unresolved，不强钉。
  F7：输出＝draft（候选＋分级＋证据行），转正须人工。
用法：
  python anchor_compiler.py --jar <path> --sha1 <hex> --tiny <client.tiny> \
      --slots <slotSpec.json> [--out draft.json]
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys

JAVAP = r"C:\Program Files\Java\jdk1.8.0_202\bin\javap.exe"


class GateError(Exception):
    pass


def sha1_of(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for blk in iter(lambda: f.read(1 << 20), b""):
            h.update(blk)
    return h.hexdigest().upper()


class TinyMap:
    """tiny v2 两列（official, named）：类/字段/方法双向索引。"""

    def __init__(self, path):
        self.obf2named = {}
        self.named2obf = {}
        # (namedClass, namedName, desc) -> obfName；(obfClass,...) 反查同表
        self.field_by_named = {}
        self.method_by_named = {}
        self.field_by_obf = {}
        self.method_by_obf = {}
        cur_obf = cur_named = None
        with open(path, encoding="utf-8") as f:
            head = f.readline().rstrip("\n").split("\t")
            if head[0] != "tiny" or head[1] != "2":
                raise GateError("not tiny v2: %s" % path)
            for line in f:
                line = line.rstrip("\n")
                if not line:
                    continue
                if not line.startswith("\t"):
                    p = line.split("\t")
                    if p[0] == "c" and len(p) >= 3:
                        cur_obf, cur_named = p[1], p[2]
                        self.obf2named[cur_obf] = cur_named
                        self.named2obf[cur_named] = cur_obf
                    continue
                p = line.split("\t")
                # 成员行以 \t 开头：split 后 p=["", "f"/"m", desc, obf, named]
                if len(p) < 5 or p[1] == "":
                    continue
                kind, desc, obf, named = p[1], p[2], p[3], p[4]
                if kind == "f":
                    self.field_by_named[(cur_named, named, desc)] = (cur_obf, obf)
                    self.field_by_obf[(cur_obf, obf, desc)] = (cur_named, named)
                elif kind == "m":
                    self.method_by_named[(cur_named, named, desc)] = (cur_obf, obf)
                    self.method_by_obf[(cur_obf, obf, desc)] = (cur_named, named)


BASE_TYPES = {"void": "V", "int": "I", "long": "J", "float": "F", "double": "D",
              "boolean": "Z", "byte": "B", "char": "C", "short": "S"}


class Javap:
    """javap -p/-c 包装（classpath 直读 jar），按类缓存。"""

    def __init__(self, jar):
        self.jar = jar
        self._sig = {}
        self._code = {}

    def _run(self, extra, cls):
        r = subprocess.run([JAVAP, "-p"] + extra + ["-classpath", self.jar, cls.replace("/", ".")],
                           capture_output=True, text=True)
        if r.returncode != 0:
            return None
        return r.stdout

    def sig(self, cls):
        if cls not in self._sig:
            self._sig[cls] = self._run([], cls)
        return self._sig[cls]

    def code(self, cls):
        if cls not in self._code:
            self._code[cls] = self._run(["-c"], cls)
        return self._code[cls]

    def superclass(self, cls):
        m = re.search(r"class [^\s]+ extends ([\w.$/]+)", self.sig(cls) or "")
        return m.group(1) if m else None

    def has_field(self, cls, name, desc):
        """沿超类链查字段（冒烟 fieldExists 同款语义）。返回命中类或 None。"""
        want = _desc_to_jtype(desc)
        seen = 0
        while cls and seen < 10:
            txt = self.sig(cls)
            if txt and re.search(r"^\s+.*\b%s;" % re.escape(name), txt, re.M):
                if want and want in txt:
                    return cls
            cls = self.superclass(cls)
            seen += 1
        return None

    def has_method(self, cls, name, desc):
        """本类声明面查方法（不沿链——构造器死活/法体宿主都钉声明类）。"""
        txt = self.sig(cls)
        if not txt:
            return False
        args, ret = _split_desc(desc)
        jargs = ", ".join(_desc_to_jtype(a) for a in args)
        return re.search(r"^\s+.*\b%s\(%s\);" % (re.escape(name), re.escape(jargs).replace("\\ ", " "))
                         if jargs else
                         r"^\s+.*\b%s\(\);" % re.escape(name), txt, re.M) is not None

    def ctor_dead(self, cls):
        """类体无 <init>＝构造器被剥（creativeCtor=false 形）。"""
        txt = self.sig(cls)
        return txt is not None and "<init>" not in txt and not re.search(
            r"^\s+public %s\(" % re.escape(cls.split("/")[-1]), txt, re.M)


def _desc_to_jtype(d):
    if d.startswith("L") and d.endswith(";"):
        return d[1:-1].replace("/", ".")
    if d.startswith("["):
        return _desc_to_jtype(d[1:]) + "[]"
    for k, v in BASE_TYPES.items():
        if v == d:
            return k
    return d


def _split_desc(desc):
    args, i = [], desc.index(")") + 1
    s = desc[1:desc.index(")")]
    while s:
        if s[0] == "L":
            e = s.index(";") + 1
            args.append(s[:e]); s = s[e:]
        elif s[0] == "[":
            e = 0
            while s[e] == "[":
                e += 1
            if s[e] == "L":
                e = s.index(";") + 1
            else:
                e += 1
            args.append(s[:e]); s = s[e:]
        else:
            args.append(s[0]); s = s[1:]
    return args, desc[i:]


# ---- 断言模板（共享时代面；逐版 override 在 slotSpec.asserts 里加参） ----

def a_class_exists(jv, obf, arg):
    return jv.sig(obf) is not None, "javap 类存在=%s" % (jv.sig(obf) is not None)


def a_no_init(jv, obf, arg):
    ok = jv.ctor_dead(obf)
    return ok, "构造器死活：无<init>=%s" % ok


def a_field(jv, obf, arg):
    owner = arg.get("ownerObf") or obf
    hit = jv.has_field(owner, arg["name"], arg["desc"])
    return hit is not None, "字段 %s.%s:%s 命中类=%s" % (owner, arg["name"], arg["desc"], hit)


def a_method(jv, obf, arg):
    owner = arg.get("ownerObf") or obf
    ok = jv.has_method(owner, arg["name"], arg["desc"])
    return ok, "方法 %s.%s%s 声明面=%s" % (owner, arg["name"], arg["desc"], ok)


def a_shape(jv, obf, arg):
    """指令形状正则（javap -c 文本）：pattern 命中＝过。"""
    txt = jv.code(obf) or ""
    m = re.search(arg["pattern"], txt)
    return m is not None, "形状 %s 命中=%s" % (arg["pattern"][:40], m is not None)


ASSERTS = {"classExists": a_class_exists, "noInit": a_no_init,
           "field": a_field, "method": a_method, "shape": a_shape}


def named_desc_to_obf(tiny, d):
    """把声明面（named 类引用）的 desc 翻译成 tiny/jar 侧（obf）desc。"""
    def rep(m):
        n = m.group(1)
        return "L" + tiny.named2obf.get(n, n) + ";"
    return re.sub(r"L([\w/$]+);", rep, d)


def compile_slots(tiny, jv, spec):
    """slotSpec=[{jsonPath, kind, namedClass, named, desc?, asserts[]}] → draft 槽结果。"""
    out = []
    for s in spec:
        rec = {"jsonPath": s["jsonPath"], "named": "%s#%s" % (s.get("namedClass"), s.get("named", ""))}
        tier, evi = None, []
        desc_obf = None
        if s["kind"] == "class":
            obf = tiny.named2obf.get(s["namedClass"])
        else:
            table = tiny.field_by_named if s["kind"] == "field" else tiny.method_by_named
            d_named = s.get("desc", "")
            desc_obf = named_desc_to_obf(tiny, d_named)
            hit = table.get((s["namedClass"], s["named"], d_named)) or \
                table.get((s["namedClass"], s["named"], desc_obf))
            obf = hit[1] if hit else None
            rec["ownerObf"] = hit[0] if hit else None
        rec["obf"] = obf
        if obf is None:
            tier, evi = "Unresolved", ["tiny 无该 named 锚"]
        else:
            tier = "Exact"
            owner = rec.get("ownerObf") or obf
            defaults = {"name": obf, "desc": desc_obf or s.get("desc"), "ownerObf": owner}
            for a in s.get("asserts", []):
                fn = ASSERTS.get(a["type"])
                if fn is None:
                    tier, evi = "Weak", evi + ["未知断言 %s" % a["type"]]
                    break
                ok, msg = fn(jv, owner, {**defaults, **a})
                evi.append(msg)
                if not ok:
                    tier = "Weak"
            exp = s.get("expectObf")
            if exp and obf != exp:
                tier, evi = "Weak", evi + ["expectObf 不符：%s≠%s" % (obf, exp)]
            expo = s.get("expectOwner")
            if expo and rec.get("ownerObf") and rec["ownerObf"] != expo:
                tier, evi = "Weak", evi + ["expectOwner 不符：%s≠%s" % (rec["ownerObf"], expo)]
        rec["tier"], rec["evidence"] = tier, evi
        out.append(rec)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--jar", required=True)
    ap.add_argument("--sha1", required=True)
    ap.add_argument("--tiny", required=True)
    ap.add_argument("--slots", required=True)
    ap.add_argument("--out")
    a = ap.parse_args()
    real = sha1_of(a.jar)
    if real != a.sha1.upper():
        print("GATE FAIL: sha1 %s != %s（F2：对不上按不存在处理）" % (real, a.sha1.upper()))
        return 2
    tiny = TinyMap(a.tiny)
    jv = Javap(a.jar)
    with open(a.slots, encoding="utf-8") as f:
        spec = json.load(f)
    draft = compile_slots(tiny, jv, spec)
    for d in draft:
        print("%-28s %-10s obf=%-28s %s" % (d["jsonPath"], d["tier"], d.get("obf"), "; ".join(d["evidence"])))
    n = sum(1 for d in draft if d["tier"] == "Exact")
    print("exact=%d/%d" % (n, len(draft)))
    if a.out:
        with open(a.out, "w", encoding="utf-8") as f:
            json.dump({"jar": os.path.basename(a.jar), "sha1": real, "slots": draft}, f,
                      ensure_ascii=False, indent=1)
    return 0 if n == len(draft) else 1


if __name__ == "__main__":
    sys.exit(main())
