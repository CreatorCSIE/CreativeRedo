#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Phase 4A 锚表编译器：tiny v2（official→named）＋javap 结构断言 → 候选锚槽分级。

纪律＝docs/architecture/phase4-demojification.md：
  F2 闸门：jar 实算 SHA1 与锚表/钉值对不上＝拒绝产表。
  F5/F6：tiny 命中≠事实——每槽必过 javap 断言；tiny 缺目＝结构兜底（声明面 desc 唯一
         ＋形状消歧）出 Weak 候选；失败分级 Weak/Unresolved，不强钉。
  F7：输出＝draft（候选＋分级＋证据行），转正须人工。
  F10：reconcile 模式——对九锚金标准逐字段 diff（G2 六锚期望 diff=0）。

用法：
  自测（4A-0 列表制式）：
    python anchor_compiler.py --jar <path> --sha1 <hex> --tiny <client.tiny> \
        --slots <slotSpec.json> [--out draft.json]
  对账（4A-1 dict 制式，jar/tiny 从 corpus.json＋锚表自解析）：
    python anchor_compiler.py --reconcile --gold <registry json> --slots <slots/*.json> \
        [--out drafts/<v>.md]
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile

JAVAP = r"C:\Program Files\Java\jdk1.8.0_202\bin\javap.exe"
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
JARDIR = os.path.join(os.environ.get("APPDATA", ""), ".betacraft", "versions")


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
JAVA_BASE = {v: k for k, v in BASE_TYPES.items()}


def _tok_to_desc(tok):
    """javap 类型 token（java 源形）→ JVM desc。"""
    arr = 0
    while tok.endswith("[]"):
        arr += 1
        tok = tok[:-2]
    if tok in BASE_TYPES:
        return "[" * arr + BASE_TYPES[tok]
    return "[" * arr + "L" + tok.replace(".", "/") + ";"


def _args_to_desc(s):
    if not s.strip():
        return ""
    return "".join(_tok_to_desc(t) for t in s.split(", "))


MODS = r"(?:(?:public|protected|private|static|final|abstract|synchronized|native|transient|volatile|strictfp)\s+)*"
RE_CLASS = re.compile(r"^(?:%s)(?:class|interface)\s+([\w.$]+)(?:\s+extends\s+([\w.$]+))?" % MODS)
RE_FIELD = re.compile(r"^  %s([\w.$]+(?:\[\])*)\s+(\w+);\s*$" % MODS)
RE_METHOD = re.compile(r"^  %s([\w.$]+(?:\[\])*)\s+([\w$]+)\(([^)]*)\);\s*$" % MODS)
MOD_WORDS = {"public", "protected", "private", "static", "final", "abstract",
             "synchronized", "native", "transient", "volatile", "strictfp"}


def _parse_member(m, simple):
    """RE_METHOD 命中 → (name, desc)。构造器行 javap 印作 `public bt(aw);`（默认包）——
    回溯形 group1＝修饰词；全限定名构造器行由 RE_CTOR 支处理。类简名与法名同字
    （如 a/e 的 e(float)）不是构造器——仅在 group1＝修饰词时才映射 <init>。"""
    t = m.group(1)
    if t in MOD_WORDS:
        if m.group(2) != simple:
            return None
        return ("<init>", "(" + _args_to_desc(m.group(3)) + ")V")
    return (m.group(2), "(" + _args_to_desc(m.group(3)) + ")" + _tok_to_desc(t))


RE_CTOR = re.compile(r"^  %s([\w.$]+)\(([^)]*)\);\s*$" % MODS)  # 全限定构造器行：类型即名（无空格分段）


class Decl:
    """javap -p 文本解析：声明面字段/方法（JVM desc）。"""

    def __init__(self, text, simple):
        self.fields = []   # [(name, desc)]
        self.methods = []  # [(name, desc)]
        if text is None:
            return
        for line in text.splitlines():
            m = RE_FIELD.match(line)
            if m:
                self.fields.append((m.group(2), _tok_to_desc(m.group(1))))
                continue
            m = RE_METHOD.match(line)
            if not m:
                mc = RE_CTOR.match(line)
                if mc and mc.group(1).split(".")[-1] == simple:
                    self.methods.append(("<init>", "(" + _args_to_desc(mc.group(2)) + ")V"))
                continue
            pm = _parse_member(m, simple)
            if pm:
                self.methods.append(pm)


class Javap:
    """javap -p/-c 包装（classpath 直读 jar），按类缓存。"""

    def __init__(self, jar):
        self.jar = jar
        self._sig = {}
        self._code = {}
        self._decl = {}
        self._bodies = {}

    def _run(self, extra, cls):
        r = subprocess.run([JAVAP, "-p"] + extra + ["-classpath", self.jar, cls.replace("/", ".")],
                           capture_output=True, text=True, encoding="utf-8", errors="replace")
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
        return m.group(1).replace(".", "/") if m else None

    def decl(self, cls):
        if cls not in self._decl:
            self._decl[cls] = Decl(self.sig(cls), cls.split("/")[-1])
        return self._decl[cls]

    def bodies(self, cls):
        """javap -c 文本 → {(name, desc): 法体文本}。"""
        if cls not in self._bodies:
            out = {}
            txt = self.code(cls) or ""
            simple = cls.split("/")[-1]
            cur = None
            buf = []
            for line in txt.splitlines():
                m = RE_METHOD.match(line)
                if m and _parse_member(m, simple):
                    if cur:
                        out[cur] = "\n".join(buf)
                    cur = _parse_member(m, simple)
                    buf = []
                    continue
                mc = RE_CTOR.match(line)
                if mc and mc.group(1).split(".")[-1] == simple:
                    if cur:
                        out[cur] = "\n".join(buf)
                    cur = ("<init>", "(" + _args_to_desc(mc.group(2)) + ")V")
                    buf = []
                    continue
                if cur and (RE_FIELD.match(line) or RE_CLASS.match(line)):
                    out[cur] = "\n".join(buf)
                    cur = None
                    buf = []
                    continue
                if cur:
                    buf.append(line)
            if cur:
                out[cur] = "\n".join(buf)
            self._bodies[cls] = out
        return self._bodies[cls]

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
    m = re.search(arg["pattern"], txt, re.M)
    return m is not None, "形状 %s 命中=%s" % (arg["pattern"][:40], m is not None)


ASSERTS = {"classExists": a_class_exists, "noInit": a_no_init,
           "field": a_field, "method": a_method, "shape": a_shape}


def named_desc_to_obf(tiny, d):
    """把声明面（named 类引用）的 desc 翻译成 tiny/jar 侧（obf）desc。"""
    if d is None:
        return None

    def rep(m):
        n = m.group(1)
        return "L" + tiny.named2obf.get(n, n) + ";"
    return re.sub(r"L([\w/$]+);", rep, d)


# ---- 结构兜底（tiny 缺目时的声明面解析，F5/F6/F7：命中＝Weak 候选） ----

def fb_field(jv, owner_obf, desc_obf):
    """owner 沿超类链查 desc 唯一字段；唯一＝候选名，否则 None。"""
    cls, seen = owner_obf, 0
    while cls and seen < 10:
        hits = [n for n, d in jv.decl(cls).fields if d == desc_obf]
        if len(hits) == 1:
            return hits[0], cls, "兜底：声明面 desc 唯一（%s）" % cls
        if len(hits) > 1:
            return None, None, "兜底失败：%s 上 desc=%s 多义 %s" % (cls, desc_obf, hits)
        cls = jv.superclass(cls)
        seen += 1
    return None, None, "兜底失败：链上无 desc=%s 唯一字段" % desc_obf


def fb_method(jv, owner_obf, desc_obf, name=None, shape=None):
    """owner 声明面按 desc（可选 name/shape 消歧）查方法。"""
    cands = [(n, d) for n, d in jv.decl(owner_obf).methods if d == desc_obf and (name is None or n == name)]
    if len(cands) > 1 and shape:
        bods = jv.bodies(owner_obf)
        cands = [c for c in cands if re.search(shape, bods.get(c, ""), re.M)]
    if len(cands) == 1:
        return cands[0][0], "兜底：声明面唯一%s" % ("＋形状消歧" if shape else "")
    return None, None, "兜底失败：desc=%s 候选=%s" % (desc_obf, cands)


def scan_instanceof(jar, targets):
    """全 jar javap -c 复扫：targets={key:(obfTarget, scopeObf|None)} → {key:count}。
    javap 类注释用内部名（斜杠），一并容忍点形。"""
    names = [n[:-6].replace("/", ".") for n in zipfile.ZipFile(jar).namelist()
             if n.endswith(".class")]

    def dual(name):
        return "[./]".join(re.escape(p) for p in name.split("/"))
    pats = {k: (re.compile(r"instanceof\s+#\d+\s+// class %s$" % dual(t)),
                (s.replace("/", ".") if s else None)) for k, (t, s) in targets.items()}
    counts = {k: 0 for k in targets}
    cur = None
    for i in range(0, len(names), 60):
        chunk = names[i:i + 60]
        r = subprocess.run([JAVAP, "-p", "-c", "-classpath", jar] + chunk,
                           capture_output=True, text=True, encoding="utf-8", errors="replace")
        for line in r.stdout.splitlines():
            m = RE_CLASS.match(line)
            if m:
                cur = m.group(1)
                continue
            for k, (p, scope) in pats.items():
                if p.search(line) and (scope is None or cur == scope):
                    counts[k] += 1
    return counts


# ---- reconcile 槽解析（dict 制式 slotSpec） ----

def gold_get(root, path):
    cur = root
    for seg in path.split("."):
        m = re.match(r"(\w+)\[(\d+)\]$", seg)
        if m:
            cur = cur[m.group(1)][int(m.group(2))]
        else:
            cur = cur[seg]
    return cur


def norm_gold(kind, v):
    if kind in ("field", "fieldTriple", "fieldDot", "methodShort") and isinstance(v, str):
        return v.split("=null")[0]
    return v


def resolve_slot(tiny, jv, s, jar):
    """单槽解析 → dict(tier, value, source, evidence[])。"""
    kind = s["kind"]
    evi = []
    if kind == "manual":
        return {"tier": "manual", "value": None, "source": s.get("reason", ""), "evidence": evi}

    if kind == "count":
        tg = {}
        for key, t in s["targets"].items():
            obf = tiny.named2obf.get(t["namedClass"])
            if obf is None:
                return {"tier": "Unresolved", "value": None, "source": "tiny",
                        "evidence": ["count 目标无 tiny 类锚：%s" % t["namedClass"]]}
            within = tiny.named2obf.get(t["within"]) if t.get("within") else None
            tg[key] = (obf, within)
        counts = scan_instanceof(jar, tg)
        return {"tier": "Weak", "value": counts, "source": "全jar复扫",
                "evidence": ["instanceof 复扫 %s（计数面＝形状级证据，人工终审）" % counts]}

    if kind == "classMap":
        out, ok = {}, True
        for key, named in s["targets"].items():
            obf = tiny.named2obf.get(named)
            if obf is None:
                ok = False
                evi.append("map[%s]=%s tiny 无类锚" % (key, named))
            else:
                out[key] = obf
        return {"tier": "Exact" if ok else "Unresolved", "value": out if ok else None,
                "source": "tiny", "evidence": evi}

    if kind == "externalMethod":
        owner, name, desc = s["owner"], s["name"], s["desc"]
        present = jv.sig(owner) is not None
        ok = present and jv.has_method(owner, name, desc)
        tier = "Exact" if ok else ("Weak" if not present else "Unresolved")
        return {"tier": tier,
                "value": "%s|%s|%s" % (owner, name, desc), "source": "外部直钉",
                "evidence": ["类在 jar=%s 声明面=%s（外部依赖面不可核＝Weak，引用侧由 shape 断言核）" % (present, ok)]}

    named_cls = s["namedClass"]

    obf_cls = tiny.named2obf.get(named_cls)
    if obf_cls is None:
        return {"tier": "Unresolved", "value": None, "source": "tiny",
                "evidence": ["tiny 无类锚 %s" % named_cls]}

    if kind == "class":
        ok = jv.sig(obf_cls) is not None
        return {"tier": "Exact" if ok else "Weak", "value": obf_cls, "source": "tiny",
                "evidence": ["classExists=%s" % ok]}

    if kind in ("ctorBool",):
        desc = named_desc_to_obf(tiny, s["desc"])
        alive = any(n == "<init>" and d == desc for n, d in jv.decl(obf_cls).methods)
        return {"tier": "Weak", "value": alive, "source": "javap 声明面",
                "evidence": ["<init>%s 声明在 %s=%s" % (desc, obf_cls, alive)]}

    if kind == "ctorDesc":
        # 纯 desc 翻译面（剥构造器代 ctor 不在声明面，签名仍可从类锚翻译复现）
        desc = named_desc_to_obf(tiny, s["desc"])
        alive = any(n == "<init>" and d == desc for n, d in jv.decl(obf_cls).methods)
        return {"tier": "Exact", "value": desc, "source": "tiny 类锚翻译",
                "evidence": ["named desc → %s；声明面存在=%s" % (desc, alive)]}
    if kind == "ctor":
        desc = named_desc_to_obf(tiny, s["desc"])
        alive = any(n == "<init>" and d == desc for n, d in jv.decl(obf_cls).methods)
        if not alive:
            return {"tier": "Unresolved", "value": None, "source": "javap 声明面",
                    "evidence": ["<init>%s 未在 %s 声明面命中" % (desc, obf_cls)]}
        return {"tier": "Weak", "value": "%s|<init>|%s" % (obf_cls, desc), "source": "javap 声明面",
                "evidence": ["ctor %s.%s 声明面命中" % (obf_cls, desc)]}

    # field / fieldTriple / fieldDot / method / methodShort
    name = s["named"]
    desc = named_desc_to_obf(tiny, s.get("desc"))
    shape = None
    for a in s.get("asserts", []):
        if isinstance(a, dict) and a.get("type") == "shape":
            shape = a["pattern"]
    source = "tiny"
    if kind in ("field", "fieldTriple", "fieldDot"):
        hit = tiny.field_by_named.get((named_cls, name, desc)) or \
            tiny.field_by_named.get((named_cls, name, s.get("desc")))
        if hit:
            owner, obf = hit
            tier = "Exact"
        else:
            source = "兜底"
            obf, owner, msg = fb_field(jv, obf_cls, desc)
            evi.append(msg)
            if obf is None:
                return {"tier": "Unresolved", "value": None, "source": source, "evidence": evi}
            tier = "Weak"
        val = "%s:%s" % (obf, desc)
        if kind == "fieldTriple":
            # owner 面＝锚表查询类（金标准制式，声明类可在其父链——fieldOf 层级遍历实证）
            val = "%s|%s" % (obf_cls if source == "兜底" else owner, val)
        if kind == "fieldDot":
            val = "%s.%s" % (obf_cls if source == "兜底" else owner, val)
        return {"tier": tier, "value": val, "source": source, "evidence": evi}

    # method 面
    hit = tiny.method_by_named.get((named_cls, name, desc)) or \
        tiny.method_by_named.get((named_cls, name, s.get("desc")))
    if hit:
        owner, obf = hit
        tier = "Exact"
        if shape:  # F6：tiny 命中也要过形状体核——法体不含期望形状＝tiny 漂移
            body = jv.bodies(owner).get((obf, desc), "")
            if not re.search(shape, body, re.M):
                got = fb_method(jv, owner, desc, shape=shape)
                alt = None if (isinstance(got, tuple) and got[0] is None) else got[0]
                evi.append("tiny 漂移：named 命中=%s 但法体不含期望形状%s" %
                           (obf, "→兜底=%s（F6 活例，人工终审）" % alt if alt else ""))
                if alt:
                    obf, tier, source = alt, "Weak", "漂移兜底"
                else:
                    tier = "Weak"
    else:
        source = "兜底"
        got = fb_method(jv, obf_cls, desc, shape=shape)
        if isinstance(got, tuple) and got[0] is None:
            return {"tier": "Unresolved", "value": None, "source": source, "evidence": evi + [got[2]]}
        obf, msg = got
        owner = obf_cls
        evi.append(msg)
        tier = "Weak"
    if kind == "methodShort":
        val = "%s:%s" % (obf, desc)
    else:
        val = "%s|%s|%s" % (owner, obf, desc)
    return {"tier": tier, "value": val, "source": source, "evidence": evi}


def reconcile(gold_path, spec_path, out_md=None):
    with open(spec_path, encoding="utf-8") as f:
        spec = json.load(f)
    gold = None
    if gold_path and gold_path != "-":
        with open(gold_path, encoding="utf-8") as f:
            gold = json.load(f)
    ver = spec["version"] if gold is None else gold["version"]
    jar_name = spec.get("jarFile") if gold is None else gold["jarFile"]
    jar = os.path.join(JARDIR, jar_name)
    if not os.path.exists(jar):
        print("GATE FAIL: jar 缺件 %s" % jar)
        return 2
    real = sha1_of(jar)
    if gold is not None and real != gold["jarSha1"].upper():
        print("GATE FAIL: sha1 %s != %s（F2：对不上按不存在处理）" % (real, gold["jarSha1"].upper()))
        return 2
    if gold is None and spec.get("sha1") and real != spec["sha1"].upper():
        print("GATE FAIL: sha1 %s != %s（F2 draft 钉值）" % (real, spec["sha1"].upper()))
        return 2
    # F1：corpus.json 登记行给 tiny（未登记/缺件＝无 tiny → 全 Unresolved）
    tiny_path = None
    with open(os.path.join(HERE, "corpus.json"), encoding="utf-8") as f:
        corpus = json.load(f)
    for e in corpus["entries"]:
        if e["indexId"] == ver and e.get("tiny"):
            tiny_path = os.path.join(REPO, "..", "minecraft-verification-analysis", e["tiny"])
            tiny_path = os.path.abspath(tiny_path)
            break
    jv = Javap(jar)
    tiny = TinyMap(tiny_path) if tiny_path and os.path.exists(tiny_path) else None
    rows, n_diff, n_exact, n_weak, n_unres, n_manual = [], 0, 0, 0, 0, 0
    for s in spec["slots"]:
        if tiny is None and s["kind"] != "manual":
            r = {"tier": "Unresolved", "value": None, "source": "tiny 缺件", "evidence": ["F1/F6：语料无 client.tiny"]}
        else:
            r = resolve_slot(tiny, jv, s, jar)
        match = ""
        if gold is not None and r["tier"] not in ("manual", "Unresolved"):
            try:
                g = norm_gold(s["kind"], gold_get(gold, s["jsonPath"]))
            except KeyError:
                g = None
                match = "SPEC-ERR: 金标准无该路径"
            if not match:
                match = "OK" if r["value"] == g else "DIFF: gold=%s" % g
            if match != "OK":
                n_diff += 1
        if r["tier"] == "Exact":
            n_exact += 1
        elif r["tier"] == "Weak":
            n_weak += 1
        elif r["tier"] == "Unresolved":
            n_unres += 1
        else:
            n_manual += 1
        named = s.get("namedClass", "")
        if s.get("named"):
            named += "#" + s["named"]
        rows.append((s["jsonPath"], s["kind"], named, r["tier"], r["source"],
                     r["value"], match, s.get("note", ""), r["evidence"]))
    # 报告
    lines = ["# %s draft — %s" % ("reconcile" if gold else "routeA", ver), "",
             "jar=%s sha1=%s（F2 对榫 OK）｜tiny=%s" % (jar_name, real,
                                                        tiny_path or "（缺件→全 Unresolved）"),
             "", "| jsonPath | kind | named 锚 | tier | 来源 | 机器值 | 对账 | 备注/证据 |",
             "|---|---|---|---|---|---|---|---|"]
    for jp, k, nm, tier, src, val, match, note, evi in rows:
        lines.append("| %s | %s | %s | %s | %s | %s | %s | %s |" %
                     (jp, k, nm, tier, src, val, match, (note + "; " if note else "") + "; ".join(evi)))
    lines += ["", "summary: exact=%d weak=%d unresolved=%d manual=%d diff=%d" %
              (n_exact, n_weak, n_unres, n_manual, n_diff)]
    report = "\n".join(lines)
    if out_md:
        os.makedirs(os.path.dirname(out_md), exist_ok=True)
        with open(out_md, "w", encoding="utf-8") as f:
            f.write(report + "\n")
    print("[%s] exact=%d weak=%d unresolved=%d manual=%d diff=%d%s" %
          (ver, n_exact, n_weak, n_unres, n_manual, n_diff,
           "" if out_md else "\n" + report))
    return 0 if n_diff == 0 else 1


# ---- 自测模式（4A-0 列表制式，保留原行为） ----

def compile_slots(tiny, jv, spec):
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


def main_selftest(a):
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


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--jar")
    ap.add_argument("--sha1")
    ap.add_argument("--tiny")
    ap.add_argument("--slots", required=True)
    ap.add_argument("--out")
    ap.add_argument("--reconcile", action="store_true")
    ap.add_argument("--gold", default="-")
    a = ap.parse_args()
    if a.reconcile or not a.jar:
        return reconcile(a.gold, a.slots, a.out)
    return main_selftest(a)


if __name__ == "__main__":
    sys.exit(main())
