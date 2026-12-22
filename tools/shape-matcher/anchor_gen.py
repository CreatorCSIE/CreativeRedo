#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""5F-0a 钉锚生成器 v2（spec phase5f §1）——非盘面全键盲推导。

输入＝jar＋SHA1 闸门；零映射依赖（不用 tiny/named，只用字节码形状）。
键组＝L1 全键（复用 4B v1 主类/控制器五层判据）＋ HURT/免伤 ＋ TARGET/click
      ＋ wear ＋ placeRefs ＋ flyRefs（5C-2 手工判据全代码化）
      ＋ L2 盘键组 rebuild 形（5F-0b group_P：pickerBase/display/retarget/库存链/图标链/
        供源/光照/纹理通道全键盲推导；newScreen 壳族指认＝转正批手工，L3 容器面不产）
      ＋ L2 盘键组 container 形（5I group_Q：Indev 0124+ 容器代 containerRefs 键组盲推导，
        判据母本＝0130/0223 金标准逐键对账；group_P 未产 L2 方跑，核心链任一环歧义＝整层不登）
      ＋ L2 盘键组 Beta 容器形（5N group_R：--beta-shape 开关制，b1.0～b1.6.5 段 containerRefs
        键组盲推导，判据母本＝b1.6.6 金标准逐键对账；G 无 List＋Container 基类面＋carried
        方法面＋guiFields 八键＋渲染 helper 族＝形漂移六条全中方可产层）。

验收门＝--gold 对账：对已登记 11 金标准靶逐键 diff，
  MISSING（金有gen无）/DIFF（值不等）＝FAIL（修判据）；
  EXTRA（gen有金无）＝须命中白名单（金标准侧「零织入/原生豁免」裁定在册）否则 FAIL。
转正件仍走 AnchorSmokeTest 全键门＋族内抽查窗（spec §5 改判三件套）。
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import sys
import zipfile
from collections import defaultdict

BATCH = 60

PRIM = {"void": "V", "int": "I", "boolean": "Z", "float": "F", "double": "D",
        "long": "J", "byte": "B", "short": "S", "char": "C"}


def sha1_of(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest().upper()


def javap(jdk8, jar, args, names):
    out = []
    exe = str(jdk8) + "/javap.exe" if sys.platform == "win32" else str(jdk8) + "/javap"
    for i in range(0, len(names), BATCH):
        chunk = names[i:i + BATCH]
        p = subprocess.run([exe, "-cp", jar] + args + chunk,
                           capture_output=True, text=True, errors="replace")
        out.append(p.stdout)
    return "\n".join(out)


def class_names(jar):
    with zipfile.ZipFile(jar) as z:
        return [n[:-6].replace("/", ".") for n in z.namelist() if n.endswith(".class")]


def jvm_type(tok):
    tok = tok.strip()
    if not tok:
        return "V"
    arr = 0
    while tok.endswith("[]"):
        arr += 1
        tok = tok[:-2]
    if tok in PRIM:
        base = PRIM[tok]
    else:
        base = "L" + tok.replace(".", "/").replace("$", "/$") + ";"
    return "[" * arr + base


def args_to_desc(argstr):
    if not argstr.strip():
        return ""
    parts, depth, buf = [], 0, ""
    for ch in argstr:
        if ch == "<":
            depth += 1
        if ch == ">" and depth:
            depth -= 1
        if ch == "," and depth == 0:
            parts.append(buf)
            buf = ""
        else:
            buf += ch
    parts.append(buf)
    # 泛型擦除
    parts = [re.sub(r"<.*>", "", p).strip() for p in parts]
    return "".join(jvm_type(p) for p in parts if p)


# ---------- 全量解析：javap -p -c → cls -> {sig, fields, methods{name+desc: body}} ----------
CLS_RE = re.compile(r"^(?:public |final |abstract |)*(class|interface) ([\w.$]+)"
                    r"(?: extends ([\w.$]+))?(?: implements ([\w.$, ]+))? \{")
FLD_RE = re.compile(r"^  ((?:(?:public|private|protected|static|final|transient|volatile)\s+)*)"
                    r"([\w.$\[\]<>, ]+?)\s+([\w$]+);\s*$")
MTH_RE = re.compile(r"^  ((?:(?:public|private|protected|static|final|synchronized|abstract|native|bridge)\s+)*)"
                    r"(?:([\w.$\[\]<>, ]+)\s+)?([\w.$<>]+)\(([^)]*)\)\s*;\s*$")


def parse_all(code_text):
    """返回 cls -> {super, ifaces, abstract, fields[(type,name,static)],
                    methods{key: body}, order[keys]}"""
    classes = {}
    cur = None          # 当前类 dict
    cur_m = None        # 当前方法 key
    buf = []

    def close_method():
        nonlocal cur_m, buf
        if cur is not None and cur_m is not None:
            cur["methods"][cur_m] = "\n".join(buf)
        cur_m, buf = None, []

    for line in code_text.splitlines():
        m = CLS_RE.match(line)
        if m:
            close_method()
            name = m.group(2)
            cur = classes.setdefault(name, {"super": m.group(3), "ifaces": [],
                                            "abstract": "abstract class" in line,
                                            "iface": m.group(1) == "interface",
                                            "fields": [], "methods": {}, "order": []})
            if m.group(4):
                cur["ifaces"] = [s.strip() for s in m.group(4).split(",")]
            continue
        if cur is None:
            continue
        if line == "}":  # 类收尾（顶格）
            close_method()
            cur = None
            continue
        if cur_m is not None:
            # 方法体内：新声明行＝上一方法收尾（Code 指令行缩进 ≥5，声明行恰两空格）
            mm = MTH_RE.match(line)
            if mm or re.match(r"^  static \{\};\s*$", line):
                close_method()
            else:
                buf.append(line)
                continue
        else:
            mm = MTH_RE.match(line)
        sm = re.match(r"^  static \{\};\s*$", line)
        if sm:  # 类初始化器＝无括号声明形（MTH_RE 不吃），键入 <clinit>()V
            cur_m = "<clinit>()V"
            cur["order"].append(cur_m)
            buf = []
            continue
        if mm:
            ret, nm, ar = mm.group(2), mm.group(3), mm.group(4)
            if ret is None:  # 构造器＝无返回型段（javap 打全限定名，与括号间无空格）
                nm = "<init>"
            desc = "(" + args_to_desc(ar) + ")" + jvm_type(ret if ret else "void")
            cur_m = nm + desc
            cur["order"].append(cur_m)
            buf = []
            continue
        fm = FLD_RE.match(line)
        if fm:
            typ = re.sub(r"<.*>", "", fm.group(2)).strip()
            cur["fields"].append((typ, fm.group(3), "static" in fm.group(1)))
    if cur is not None and cur_m is not None:
        cur["methods"][cur_m] = "\n".join(buf)
    return classes


# ---------- 指令级正则 ----------
RE_INVOKE = re.compile(r"invoke(?:virtual|special|static|interface)\s+#\d+\s+// Method ([\w./$]+)\.([\w$<>]+):(\([^)]*\)[\w.$\[]+)")
RE_FIELD = re.compile(r"(getfield|putfield)\s+#\d+\s+// Field (?:([\w./$]+)\.)?([\w$]+):([\w$\[/]+)")
RE_NEW = re.compile(r"new\s+#\d+\s+// class ([\w./$]+)")
RE_INSTANCEOF = re.compile(r"instanceof\s+#\d+\s+// class ([\w./$]+)")
RE_LDC_STR = re.compile(r"ldc\w*\s+#\d+\s+// String (.*)")


def slash(n):
    return n.replace(".", "/") if n else n


def fmtm(cls, key):
    """方法锚制式＝cls|name|(desc)ret（斜杠类名）"""
    i = key.index("(")
    return "%s|%s|%s" % (slash(cls), key[:i], key[i:])


def dot(n):
    return n.replace("/", ".") if n else n


def inv_sites(body, cur_cls=None):
    """[(kind, owner, name, desc)] kind∈virtual/special/static/interface，按出现序；
    javap 同类调用省 owner＝回填 cur_cls"""
    out = []
    for m in re.finditer(r"invoke(virtual|special|static|interface)\s+#\d+\s+// Method (?:(?P<o>[\w./$]+)\.)?\"?(?P<n>[\w$<>]+)\"?:(?P<d>\([^)]*\)[\w.$\[]+)", body):
        out.append((m.group(1), m.group("o") or cur_cls or "", m.group("n"), m.group("d")))
    return out


def field_sites(body):
    out = []
    for m in re.finditer(r"(getfield|putfield)\s+#\d+\s+// Field (?:([\w./$]+)\.)?([\w$]+):([\w$\[/]+)", body):
        out.append((m.group(1), m.group(2), m.group(3), m.group(4)))
    return out


def lines_of(body):
    return body.splitlines()


def find_ldc_before(lines, idx, window=6):
    for j in range(idx - 1, max(-1, idx - 1 - window), -1):
        m = re.search(r"// (?:float|double) ([\d.]+)", lines[j])
        if m:
            return m.group(1)
    return None


def aload_before(lines, idx, window=8):
    for j in range(idx - 1, max(-1, idx - 1 - window), -1):
        m = re.search(r"\baload(?:_(\d)|\s+(\d+))\b", lines[j])
        if m:
            return int(m.group(1) if m.group(1) is not None else m.group(2))
    return None


# ---------- 主流程 ----------
class Gen:
    def __init__(self, jar, jdk8, family="g2"):
        self.jar = jar
        self.names = class_names(jar)
        sig_txt = javap(jdk8, jar, ["-p"], self.names)
        self.table = self._parse_sig(sig_txt)
        code_txt = javap(jdk8, jar, ["-p", "-c"], self.names)
        self.code_txt = code_txt
        self.C = parse_all(code_txt)
        self.family = family
        self.ev = []

    @staticmethod
    def _parse_sig(text):
        table = {}
        cur = None
        for line in text.splitlines():
            m = CLS_RE.match(line)
            if m:
                cur = table.setdefault(m.group(2), {"super": m.group(3), "ifaces": [],
                                                    "methods": [], "fields": []})
                if m.group(4):
                    cur["ifaces"] = [s.strip() for s in m.group(4).split(",")]
                continue
            if cur is None or line.strip() == "}":
                cur = None
                continue
            mm = MTH_RE.match(line)
            if mm:
                ret, nm, ar = mm.group(2), mm.group(3), mm.group(4)
                if ret is None:
                    nm = "<init>"
                cur["methods"].append((nm, ret, args_to_desc(ar)))
                continue
            fm = FLD_RE.match(line)
            if fm:
                cur["fields"].append((re.sub(r"<.*>", "", fm.group(2)).strip(), fm.group(3)))
        return table

    def subs(self, cls):
        return [n for n, c in self.C.items() if c.get("super") == cls]

    def methods(self, cls):
        c = self.C.get(cls)
        return c["methods"] if c else {}

    def body(self, cls, key):
        return self.methods(cls).get(key, "")

    def new_count(self, cls):
        alt = "%s|%s" % (re.escape(slash(cls)), re.escape(cls))
        return len(re.findall(r"new\s+#\d+\s+// class (?:%s)(?:\s|$|;)" % alt, self.code_txt))

    # ---- A 组：主类＋控制器链（v1 五层） ----
    def group_A(self):
        cands = []
        for nm, c in self.C.items():
            body = "\n".join(c["methods"].values())
            lwjgl = len(re.findall(r"(?:Display|Keyboard|Mouse)\.", body))
            ldc = len(re.findall(r"ldc.*// String", body))
            key = len(re.findall(r"bipush[^\n]*\n[^\n]*isKeyDown", body))
            score = lwjgl + ldc // 4 + key * 3
            if self.family == "g1":
                applet = c["super"] and c["super"].endswith("Applet")
                score += 50 if applet else -100
            if lwjgl >= 5 or (self.family == "g1" and c["super"] and c["super"].endswith("Applet")):
                cands.append((score, nm))
        cands.sort(reverse=True)
        if not cands:
            raise SystemExit("NO MAIN CANDIDATE")
        self.main_cls = cands[0][1]

        # 控制器链：全 jar putfield 主类型字段 × NEW 紧邻
        site_re = re.compile(r"putfield\s+#\d+\s+// Field (?:([\w./$]+)\.)?([\w$]+):L([\w./$]+);")
        put_sites = defaultdict(list)
        cur_cls = cur_m = last_new = None
        for line in self.code_txt.splitlines():
            hm = re.match(r"^\S.*\b(?:class|interface) ([\w.$]+)", line)
            if hm:
                cur_cls, last_new = hm.group(1), None
                continue
            mm = re.match(r"^  (?:(?:public|private|protected|static|final|synchronized|abstract|native|bridge|strictfp) )+"
                          r"(?:([\w.$\[\]]+) )?([\w.$<>]+)\(([^)]*)\)", line)
            if mm:
                ret, nm = mm.group(1), mm.group(2)
                if ret is None:
                    nm = "<init>"
                cur_m = nm + "(" + args_to_desc(mm.group(3)) + ")" + jvm_type(ret or "void")
                last_new = None
            nm = RE_NEW.search(line)
            if nm:
                last_new = nm.group(1).replace("/", ".")
            pm = site_re.search(line)
            if pm and last_new:
                owner = (pm.group(1) or cur_cls or "").replace("/", ".")
                if owner == self.main_cls:
                    put_sites[pm.group(3).replace("/", ".")].append(
                        (cur_cls, cur_m, pm.group(2), last_new))
                last_new = None
        def has_subs(b):
            return [n for n, c in self.C.items() if c.get("super") == b]
        cand = [b for b in put_sites if not b.startswith("java.") and has_subs(b)]
        if not cand:
            raise SystemExit("NO CONTROLLER SITE")
        self.base = max(cand, key=lambda b: len(put_sites[b]))
        self.sites = put_sites[self.base]
        self.ctrl_field = self.sites[0][2]

        subs = has_subs(self.base)
        zfields = {f for t, f, st in self.C[self.base]["fields"] if t == "boolean" and not st}
        flag = creative = survival = None
        writes = {}
        for nm in subs:
            ctor = self.body(nm, next((k for k in self.methods(nm) if k.startswith("<init>")), ""))
            for bit, fname in re.findall(
                    r"iconst_([01])\s*\n\s*\d+:\s*putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):Z", ctor):
                if fname in zfields:
                    flag = "%s:Z" % fname
                    writes.setdefault(nm, bit)
        for nm, bit in writes.items():
            if bit == "1" and creative is None:
                creative = nm
            elif bit == "0" and survival is None:
                survival = nm
        if creative is None:
            zero = [nm for nm in subs if self.new_count(nm) == 0]
            if len(zero) == 1:
                creative = zero[0]
        if survival is None and creative:
            live = [nm for nm in subs if nm != creative and self.new_count(nm) > 0]
            rest = [nm for nm in subs if nm != creative]
            survival = live[0] if live else (rest[0] if rest else None)
        if flag is None and len(zfields) == 1:
            flag = list(zfields)[0] + ":Z"
        self.creative, self.survival, self.flag = creative, survival, flag

        # 策略槽
        self.ctor_key = next((k for k in self.methods(creative) if k.startswith("<init>")), None) if creative else None
        self.ctor_desc = self.ctor_key[len("<init>"):] if self.ctor_key else None
        if not self.ctor_desc and creative:
            # 剥构造器代＝登记基类 ctor 形（金标准制式：反射按基类签名调用）
            bc = [k for k in self.methods(self.base) if k.startswith("<init>")]
            self.ctor_desc = bc[0][len("<init>"):] if len(bc) == 1 else None
        new_cnt = self.new_count(creative) if creative else 0
        self.era = self._era()
        if not self.ctor_key:
            self.strategy = "allocateInstance+manualFields"
        elif new_cnt == 0:
            self.strategy = ("reflectDirect" if self.era == "beta"
                             else "reflectNewInstance+putfield")
        else:
            self.strategy = "directCtor"

        # mpClass＝第三子类（非 creat/surv）且 ctor 双引用参
        mp = None
        for nm in subs:
            if nm in (creative, survival):
                continue
            for m_name, ret, desc in self.table.get(nm, {}).get("methods", []):
                if m_name == "<init>" and desc.count("L") >= 2:
                    mp = nm
        # baseMcField / hudMethod
        bmc = [f for t, f, st in self.C[self.base]["fields"] if t == self.main_cls and not st]
        self.base_mc = ("%s:L%s;" % (bmc[0], slash(self.main_cls))) if bmc else None
        hud = [n for n, r, d in self.table.get(self.base, {}).get("methods", []) if r == "boolean" and d == "()"] \
            or [n for n, r, d in self.table.get(self.base, {}).get("methods", []) if r == "boolean" and d == ""]
        self.hud = hud[0] + ":()Z" if len(hud) == 1 else None
        # injectMethods
        if self.strategy == "directCtor":
            inject = []
        else:
            inject = sorted(set(fmtm(s[0], s[1]) for s in self.sites if s[3] != creative))
        self.inject = inject
        # manualFields（creative 自有非 static 字段）
        mf = []
        if creative:
            basef = {f for t, f, st in self.C[self.base]["fields"]}
            for t, f, st in self.C[creative]["fields"]:
                if not st and f not in basef:
                    mf.append("%s:L%s;=null" % (f, slash(t)))
        self.manual = mf
        self.mp = mp
        # instanceofCreative（javap 类注释斜杠/点号两形皆吃）
        def inst_count(cls):
            if not cls:
                return 0
            alt = "%s|%s" % (re.escape(slash(cls)), re.escape(cls))
            return len(re.findall(r"instanceof\s+#\d+\s+// class (?:%s)(?:\s|$)" % alt, self.code_txt))
        self.inst_creative = inst_count(creative)
        self.inst_survival = inst_count(survival)
        self.subs = subs

    def _era(self):
        m = self.main_cls  # 点号制
        if m.startswith("com.mojang.minecraft"):
            return "classic"
        strs = " ".join(RE_LDC_STR.findall(self.code_txt))
        simple = m.split(".")[-1]
        if m.startswith("net.minecraft.client.") and len(simple) == 1:
            return "indev"
        if "." not in m and len(simple) <= 2:
            return "infdev"
        if re.search(r"[Mm]inecraft [Aa]lpha", strs):
            return "alpha"
        if re.search(r"[Mm]inecraft [Bb]eta", strs):
            return "beta"
        if re.search(r"[Ii]nfdev", strs):
            return "infdev"
        if re.search(r"[Ii]ndev", strs):
            return "indev"
        if re.search(r"[Cc]lassic", strs):
            return "classic"
        return "beta"

    # ---- B 组：HURT/免伤 ----
    def group_B(self):
        self.ep = self.el = self.entity = self.world = self.sp = None
        self.hurt_methods = []
        self.hurt_chain = None
        self.dmg = {}
        # 攻击形法表：(methodkey, 参类) -> [宿主类]
        O = defaultdict(list)
        for nm, c in self.C.items():
            if nm.startswith("java."):
                continue
            for k, body in c["methods"].items():
                m = re.match(r"^.+\(L([\w./$]+);I\)[VZ]$", k)
                if not m or not body:
                    continue
                pname = m.group(1).replace("/", ".")
                if pname.startswith("java.") or pname not in self.C:
                    continue
                O[(k, pname)].append(nm)
        # EP/EL＝SP（MovementInput 字段宿主）沿覆写链上溯的首、次祖先（Entity 自声明行剔除）
        best = None
        for (k, pname), lst in O.items():
            members = [n for n in lst if n != pname]
            if len(members) < 2:
                continue
            sp = self._find_sp(members)
            if not sp:
                continue
            chain, anc = [], self.C.get(sp, {}).get("super")
            while anc:
                if anc in members:
                    chain.append(anc)
                anc = self.C.get(anc, {}).get("super")
            if len(chain) >= 2:
                ep, el = chain[0], chain[1]
                if best is None or len(lst) > best[0]:
                    best = (len(lst), ep, el, pname, k)
        if best:
            _, ep, el, pname, k = best
            # 闸优先：EL 法体若含 survivalWorld 早退闸形＝survivalWorld 代（EP 覆写亦带闸）
            gate = self._world_gate(self.body(el, k))
            if gate:
                self._survival_world(el, k, pname, gate)
            else:
                self.ep, self.el, self.entity = ep, el, pname
                self.sp = self._find_sp([ep])
                self.hurt_chain = "rebuild"
                self.hurt_methods = [fmtm(ep, k), fmtm(el, k)]
        else:
            for (k, pname), lst in O.items():
                hit = None
                for n1 in lst:
                    gate = self._world_gate(self.body(n1, k))
                    if gate:
                        hit = (n1, gate)
                        break
                if hit:
                    self._survival_world(hit[0], k, pname, hit[1])
                    break
            if not self.hurt_chain:
                self.hurt_chain = "survivalWorld"  # 时代兜底（0227 前免伤闸在 World 侧）

    def _world_gate(self, body):
        """survivalWorld 闸形＝法体首两字段读 getfield 世界→getfield Z→ifne→早退；返回 (wcls,fld,gfld)"""
        fs = field_sites(body)
        if len(fs) >= 2 and fs[0][0] == "getfield" and fs[0][3].startswith("L") \
           and fs[1][0] == "getfield" and fs[1][3] == "Z":
            ln = lines_of(body)
            ret_i = next((i for i, l in enumerate(ln)
                          if re.search(r"\b(?:a?return|ireturn)\b", l)), len(ln))
            if any("ifne" in l for l in ln[:ret_i]):
                return fs[0][3][1:].replace("/", "."), fs[0][2], fs[1][2]
        return None

    def _survival_world(self, n1, k, pname, gate):
        wcls, wfld, gfld = gate
        self.el, self.entity, self.world = n1, pname, wcls
        self.hurt_chain = "survivalWorld"
        self.dmg = {
            "dmgBypassMethod": fmtm(n1, k),
            "dmgWorldField": "%s:L%s;" % (wfld, slash(wcls)),
            "dmgGateField": "%s:Z" % gfld,
        }
        pf = [(f, t) for t, f, st in self.C[wcls]["fields"]
              if not st and self._in_entity_tree(t)]
        if len(pf) == 1:
            self.dmg["dmgPlayerField"] = "%s|%s:L%s;" % (slash(wcls), pf[0][0], slash(pf[0][1]))

    def _find_sp(self, roots):
        seen, stack = set(), list(roots)
        while stack:
            x = stack.pop(0)
            if x in seen:
                continue
            seen.add(x)
            if self._mi_field(x):
                return x
            stack += self.subs_of(x)
        return None

    def _depth(self, cls, anc):
        d, seen = 0, set()
        while cls and cls not in seen:
            if cls == anc:
                return d
            seen.add(cls)
            cls = self.C.get(cls, {}).get("super")
            d += 1
        return 99

    def _in_entity_tree(self, cls):
        seen = set()
        while cls and cls not in seen:
            seen.add(cls)
            if cls in (self.entity, self.el, self.ep):
                return True
            cls = self.C.get(cls, {}).get("super")
        return False

    # ---- C 组：TARGET/click ----
    def group_C(self):
        self.target = None
        self.click = None
        self.leftclick = None
        cr = self.creative or "?"
        cr_alt = "%s|%s" % (re.escape(slash(cr)), re.escape(cr))
        tcand = []
        for nm, c in self.C.items():
            for k, body in c["methods"].items():
                if not k.endswith("(F)V"):
                    continue
                n = len(re.findall(r"instanceof\s+#\d+\s+// class (?:%s)(?:\s|$)" % cr_alt, body))
                if n >= 2 and re.search(
                        r"instanceof\s+#\d+\s+// class (?:%s)\s*\n\s*\d+:\s*ifn[eeq]" % cr_alt, body):
                    tcand.append((n, nm, k))
        if tcand:
            _, nm, k = max(tcand)
            self.target = fmtm(nm, k)
        for k, body in self.C[self.main_cls]["methods"].items():
            if not k.endswith("(I)V"):
                continue
            if RE_INSTANCEOF.findall(body) and re.search(r"getfield[^\n]*:I[\s\S]{0,80}?ifle\b", body):
                cnt = defaultdict(int)
                for op, owner, f, d in field_sites(body):
                    if op == "putfield" and d == "I" and (owner in (None, slash(self.main_cls))):
                        cnt[f] += 1
                if cnt:
                    self.click = fmtm(self.main_cls, k)
                    self.leftclick = max(cnt, key=cnt.get) + ":I"
                    return

    # ---- D 组：wear（ItemStack＋damageItem＝damage 累加＋超限清零形） ----
    def group_D(self):
        self.stack = None
        self.wear = {"suppress": False, "anchor": None, "damageField": None}
        best = []
        for nm, c in self.C.items():
            if nm.startswith("java."):
                continue
            ints = [f for t, f, st in c["fields"] if t == "int" and not st]
            if len(ints) < 2:
                continue
            for k, body in c["methods"].items():
                if not re.match(r"^.+\(I(?:L[\w./$;]+;)*\)V$", k) or "iadd" not in body:
                    continue
                ln = lines_of(body)
                for f in ints:
                    pat = r"// Field (?:[\w./$]+\.)?%s:I" % re.escape(f)
                    w = [i for i, l in enumerate(ln) if "putfield" in l and re.search(pat, l)]
                    r = [i for i, l in enumerate(ln) if "getfield" in l and re.search(pat, l)]
                    zero = any(any("iconst_0" in ln[j] for j in range(max(0, i - 2), i)) for i in w)
                    acc = any(any("iadd" in ln[x] for x in range(g, min(len(ln), g + 6))) for g in r)
                    if w and r and len(w) >= 2 and zero and acc:
                        best.append((nm, k, f))
        if best:
            def score(x):
                nints = len([1 for t, f, st in self.C[x[0]]["fields"] if t == "int" and not st])
                return (nints, -len(x[1]))
            nm, k, f = max(best, key=score)
            self.stack = nm
            self.wear = {"suppress": True, "anchor": fmtm(nm, k), "damageField": f + ":I"}

    # ---- F 组：placeRefs ----
    def _int_fields(self, cls):
        if cls not in self.C:
            return []
        return [f for t, f, st in self.C[cls]["fields"] if t == "int" and not st]

    def group_F(self):
        self.place = None
        cands = []
        for nm, c in self.C.items():
            for k, body in c["methods"].items():
                for line in lines_of(body):
                    m = re.search(r"invokevirtual\s+#\d+\s+// Method ([\w./$]+)\.([\w$]+):"
                                  r"(\(L[\w./$;]+;L[\w./$;]+;(?:L[\w./$;]+;)?IIII\)[VZ])", line)
                    if not m:
                        continue
                    owner = m.group(1).replace("/", ".")
                    desc = m.group(3)
                    ret = desc[-1]
                    argt = [a.replace("/", ".") for a in re.findall(r"L([\w./$]+);", desc)]
                    # 分类：首参∈实体族（EP/EL/Entity 谱）⇒receiver＝ItemStack⇒useItem；
                    #        首参＝双 int 字段类且 receiver 非实体族⇒Item.onItemUse 代形 V/Z
                    if argt and self._in_entity_tree(argt[0]) and len(self._int_fields(owner)) >= 2:
                        shape = "useItem"
                        stk = owner
                    elif argt and not self._in_entity_tree(owner) and len(self._int_fields(argt[0])) >= 2:
                        shape = "onItemUse" + ("Z" if ret == "Z" else "V")
                        # 5J 实跑案（0624 VerifyError 活证）：0607+ 代 onItemUse 加显式
                        # EntityPlayer 参（3 Object＋IIII）＝栈效差 1，独立形标 Z7。
                        if len(argt) == 3 and ret == "Z":
                            shape = "onItemUseZ7"
                        stk = argt[0]
                    else:
                        continue
                    cands.append((owner, m.group(2), desc, nm, k, shape, stk))
        if not cands:
            return
        # 宿主择优：控制器代＝host∈base 谱；indev＝主类
        host_pref = [c for c in cands if self._in_tree(c[3], self.base)]
        if not host_pref:
            host_pref = [c for c in cands if c[3] == self.main_cls]
        owner, mname, mdesc, hcls, hk, shape, stk = (host_pref or cands)[0]
        if self.stack and self.stack != stk and self.wear["suppress"]:
            pass  # wear 类与放置 stack 不符＝diff 暴露人工核
        if not self.stack:
            self.stack = stk
        ints = self._int_fields(stk)
        # stackSize＝宿主法体内 stack 字段 getfield 最多者；damage＝wear 字段或 null
        hb = self.body(hcls, hk)
        cnt = defaultdict(int)
        for op, owner2, f, d in field_sites(hb):
            if op == "getfield" and d == "I" and owner2 in (None, slash(stk)) and f in ints:
                cnt[f] += 1
        size = max(cnt, key=cnt.get) + ":I" if cnt else (ints[0] + ":I" if ints else None)
        dmgf = self.wear["damageField"] if (self.wear["suppress"] and self.stack == stk) else None
        if dmgf and dmgf.split(":")[0] not in ints:
            dmgf = None
        # swing 链（形 B 代动画＝调用侧 stackSize 变检测→mc.X.Y.m()V，0130/0111 同制；
        # 钩罩后调用侧看无变＝动画灭，须钩内补触发＝5B 本窗勘正坑，禁再踩）。
        # 状态机：useMethod 调用点后扫——main 字段 getfield（owner 省形）＝g1 起点；
        # g1 类型上的 getfield＝g2；g2 类型上 ()V＝成链。新 main getfield 重置 g1。
        swing = None
        if shape == "onItemUseV":
            try:
                ci = next(i for i, l in enumerate(lines_of(hb))
                          if re.search(r"invokevirtual\s+#\d+\s+// Method %s\.%s:%s"
                                       % (re.escape(slash(owner)), re.escape(mname),
                                          re.escape(mdesc)), l))
            except StopIteration:
                ci = -1
            if ci >= 0:
                g1 = g2 = None
                for l in lines_of(hb)[ci:]:
                    m1 = re.search(r"getfield\s+#\d+\s+// Field (?:(?P<o>[\w./$]+)\.)?"
                                   r"(?P<f>[\w$]+):L(?P<t>[\w./$]+);", l)
                    if m1:
                        o = (m1.group("o") or "").replace("/", ".")
                        t = m1.group("t").replace("/", ".")
                        if o in ("", self.main_cls):
                            g1, g2 = (m1.group("f"), t), None
                        elif g1 and o == g1[1]:
                            g2 = (m1.group("f"), t)
                        continue
                    m3 = re.search(r"invokevirtual\s+#\d+\s+// Method ([\w./$]+)\.([\w$]+):\(\)V", l)
                    if m3 and g1 and g2 and m3.group(1).replace("/", ".") == g2[1]:
                        swing = ("%s:L%s;" % (g1[0], slash(g1[1])),
                                 "%s:L%s;" % (g2[0], slash(g2[1])),
                                 "%s|%s|()V" % (slash(g2[1]), m3.group(2)))
                        break
        self.place = {
            "placeHost": fmtm(hcls, hk),
            "callShape": shape,
            "useMethod": "%s|%s|%s" % (slash(owner), mname, mdesc),
            "stackSizeField": size,
            "stackDamageField": dmgf,
        }
        if swing:
            self.place["swingMcField"] = swing[0]
            self.place["swingIrField"] = swing[1]
            self.place["swingMethod"] = swing[2]

    def _in_tree(self, cls, anc):
        seen = set()
        while cls and cls not in seen:
            if cls == anc:
                return True
            seen.add(cls)
            cls = self.C.get(cls, {}).get("super")
        return False

    # ---- E 组：flyRefs ----
    def group_E(self):
        self.fly = None
        ep = self.ep
        spcls = None
        if not ep and self.el:
            # survivalWorld 代：SP＝EL 子树内 MI 字段宿主；EP＝SP 沿链首个 EL 真后代
            sp0 = self._find_sp([self.el])
            if sp0:
                spcls = sp0
                self.sp = sp0
                anc = self.C.get(sp0, {}).get("super")
                while anc and anc != self.el:
                    if self._in_tree(anc, self.el):
                        ep = anc
                        break
                    anc = self.C.get(anc, {}).get("super")
        if not ep:
            return
        self.ep = ep
        sp = None
        if spcls:
            mi = self._mi_field(spcls)
            if mi:
                sp = (spcls, mi)
        if not sp:
            for nm in self.subs_of(ep):
                mi = self._mi_field(nm)
                if mi:
                    sp = (nm, mi)
                    break
        if not sp:
            return
        spcls, (mif_name, mif_type) = sp
        mi_cls = mif_type
        f = {"movementInputField": "%s:L%s;" % (mif_name, slash(mi_cls))}
        # spTick＝SP 内「invokespecial EP.name()V ＋同法体含 MI 泵调用」双件法（唯一钉）
        spot = None
        for k, body in self.methods(spcls).items():
            if not k.endswith("()V"):
                continue
            has_super = has_mi = False
            for kind, owner, name, desc in inv_sites(body, spcls):
                if kind == "special" and owner.replace("/", ".") == ep and name + desc == k:
                    has_super = True
                if owner.replace("/", ".") == mi_cls:
                    has_mi = True
            if has_super and has_mi:
                spot = k
                break
        if not spot:
            return
        f["spTick"] = fmtm(spcls, spot)
        f["superTick"] = fmtm(ep, spot)
        # updateCall＝spTick 体内 invokevirtual MI.*
        for kind, owner, name, desc in inv_sites(self.body(spcls, spot), spcls):
            if owner.replace("/", ".") == mi_cls and desc.endswith("V"):
                f["updateCall"] = "%s|%s|%s" % (slash(mi_cls), name, desc)
                pump_host, pump_desc = mi_cls, name + desc
                break
        else:
            return
        # jump/sneak＝泵宿主法（单法写 MI.Z 相异点数最多者；同分取 MI 子类宿主）首/次写点
        zfields = [fl for t, fl, st in self.C[mi_cls]["fields"] if t == "boolean" and not st]
        best = (0, 0, [])
        submi = set(self.subs_of(mi_cls))
        holders = {src for src, c in self.C.items()
                   if any(t == mi_cls and not st for t, f, st in c["fields"])}
        srcs = {mi_cls} | submi | holders
        for src in srcs:
            for k, body in self.methods(src).items():
                if k.startswith("<init>"):
                    continue
                seq = []
                for op, owner, fl, d in field_sites(body):
                    if op == "putfield" and d == "Z" and fl in zfields and fl not in seq \
                       and (owner is None or owner.replace("/", ".") == mi_cls):
                        seq.append(fl)
                rank = (len(seq), 1 if src in submi else 0)
                if rank > best[:2]:
                    best = (rank[0], rank[1], seq)
        bestseq = best[2]
        if bestseq:
            f["jumpInputField"] = bestseq[0] + ":Z"
            if len(bestseq) > 1:
                f["sneakInputField"] = bestseq[1] + ":Z"
        # tick＝EL 的 ()V 法含 (FF)V 调用点（宿主候选）；moveCall＝体内含 (FFF)V×3(0.02f) 的那枚
        el = self.el
        ent = self.entity
        tick = mvpick = None
        scored = []
        for k, body in self.methods(el).items():
            if not k.endswith("()V"):
                continue
            mv = [(o, n, d) for kind, o, n, d in inv_sites(body, el)
                  if d == "(FF)V" and o.replace("/", ".") == el]
            for o, n, d in mv:
                fc = self._factor_count(self.body(el, n + d))
                if fc:
                    scored.append((fc, k, (o, n, d)))
        if scored:
            _, tick, mvpick = max(scored)
        if not tick:  # 兜底＝重力/阻尼常量形
            for k, body in self.methods(el).items():
                if k.endswith("()V") and re.search(r"// (?:float|double) 0\.98", body):
                    tick = k
                    break
        if tick and mvpick:
            o, n, d = mvpick
            f["moveHost"] = fmtm(el, tick)
            f["moveCall"] = "%s:%s" % (n, d)
            f["moveMethod"] = "%s|%s|%s" % (slash(el), n, d)
            fac_body = self.body(el, n + d)
        else:
            fac_body = None
            # indev 形：moveMethod＝(FFF)V×3＋ldc 0.02f 宿主
            mv2 = self._factor_host(el)
            if mv2:
                host_cls, hk, fname, fdesc, recv_slot, fac_owner = mv2
                f["moveMethod"] = fmtm(host_cls, hk)
                f["factorCall"] = "%s:%s" % (fname, fdesc)
                if fac_owner != host_cls:
                    f["factorOwner"] = slash(fac_owner)
                if recv_slot is not None:
                    f["factorRecvSlot"] = recv_slot
                f["endFix"] = True
                fac_body = self.body(host_cls, hk)
        # motY/onGround＝物理面体内 Entity 声明字段（this 访问省 owner＝按声明归属解析）
        # ＋重力常量邻域钉 motY，跳力 0.42 邻域优先钉 onGround（tick 权重高）
        ent_decl = {}
        for t, fl, st in self.C.get(ent, {}).get("fields", []):
            if not st:
                ent_decl[fl] = t
        scanbodies = []
        for sb in ([self.body(el, tick)] if tick else []) + \
                  ([self.body(el, mvpick[1] + mvpick[2])] if mvpick else []) + \
                  ([fac_body] if fac_body else []):
            if sb and sb not in scanbodies:
                scanbodies.append(sb)
        numc, zc, grav = defaultdict(int), defaultdict(int), set()
        for wgt, sb in zip([2, 1, 1], scanbodies):
            ln = lines_of(sb)
            gi = [i for i, l in enumerate(ln)
                  if re.search(r"// (?:float|double) (?:0\.08|0\.98)", l)]
            for op, owner, fl, d in field_sites(sb):
                if owner and owner.replace("/", ".") not in (ent, el):
                    continue
                if fl not in ent_decl:
                    continue
                if d in ("D", "F"):
                    numc[fl + ":" + d] += 1
                    for i, l in enumerate(ln):
                        if re.search(r"(?:get|put)field[^\n]*\.?%s:%s" % (re.escape(fl), d), l) \
                           and any(abs(i - j) <= 8 for j in gi):
                            grav.add(fl + ":" + d)
                            break
                elif d == "Z":
                    zc[fl] += wgt
        if grav:
            f["motYField"] = max(grav, key=lambda x: numc[x])
        elif numc:
            f["motYField"] = max(numc, key=numc.get)
        if zc:
            near = set()
            for sb in scanbodies:
                ln = lines_of(sb)
                ji = [i for i, l in enumerate(ln) if "0.42" in l]
                for i, l in enumerate(ln):
                    m = re.search(r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):Z", l)
                    if m and m.group(1) in zc and any(abs(i - j) <= 10 for j in ji):
                        near.add(m.group(1))
            pick = max(near or zc, key=lambda x: zc[x])
            f["onGroundField"] = pick + ":Z"
        if fac_body and "factorCall" not in f:
            fac = self._factor_in(fac_body, el)
            if fac:
                fname, fdesc, recv_slot, fac_owner = fac
                f["factorCall"] = "%s:%s" % (fname, fdesc)
                if fac_owner != el:
                    f["factorOwner"] = slash(fac_owner)
                if recv_slot:
                    f["factorRecvSlot"] = recv_slot
        self.fly = f

    def subs_of(self, cls):
        return [n for n, c in self.C.items() if c.get("super") == cls]

    def _mi_field(self, cls):
        if cls not in self.C:
            return None
        for t, fl, st in self.C[cls]["fields"]:
            if st or t.startswith("java.") or t not in self.C:
                continue
            fls = self.C[t]["fields"]
            if len(fls) > 6:
                continue
            nfloat = len([1 for tt, f, s in fls if tt in ("float", "double") and not s])
            nbool = len([1 for tt, f, s in fls if tt == "boolean" and not s])
            nint = len([1 for tt, f, s in fls if tt == "int" and not s])
            if 2 <= nfloat <= 4 and 1 <= nbool <= 3 and nint <= 1:
                return (fl, t)
        return None

    def _factor_count(self, body):
        ln = lines_of(body)
        n = 0
        for i, line in enumerate(ln):
            m = re.search(r"invokevirtual\s+#\d+\s+// Method (?:[\w./$]+\.|)([\w$]+):\(FFF\)V", line)
            if m and find_ldc_before(ln, i, 6) == "0.02":
                n += 1
        return n

    def _has_factor(self, body):
        return self._factor_count(body) >= 1

    def _factor_in(self, body, owner_cls):
        ln = lines_of(body)
        slots, ok = [], 0
        first = None
        for i, line in enumerate(ln):
            m = re.search(r"invokevirtual\s+#\d+\s+// Method (?:([\w./$]+)\.|)([\w$]+):\(FFF\)V", line)
            if m:
                if first is None:
                    first = m
                if find_ldc_before(ln, i, 6) == "0.02":
                    ok += 1
                    slots.append(aload_before(ln, i))
        if not ok or first is None:
            return None
        owner = (first.group(1) or owner_cls or "").replace("/", ".")
        slot = slots[0] if slots and len(set(slots)) == 1 else (slots[0] if slots else None)
        return (first.group(2), "(FFF)V", slot if slot else None, owner)

    def _factor_host(self, el):
        """indev：找 (FFF)V×3＋ldc 0.02f 的宿主法（可能在 AILiving 或 EL 自身）"""
        best = None
        for nm, c in self.C.items():
            for k, body in c["methods"].items():
                cnt = len(re.findall(
                    r"invokevirtual\s+#\d+\s+// Method (?:[\w./$]+\.|)[\w$]+:\(FFF\)V", body))
                if cnt < 3:
                    continue
                ln = lines_of(body)
                slots, ok = [], 0
                fname = fac_owner = None
                for i, line in enumerate(ln):
                    m = re.search(r"invokevirtual\s+#\d+\s+// Method (?:([\w./$]+)\.|)([\w$]+):\(FFF\)V", line)
                    if m and find_ldc_before(ln, i, 6) == "0.02":
                        ok += 1
                        slots.append(aload_before(ln, i))
                        fname = m.group(2)
                        fac_owner = (m.group(1) or nm).replace("/", ".")
                if ok >= 3:
                    slot = slots[0] if len(set(slots)) == 1 else None
                    cand = (nm, k, fname, "(FFF)V", slot, fac_owner)
                    if best is None:
                        best = cand
                    if self._in_tree(nm, el):
                        return cand
        return best

    # ---- G 组：nativeGate（5F-1 b1.8～1.0.0 段 creativeActive 原生读） ----
    def group_G(self):
        """PlayerCapabilities 类＝恰 4 boolean 实例字段（b1.8 四旗标族）；capField＝EP 继承链上
        该类型字段；capFlagField＝EP hurt 法体（hurtMethods[0]）首读 `getfield capField` 后紧跟的
        PC.Z 读点（免伤闸形＝disableDamage 同族旗标，design-phase5 §2 真源实物取证首项 b1.8 对榫：
        aW:Lnb; → nb.a:Z）。miss＝不登（红线：置信不足宁缺）。"""
        self.native_gate = None
        pcs = set()
        for nm, c in self.C.items():
            if nm.startswith("java."):
                continue
            zs = [f for t, f, st in c["fields"] if t == "boolean" and not st]
            if len(zs) == 4:
                pcs.add(nm)
        if not pcs or not self.ep or not self.hurt_methods:
            return
        hk = self.hurt_methods[0].split("|")
        body = self.body(dot(hk[0]), hk[1] + hk[2])
        fs = field_sites(body)
        chain = [self.ep]
        anc = self.C.get(self.ep, {}).get("super")
        while anc and anc in self.C:
            chain.append(anc)
            anc = self.C[anc].get("super")
        for i, (op, owner, name, desc) in enumerate(fs):
            if op != "getfield" or not desc.startswith("L"):
                continue
            pc = dot(desc[1:])
            if pc not in pcs:
                continue
            host = next((h for h in chain for t, f, st in self.C[h]["fields"]
                         if f == name and dot(t) == pc), None)
            if host is None:
                continue
            for op2, owner2, name2, desc2 in fs[i + 1:i + 4]:
                if op2 == "getfield" and desc2 == "Z" and dot(owner2 or "") == pc:
                    self.native_gate = {"playerClass": slash(self.ep),
                                        "capField": "%s:L%s;" % (name, slash(pc)),
                                        "capFlagField": "%s:Z" % name2}
                    return

    # ---- N 组：5F-2r 怪中立（双织点，真源勘正＝b1.9-pre5 World 双方法＋EntityMob 单调用点） ----
    def group_N(self):
        """咽喉：getClosestPlayer(DDDD)LEP; 圈体母本＝CHECKCAST EP＋INVOKEINTERFACE java/util/List＋
        (DDD)D 距离调用＋唯一 List 字段读点；体内已读 capField＝原生过滤已在位（pre5+）＝
        不登（回扩对象仅 b1.8 前段）。
        勘正（本窗 r03 位移冻结取证）：pre5 过滤法 func_40473_b 为独立新方法，唯一调用点＝
        EntityMob.findPlayerToAttack（pre5 World L2573 deleg＋EntityMob L29）；ChunkProvider
        等旧调用方走无过滤版＝咽喉无条件过滤回植有害。故另产两键：
        mobCall＝World 内 (LX;D)LEP; 纯委托法（体内恰一次 INVOKEVIRTUAL 咽喉，X＝Entity）；
        mobAnchor＝EntityMob 索敌宿主法（desc ()LX;＋体内恰 2 个 INVOKEVIRTUAL＝deleg＋
        canEntityBeSeen(LX;)Z＋LDC2 16.0；Slime/Spider/Silverfish/Wolf/Enderman 各形天然区分）。
        任一组候选≠1＝整层 miss 不登（红线：置信不足宁缺）。"""
        self.neutral = None
        if not self.native_gate:
            return
        ep = self.native_gate["playerClass"]  # 混淆默认包：slash==dot
        cap = self.native_gate["capField"].split(":")[0]
        want = "(DDDD)L%s;" % ep
        cands = []
        for cls, c in self.C.items():
            if cls.startswith("java."):
                continue
            for key, body in c["methods"].items():
                if not key.endswith(want):
                    continue
                if not re.search(r"checkcast\s+#\d+\s+// class %s(\s|$)" % re.escape(ep), body):
                    continue
                if "invokeinterface" not in body or "java/util/List" not in body:
                    continue
                if not re.search(r"invokevirtual\s+#\d+\s+// Method [\w./$]+\.([\w$]+):\(DDD\)D", body):
                    continue
                lists = set()
                for m in re.finditer(
                        r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):Ljava/util/List;", body):
                    lists.add(m.group(1))
                if len(lists) != 1:
                    continue
                native = bool(re.search(
                    r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?%s:L" % re.escape(cap), body))
                cands.append((cls, key, lists.pop(), native))
        if len(cands) != 1:
            self.ev.append("neutral: %d candidates (miss)" % len(cands))
            return
        cls, key, fld, native = cands[0]
        if native:
            self.ev.append("neutral: native filter in place (no backport)")
            return
        i = key.index("(")
        cname, cdesc = key[:i], key[i:]
        # deleg（pre5 func_40480_b 同位＝getClosestPlayerToEntity）：咽喉类内 (LX;D)LEP;
        # 且体内恰 1 个 INVOKEVIRTUAL＝咽喉调用（javap 同类省略 owner，两形并收）。
        choke_call = re.compile(
            r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:%s"
            % (re.escape(cls), re.escape(cname), re.escape(cdesc)))
        delegs = []
        for k2, b2 in self.C[cls]["methods"].items():
            j2 = k2.index("(")
            d2 = k2[j2:]
            md = re.match(r"\(L([\w./$]+);D\)L%s;" % re.escape(ep), d2)
            if not md:
                continue
            if len(re.findall(r"invokevirtual", b2)) != 1 or not choke_call.search(b2):
                continue
            delegs.append((k2[:j2], d2, md.group(1)))
        if len(delegs) != 1:
            self.ev.append("neutral: deleg %d candidates (miss)" % len(delegs))
            return
        dname, ddesc, ent = delegs[0]
        # mob 宿主（EntityMob.findPlayerToAttack＝pre5 过滤法唯一调用点）：desc ()LX;＋
        # 恰 2 INVOKEVIRTUAL（deleg＋canEntityBeSeen(LX;)Z）＋16.0d。bh/gz/mv/ss 等覆写形
        # 各缺一要件（brightness 形无 seen／invokespecial seen／8.0d／3 invoke 无 seen）＝天然排除。
        call_ref = re.compile(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:%s"
                              % (re.escape(cls), re.escape(dname), re.escape(ddesc)))
        seen_ref = re.compile(
            r"invokevirtual\s+#\d+\s+// Method (?:[\w./$]+\.)?[\w$]+:\(L%s;\)Z" % re.escape(ent))
        mcands = []
        for c2, cc in self.C.items():
            if c2.startswith("java."):
                continue
            for k2, b2 in cc["methods"].items():
                j2 = k2.index("(")
                if k2[j2:] != "()L%s;" % ent:
                    continue
                if len(re.findall(r"invokevirtual", b2)) != 2:
                    continue
                if not call_ref.search(b2) or not seen_ref.search(b2):
                    continue
                if not re.search(r"ldc2_w\s+#\d+\s+// double 16\.0d", b2):
                    continue
                mcands.append((c2, k2[:j2]))
        if len(mcands) != 1:
            self.ev.append("neutral: mob host %d candidates (miss)" % len(mcands))
            return
        self.neutral = {"anchor": "%s|%s|%s" % (slash(cls), cname, cdesc),
                        "playerListField": "%s:Ljava/util/List;" % fld,
                        "mobAnchor": "%s|%s|()L%s;" % (slash(mcands[0][0]), mcands[0][1], ent),
                        "mobCall": "%s|%s|%s" % (slash(cls), dname, ddesc)}

    # ---- P 组：L2 盘键组（5F-0b 制式产锚，spec phase5f §4） ----
    def group_P(self):
        """rebuild 形制盘键组盲推导（判据蓝本＝drafts/5g PROGRESS §2/§2b 字母表，形状零映射）：
        pickerBase＝屏基座五形键（a(II)V＋a(III)V＋a(CI)V＋a(mainCls,II)V 声明面齐，字段区
        恰 1×main/2×int/1×List/≥1×Z/1×font；font＝a(S,III)V＋a(S)I 类）∧ 主类唯一 (Lbase;)V
        消费位＝displayMethod；retarget＝creative 控制器 ()V 体内 NEW（base 直系子类＝GuiInventory）
        ＋display 调用点唯一钉；stackClass＝2~4 int＋ctor(I)V＋ctor(LB;I)V 恰读 B 一 int 字段，
        blockClass＝static 自身数组＋子类族≥5；inventoryClass＝K[] 字段宿主＋恰 1 int（selected）；
        playerClass＝invCls 字段宿主；worldField＝主类字段 T（T 含 byte[] 字段＝Level 形）且 T
        持 EP 谱字段＝playerField；supplyList＝static List 字段类且 <clinit> 含 List.add＋读
        blockClass 静态；renderBlocks/icons＝GuiInventory ctor 链 getstatic 自型 static 字段→
        R.<init>(LX;)V；iconDraw＝R.a(LB;)V；tmField＝盘体 getfield main.X:LT; 且 T 有 (S)I；
        renderHelper＝盘体 INVOKESTATIC H.两枚 static()V（GL11 enable/disable 方向定 on/off）；
        terrainPath＝串面在位。任一键 miss＝整层不登（红线：置信不足宁缺）。
        newScreen＝agent 侧资产非 jar 事实＝本组不产，转正批按壳族手工指认。"""
        self.picker = None
        mc = self.main_cls
        fonts = set()
        for nm, c in self.C.items():
            if nm.startswith("java."):
                continue
            ms = c["methods"]
            if "a(Ljava/lang/String;III)V" in ms and "a(Ljava/lang/String;)I" in ms:
                fonts.add(nm)
        bases = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or nm == mc:
                continue
            ms = c["methods"]
            if not ("a(II)V" in ms and "a(III)V" in ms and "a(CI)V" in ms
                    and ("a(L%s;II)V" % slash(mc)) in ms):
                continue
            ft = [t for t, f, st in c["fields"] if not st]
            if (len([1 for t in ft if t == mc]) == 1
                    and len([1 for t in ft if t == "int"]) == 2
                    and len([1 for t in ft if t == "java.util.List"]) == 1
                    and len([1 for t in ft if t == "boolean"]) >= 1
                    and len([1 for t in ft if t in fonts]) == 1):
                bases.append(nm)
        if len(bases) != 1:
            self.ev.append("picker: base=%d cand (miss)" % len(bases))
            return
        base = bases[0]
        disp = [k for k in self.methods(mc) if k.endswith("(L%s;)V" % slash(base))]
        if len(disp) != 1:
            self.ev.append("picker: display=%d cand (miss)" % len(disp))
            return
        dkey = disp[0]
        dn = dkey[:dkey.index("(")]
        dd = dkey[dkey.index("("):]
        hosts = [self.creative] if self.creative else self.subs_of(self.base)
        dpat = re.compile(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:%s"
                          % (re.escape(slash(mc)), re.escape(dn), re.escape(dd)))
        ret = []
        for hcls in hosts:
            for k, body in self.methods(hcls).items():
                if not (k.endswith("()V") and body):
                    continue
                guis = [g for g in {n.replace("/", ".") for n in RE_NEW.findall(body)}
                        if g in self.C and self.C[g].get("super") == base]
                if guis and dpat.search(body):
                    ret.append((hcls, k, guis[0]))
        if len(ret) != 1:
            self.ev.append("picker: retarget=%d cand (miss)" % len(ret))
            return
        hcls, hk, gui = ret[0]
        pair = self._pair_cands()
        if len(pair) != 1:
            self.ev.append("picker: stack/block pair=%d cand (miss)" % len(pair))
            return
        K, B, bid, barr = pair[0]
        # 5O：K 无 (I)V＝早 0.31 栈形（放宽支命中）→ 写块构造制（PickerHooks blockCtor 路，
        # 1231 先例同键）；有 (I)V＝现行为逐字节不变。
        stack_no_id = "<init>(I)V" not in self.C[K]["methods"]
        invs = []
        for nm, c in self.C.items():
            fa = [f for t, f, st in c["fields"] if not st and t == "%s[]" % K]
            i2 = [f for t, f, st in c["fields"] if t == "int" and not st]
            if len(fa) == 1 and len(i2) == 1:
                invs.append((nm, fa[0], i2[0]))
        if len(invs) != 1:
            self.ev.append("picker: inventory=%d cand (miss)" % len(invs))
            return
        invCls, stackArr, sel = invs[0]
        players = [(nm, f) for nm, c in self.C.items()
                   for t, f, st in c["fields"] if not st and t == invCls]
        if len(players) != 1:
            self.ev.append("picker: playerClass=%d cand (miss)" % len(players))
            return
        pcls, invf = players[0]
        anc = set()
        x = self.C.get(pcls, {}).get("super")
        while x and x in self.C:
            anc.add(x)
            x = self.C[x].get("super")
        wld = []
        for t, f, st in self.C[mc]["fields"]:
            if st or t not in self.C or t == invCls:
                continue
            tc = self.C[t]
            if not any(tt == "byte[]" for tt, ff, s2 in tc["fields"]):
                continue
            for t2, f2, s2 in tc["fields"]:
                if s2:
                    continue
                if t2 == pcls or t2 in anc:
                    wld.append((f, t, f2, t2))
        if len(wld) != 1:
            self.ev.append("picker: world chain=%d cand (miss)" % len(wld))
            return
        wf, W, pf, U = wld[0]
        # supplyList＝Session 供源制式（主判据＝自身 <clinit> 建 ArrayList＋List.add＋读
        # blockClass 静态常量；兜底＝static List 字段被 Block 族 ≥3 类 getstatic 回登记形）。
        sup = self._supply_cands(B)
        if len(sup) != 1 and not (len(sup) > 1 and sup[0][2] > sup[1][2]):
            self.ev.append("picker: supply=%d cand (miss)" % len(sup))
            return
        if len(sup) > 1:
            self.ev.append("supply tiebreak: %s" % str(sup[:3]))
        S, sf = sup[0][0], sup[0][1]
        icket = next((k for k in self.methods(gui) if k.startswith("<init>")), "")
        gbody = self.body(gui, icket)
        rbs = []
        for kind, owner, name, desc in inv_sites(gbody, gui):
            m = re.match(r"\(L([\w./$]+);\)V", desc)
            if kind != "special" or name != "<init>" or not m:
                continue
            X = m.group(1).replace("/", ".")
            if X not in self.C:
                continue
            xs = [f for t, f, st in self.C[X]["fields"] if st and t == X]
            if len(xs) == 1:
                rbs.append((owner.replace("/", "."), X, xs[0]))
        if len(rbs) != 1:
            self.ev.append("picker: renderBlocks=%d cand (miss)" % len(rbs))
            return
        R, X, ifld = rbs[0]
        if ("a(L%s;)V" % slash(B)) not in self.methods(R):
            self.ev.append("picker: iconDraw absent on %s (miss)" % R)
            return
        gb_all = "\n".join(self.methods(gui).values())
        tms = self._tm_cands(gui)
        if len(tms) != 1:
            self.ev.append("picker: tmField=%d cand (miss)" % len(tms))
            return
        tmf, tmd, T = tms[0]
        tml = next(k for k in self.methods(T) if k.endswith("(Ljava/lang/String;)I"))
        tml = tml[:tml.index("(")] + ":(Ljava/lang/String;)I"
        hs = {}
        for kind, owner, name, desc in inv_sites(gb_all, gui):
            if kind == "static" and desc == "()V" and not owner.startswith("java/"):
                hs.setdefault(owner.replace("/", "."), set()).add(name)
        helper = None
        for H, names in hs.items():
            if len(names) != 2 or H not in self.C:
                continue
            on = off = None
            for k, body in self.C[H]["methods"].items():
                if k not in {n + "()V" for n in names}:
                    continue
                en = len(re.findall(r"GL11\.glEnable", body))
                di = len(re.findall(r"GL11\.glDisable", body))
                if en and not di:
                    on = k[:k.index("(")]
                elif di and not en:
                    off = k[:k.index("(")]
            if on and off:
                helper = (H, on, off)
        if helper is None:
            self.ev.append("picker: renderHelper miss (candidates=%d)" % len(hs))
            return
        H, on, off = helper
        if "/terrain.png" not in " ".join(RE_LDC_STR.findall(self.code_txt)):
            self.ev.append("picker: terrainPath absent (miss)")
            return
        self.picker = {
            "available": True,
            "mode": "rebuild",
            "pickerBase": slash(base),
            "displayMethod": fmtm(mc, dkey),
            "retargetMethod": fmtm(hcls, hk),
            "shapeHost": fmtm(hcls, hk),
            "shapeNew": slash(gui),
            "supplyList": "%s.%s:Ljava/util/List;" % (slash(S), sf),
            "rebuildRefs": {
                "worldField": "%s:L%s;" % (wf, slash(W)),
                "playerField": "%s:L%s;" % (pf, slash(U)),
                "playerClass": slash(pcls),
                "inventoryClass": slash(invCls),
                "inventoryField": "%s:L%s;" % (invf, slash(invCls)),
                "stackArrayField": "%s:[L%s;" % (stackArr, slash(K)),
                "selectedField": "%s:I" % sel,
                "stackClass": slash(K),
                "stackCtorDesc": ("(L%s;)V" % slash(B)) if stack_no_id else "(I)V",
                "blockClass": slash(B),
                "blockIdField": "%s:I" % bid,
                "blockArrayField": "%s:[L%s;" % (barr, slash(B)),
                "renderBlocksClass": slash(R),
                "iconsClass": slash(X),
                "iconsField": "%s:L%s;" % (ifld, slash(X)),
                "iconDrawMethod": "a:(L%s;)V" % slash(B),
                "tmField": "%s:L%s;" % (tmf, slash(T)),
                "tmLoadMethod": tml,
                "terrainPath": "/terrain.png",
                "renderHelperClass": slash(H),
                "lightOnMethod": "%s:()V" % on,
                "lightOffMethod": "%s:()V" % off,
            },
        }
        if stack_no_id:  # 5O 放宽支＝块构造写栈（PickerHooks blockCtor 路）
            self.picker["rebuildRefs"]["stackWriteMode"] = "blockCtor"
        # 5H pickerRefs 键组（design-picker-engine §2.2）：薄壳直链面＝基座字段名表（声明序
        # 第一/第二 int＝宽/高）＋基座覆写面（a(II)V/a(III)V＝识别母键，恒在）＋父链静态
        # 助手三元（(IIIII,I)V ∥ (Lfont;String;III)V）＋无参 ctor。任一键缺＝整组不产（宁缺）；
        # engine 开关非 jar 事实＝本组不产，转正批手工加。
        bc = self.C[base]
        nstat = [(t, f) for t, f, st in bc["fields"] if not st]
        mcf = [(f, t) for t, f in nstat if t == mc]
        intf = [f for t, f in nstat if t == "int"]
        blf = [f for t, f in nstat if t == "boolean"]
        fnt = [(f, t) for t, f in nstat if t in fonts]
        rect = text = None
        x = bc.get("super")
        while x and x in self.C:
            for k in self.C[x]["methods"]:
                # 助手名制式＝a（混淆名单字母；同名 b(IIIIII)V 系实例绘制法＝按名排除）
                if rect is None and k == "a(IIIIII)V":
                    rect = (x, "a")
                fdesc = "(L%s;Ljava/lang/String;III)V" % (
                    slash(fnt[0][1]) if len(fnt) == 1 else "\x00")
                if text is None and k.endswith(fdesc):
                    text = (x, k[:k.index("(")])
            x = self.C[x].get("super")
        if not (len(mcf) == 1 and len(intf) == 2 and len(blf) == 1 and len(fnt) == 1
                and rect and text and "<init>()V" in self.methods(base)):
            self.ev.append("pickerRefs: cand miss (mc=%d int=%d bool=%d font=%d rect=%s text=%s)"
                           % (len(mcf), len(intf), len(blf), len(fnt), bool(rect), bool(text)))
        else:
            self.picker["pickerRefs"] = {
                # 5P 换道（用户裁定 2026-12-22）：picker 供源默认＝注册表全扫描
                # （container blockScan 5J 同制，数据源 rebuildRefs.blockArrayField）；
                # 旧精选名单路＝键改 "blockList" 或删除即回。
                "supplyMode": "blockScan",
                "screenMc": "%s:L%s;" % (mcf[0][0], slash(mc)),
                "screenWidth": "%s:I" % intf[0],
                "screenHeight": "%s:I" % intf[1],
                "inputFlag": "%s:Z" % blf[0],
                "screenFont": "%s:L%s;" % (fnt[0][0], slash(fnt[0][1])),
                "drawHook": "a:(II)V",
                "clickHook": "a:(III)V",
                "rectHook": "%s|%s:(IIIIII)V" % (slash(rect[0]), rect[1]),
                "textHook": "%s|%s:(L%s;Ljava/lang/String;III)V" % (
                    slash(text[0]), text[1], slash(fnt[0][1])),
                "baseCtor": "()V",
            }

    # ---- 共用形状判据（group_P 母本抽取，group_Q 复用；picker 靶输出零变化） ----
    def _pair_cands(self):
        """栈/块 pair 形（5F-0b 母本）：K＝<init>(I)V＋2~4 非 static int＋<init>(LB;I)V 体
        恰读 B 一 int 字段；B＝static 自身数组恰一＋子类族≥5。返回 [(K, B, bid, barr)]。
        5O 放宽支（2026-12-22，in-20100104-2258 实证案）：早 0.31（≤0104）ItemStack 无
        <init>(I)V（四 ctor＝(LB;)V/(LB;I)V/(II)V/(LK;I)V）＝strict 零候选时兜底——
        K＝2~4 非 static int＋(LB;)V＋(LB;I)V 恰读 B 一 int 字段，B 判据同母本。
        strict 非空＝输出逐字节不变（在册靶零回归；金门亲验）。"""
        pair = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or "<init>(I)V" not in c["methods"]:
                continue
            ints = [f for t, f, st in c["fields"] if t == "int" and not st]
            if not (2 <= len(ints) <= 4):
                continue
            for k, body in c["methods"].items():
                m = re.match(r"<init>\(L([\w./$]+);I\)V$", k)
                if not m or not body:
                    continue
                B = m.group(1).replace("/", ".")
                if B not in self.C or len(self.subs_of(B)) < 5:
                    continue
                barr = [f for t, f, st in self.C[B]["fields"] if st and t == "%s[]" % B]
                ids = sorted({x for x in re.findall(
                    r"// Field %s\.([\w$]+):I" % re.escape(m.group(1)), body)})
                if len(barr) == 1 and len(ids) == 1:
                    pair.append((nm, B, ids[0], barr[0]))
        if pair:
            return pair
        for nm, c in self.C.items():  # 5O 放宽支（见 docstring）
            if nm.startswith("java.") or "<init>(I)V" in c["methods"]:
                continue
            ints = [f for t, f, st in c["fields"] if t == "int" and not st]
            if not (2 <= len(ints) <= 4):
                continue
            for k, body in c["methods"].items():
                m = re.match(r"<init>\(L([\w./$]+);I\)V$", k)
                if not m or not body:
                    continue
                B = m.group(1).replace("/", ".")
                if B not in self.C or len(self.subs_of(B)) < 5:
                    continue
                if "<init>(L%s;)V" % m.group(1) not in c["methods"]:
                    continue
                barr = [f for t, f, st in self.C[B]["fields"] if st and t == "%s[]" % B]
                ids = sorted({x for x in re.findall(
                    r"// Field %s\.([\w$]+):I" % re.escape(m.group(1)), body)})
                if len(barr) == 1 and len(ids) == 1:
                    pair.append((nm, B, ids[0], barr[0]))
        return pair

    def _supply_cands(self, B):
        """供源名单（group_P 母本）：主判据＝static List 字段类且 <clinit> 含 List.add＋读
        B 静态；兜底＝static List 字段被 Block 族 ≥3 类 getstatic 回登记形（refs≥5）。
        返回 [(cls, field, score)]。"""
        mc = self.main_cls
        sup = []
        for nm, c in self.C.items():
            if nm == mc or nm.startswith("java."):
                continue
            lf = [f for t, f, st in c["fields"] if st and t == "java.util.List"]
            cl = c["methods"].get("<clinit>()V", "")
            if lf and cl and "java/util/List.add" in cl and ("L%s;" % slash(B)) in cl:
                sup.append((nm, lf[0], 99))
        if not sup:
            suprefs = {}
            cur = None
            for line in self.code_txt.splitlines():
                hm = re.match(r"^\S.*\b(?:class|interface) ([\w.$]+)", line)
                if hm:
                    cur = hm.group(1)
                    continue
                m = re.search(r"getstatic\s+#\d+\s+// Field ([\w./$]+)\.([\w$]+):Ljava/util/List;", line)
                if m and cur:
                    suprefs.setdefault((m.group(1).replace("/", "."), m.group(2)), set()).add(cur)
            for (S, sf), refs in suprefs.items():
                if S == mc or S not in self.C or len(refs) < 5:
                    continue
                if len([1 for r in refs if self._in_tree(r, B)]) >= 3:
                    sup.append((S, sf, len(refs)))
            sup.sort(key=lambda x: -x[2])
        return sup

    def _tm_cands(self, gui):
        """纹理通道（group_P 母本）：盘体 getfield main.X:LT 且 T 有 (String)I。返回去重序表。"""
        tms = []
        for op, owner, f, d in field_sites("\n".join(self.methods(gui).values())):
            if op == "getfield" and d.startswith("L") and owner == slash(self.main_cls):
                T = dot(d[1:])
                if T in self.C and any(k.endswith("(Ljava/lang/String;)I")
                                       for k in self.methods(T)):
                    tms.append((f, d, T))
        return sorted(set(tms))

    # ---- Q 组：Indev 容器代 L2 containerRefs 键组（5I 盲推导，金标准＝0130/0223） ----
    def _rchain(self, B):
        """RenderBlocks/Icons 图标链（容器代全 jar 扫）：R 声明恰一 (LB;)V 法（5J 起不拘名）
        ＋ctor (LX;)V 且 X 恰一 static 自型字段。唯一＝(R, X, ifld, mname)，歧义/无＝None
        （rebuildRefs 缺键不产）。"""
        hits = set()
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            mnames = sorted({k[:k.index("(")] for k in c["methods"]
                             if k[k.index("("):] == "(L%s;)V" % slash(B)})
            if len(mnames) != 1:
                continue
            for k in c["methods"]:
                m = re.match(r"<init>\(L([\w./$]+);\)V$", k)
                if not m:
                    continue
                X = m.group(1).replace("/", ".")
                if X not in self.C:
                    continue
                xs = [f for t, f, st in self.C[X]["fields"] if st and t == X]
                if len(xs) == 1:
                    hits.add((nm, X, xs[0], mnames[0]))
        return next(iter(hits)) if len(hits) == 1 else None

    def _helper_jar(self):
        """光照助手（容器代全 jar 扫，0130 实证＝盘体无 INVOKESTATIC 调用路＝代形差）：
        恰两枚 static ()V 且一纯 glEnable 一纯 glDisable。唯一＝(H, on, off)，歧义＝None。"""
        static_v = defaultdict(set)
        cur = None
        for line in self.code_txt.splitlines():
            hm = re.match(r"^\S.*\b(?:class|interface) ([\w.$]+)", line)
            if hm:
                cur = hm.group(1)
                continue
            mm = re.match(r"^\s+(?:[\w.$]+ )*static (?:[\w.$]+ )*void ([\w$]+)\(\);", line)
            if mm and cur:
                static_v[cur].add(mm.group(1))
        hits = set()
        for nm, names in static_v.items():
            if nm.startswith("java.") or len(names) != 2:
                continue
            on = off = None
            for name in names:
                body = self.body(nm, name + "()V")
                en = len(re.findall(r"GL11\.glEnable", body))
                di = len(re.findall(r"GL11\.glDisable", body))
                if en and not di:
                    on = name
                elif di and not en:
                    off = name
            if on and off:
                hits.add((nm, on, off))
        return next(iter(hits)) if len(hits) == 1 else None

    def _entry_seq(self, body, eg, I, dkey, K=None):
        """入口指令序（序检，母本＝group_P retarget dpat 思路）：NEW eg → INVOKESPECIAL
        eg.<init>(LI)V｜(LI;LI;)V｜(LI;[LK;)V → INVOKEVIRTUAL display(LS;)V 依序在位
        （5M 后 Alpha 代＝lc(Lfy;[Leo;)V 背包＋栈形，中段 ALOAD0/GETFIELD 链序检天然放过）。"""
        dn, dd = dkey[:dkey.index("(")], dkey[dkey.index("("):]
        arg2 = "(?:L%s;|\\[L%s;)?" % (re.escape(slash(I)), re.escape(slash(K))) if K else "(?:L%s;)?" % re.escape(slash(I))
        st = 0
        for l in body.splitlines():
            if st == 0:
                m = RE_NEW.search(l)
                if m and m.group(1).replace("/", ".") == eg:
                    st = 1
            elif st == 1:
                if re.search(r"invokespecial\s+#\d+\s+// Method %s\.\"<init>\":\(L%s;%s\)V"
                             % (re.escape(slash(eg)), re.escape(slash(I)), arg2), l):
                    st = 2
            elif re.search(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:%s"
                           % (re.escape(slash(self.main_cls)), re.escape(dn), re.escape(dd)), l):
                return True
        return False

    def _backfill_keys(self, crefs, K):
        """5M-k 创造 9 格回填（a1.2.6 活证，用户在册 2026-12-20；5N 抽段共用）：
        L1.creativeClass 自带 (LX;)V 回填法＝bipush 9 循环＋new K＋[LK; 数组写＋
        Minecraft 玩家字段读（jt.b(eb)：ea.a 谱块写前 9 格，非空槽 count=1）。原生调用点＝
        进世界/重生路（install 在 le.c 尾赶不上）⇒ 产 backfillMethod/backfillPlayerField，
        install 尾反射打一次。非恰一＝不产（宁缺；infdev init()V 无参形天然不匹配＝零 diff 门保护）。"""
        mc = self.main_cls
        if not (getattr(self, "alpha_bf", False) and self.creative and self.creative in self.C):
            return
        bfs = []
        for mk in self.C[self.creative]["methods"]:
            if not re.match(r"[\w$]+\(L[\w./$]+\;\)V$", mk):
                continue
            b = self.C[self.creative]["methods"][mk]
            if (("bipush        9" in b or "iconst_9" in b)
                    and re.search(r"new\s+#\d+\s+// class %s\b" % re.escape(slash(K)), b)
                    and ("[L%s;" % slash(K)) in b
                    and re.search(r"// Field %s\.\w+:L" % re.escape(slash(mc)), b)):
                bfs.append(mk)
        if len(bfs) != 1:
            return
        mk = bfs[0]
        nm, desc = mk[:mk.index("(")], mk[mk.index("("):]
        # 真调用门（5M-k 收紧，0420/a1.0.1_01 误产案）：主类体必含经控制器基座
        # （或创造类自身）虚分派的同名法＝原生进世界/重生路真打此法（a1.2.6 iv.b:(Leb;)V
        # 双调用点实锤）；形似无人调＝不产（0420 d/c.a 无主类调用点＝拒，零 diff 门自洽）。
        owners = [o for o in (self.base, self.creative) if o]
        mcb = "\n".join(self.methods(mc).values())
        called = any(re.search(r"invokevirtual\s+#\d+\s+// Method %s\.%s:%s"
                               % (re.escape(slash(o)), re.escape(nm), re.escape(desc)),
                               mcb) for o in owners)
        if not called:
            return
        pm = re.search(r"// Field %s\.(\w+):L" % re.escape(slash(mc)),
                       self.C[self.creative]["methods"][mk])
        if pm:
            crefs["backfillMethod"] = "%s|%s|%s" % (slash(self.creative), nm, desc)
            crefs["backfillPlayerField"] = "%s:L%s;" % (pm.group(1),
                re.search(r"\(L([\w./$]+);\)V", mk).group(1))

    def group_Q(self):
        """container 形盘键组盲推导（代际盘语义戒律：0124 起＝container 语义；仅 group_P 未产
        L2 时跑）。核心链全有或全无（任一环歧义＝整层不登，宁缺勿错）：pair→K；invIface＝
        interface 六法形（(I)LK;/(II)LK;/(ILK;)V/()String 各恰一＋()I≥2）；G＝恰一非 static
        List＋恰一 K 字段＋恰二 int（5J 字母无关：click＝(III)V 体引 K 恰一、draw＝void (II)V|(IIF)V 体 getfield 双 int 恰一、宽高序＝ctor 常量 PUTFIELD 序）＋有超类；S＝G 超类（恰一
        main/2 int/1 boolean/1 font 字段，font＝(String,III)V＋(String)I 泛化名不拘）；Slot＝
        ctor (LG;LI;III)V（slotFields＝iload 3/4/5→putfield :I 实物字母；slotCanPlace＝()Z|
        (LK;)Z 恰一）；entryGui＝G 直系子类声明 (LI)V＋主类 NEW→INVOKESPECIAL→display 序钉唯一；
        entryPlayerField＝主类 P:LT 且 T（含祖先）声明 X:LU、U implements I（恰一）；hooks＝
        G.drawScreen 体自调用 ()V ∩ entryGui 覆写 恰二按序（bg 先）；B 择＝供源判据逐 pair 候选
        存活唯一（歧义→R.a(LB;)V 图标链介入）；stackFields＝K <init>(II)V iload1→id/iload2→count。
        rebuildRefs 逐键独立产（缺键不产＝0223 锚「不登不取证」同制）；engine 开关非 jar 事实＝
        不产（转正批手工加，对账走金标准侧白名单）。"""
        self.container = None
        if self.picker is not None:
            return
        mc = self.main_cls
        fonts = set()
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            ms = c["methods"]
            if any(k.endswith("(Ljava/lang/String;III)V") for k in ms) and \
               any(k.endswith("(Ljava/lang/String;)I") for k in ms):
                fonts.add(nm)
        pair = self._pair_cands()
        ks = {p[0] for p in pair}
        if len(ks) != 1:
            self.ev.append("container: stack cand=%d (miss)" % len(ks))
            return
        K = ks.pop()
        Ks = slash(K)
        # 5J 字母无关形判据（0327+ 字母漂移靶，实物＝0420 c/a/j＋0630 hj 对榫）：
        # G＝非 interface 有超类＋恰一 List＋恰一 K＋恰二 int（不拘字母）；
        # mouseClicked＝(III)V 且体引用 K 字段（光标栈态机）恰一（0630 b(III)V 空桩自灭）；
        # drawScreen＝void (II)V|(IIF)V 且体 getfield 双 int（居中算术）恰一
        # （0630 a(II)Lgq; 返回型非 V 自灭）；宽/高序＝ctor 常量 PUTFIELD 出现序
        # （176→width，166→height，实物 0130/0420/0630 三点对榫）。
        Gc = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface") or not c.get("super"):
                continue
            ms = c["methods"]
            nf = [(t, f) for t, f, st in c["fields"] if not st]
            ints = [f for t, f in nf if t == "int"]
            kfs = [f for t, f in nf if t == K]
            if not (len([1 for t, f in nf if t == "java.util.List"]) == 1
                    and len(kfs) <= 1
                    and len(ints) == 2):
                continue
            if kfs:
                kf = kfs[0]
                clicks = [k for k in ms
                          if k[k.index("("):] == "(III)V"
                          and re.search(r"// Field (?:[\w./$]+\.)?%s:L%s;"
                                        % (re.escape(kf), re.escape(Ks)), ms[k])]
            else:
                # 5M 泛化（后 Alpha 代＝a1.0.17+，可读源 a1.1.1 GuiContainer L44 对榫）：
                # 光标栈字段移出 GuiContainer→InventoryPlayer.draggedItemStack，G 无 K 字段；
                # click 形判据＝(III)V 体引任意 owner 的 :L<K>; 字段恰一。
                clicks = [k for k in ms
                          if k[k.index("("):] == "(III)V"
                          and re.search(r"// Field [\w./$]+\.[\w$]+:L%s;" % re.escape(Ks), ms[k])]
            draws = [k for k in ms
                     if k[k.index("("):] in ("(II)V", "(IIF)V")
                     and all(re.search(r"// Field (?:[\w./$]+\.)?%s:I\b" % re.escape(f), ms[k])
                             for f in ints)]
            ctor = ms.get("<init>()V", "")
            ip = []
            for l in ctor.splitlines():
                m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
                if m and m.group(1) in ints and m.group(1) not in ip:
                    ip.append(m.group(1))
            if len(clicks) == 1 and len(draws) == 1 and len(ip) == 2:
                Gc.append((nm, clicks[0], draws[0], ip))
        if len(Gc) != 1:
            self.ev.append("container: guiContainer=%d cand (miss)" % len(Gc))
            return
        G, gclick, gdraw, gints = Gc[0]
        gc = self.C[G]
        glst = [f for t, f, st in gc["fields"] if not st and t == "java.util.List"][0]
        # 5M：后 Alpha 代（a1.0.17+）G 无 K 字段（光标栈迁 InventoryPlayer）＝gk None 走
        # carriedInvField 路；旧代恰一 K 字段＝carriedField 路（0130/0223/Infdev 零回归）。
        gkl = [f for t, f, st in gc["fields"] if not st and t == K]
        gk = gkl[0] if gkl else None
        S = gc["super"]
        sc = self.C.get(S)
        if not sc:
            self.ev.append("container: screenBase absent (miss)")
            return
        nstat = [(t, f) for t, f, st in sc["fields"] if not st]
        mcf = [f for t, f in nstat if t == mc]
        intf = [f for t, f in nstat if t == "int"]
        blf = [f for t, f in nstat if t == "boolean"]
        fnt = [(f, t) for t, f in nstat if t in fonts]
        if not (len(mcf) == 1 and len(intf) == 2 and len(blf) == 1 and len(fnt) == 1):
            self.ev.append("container: screenBase fail mc=%d int=%d bool=%d font=%d (miss)"
                           % (len(mcf), len(intf), len(blf), len(fnt)))
            return
        font = fnt[0][1]
        invs = []
        for nm, c in self.C.items():
            if not c.get("iface"):
                continue
            ms = list(c["methods"])
            if (len([k for k in ms if k.endswith("(I)L%s;" % Ks)]) == 1
                    and len([k for k in ms if k.endswith("(II)L%s;" % Ks)]) <= 1
                    and len([k for k in ms if k.endswith("(IL%s;)V" % Ks)]) == 1
                    and len([k for k in ms if k.endswith("()Ljava/lang/String;")]) == 1
                    and len([k for k in ms if k.endswith("()I")]) >= 2):
                invs.append(nm)
        if len(invs) != 1:
            self.ev.append("container: invIface=%d cand (miss)" % len(invs))
            return
        I = invs[0]
        sck = "<init>(L%s;L%s;III)V" % (slash(G), slash(I))
        slots = [nm for nm, c in self.C.items() if not c.get("iface") and sck in c["methods"]]
        if len(slots) != 1:
            self.ev.append("container: slot=%d cand (miss)" % len(slots))
            return
        sl = slots[0]
        imap, last = {}, None
        for l in self.body(sl, sck).splitlines():
            m = re.search(r"\biload(?:_(\d)|\s+(\d+))\b", l)
            if m:
                last = int(m.group(1) if m.group(1) is not None else m.group(2))
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
            if m and last is not None:
                imap.setdefault(last, m.group(1))
                last = None
        if not all(s in imap for s in (3, 4, 5)) or len({imap[s] for s in (3, 4, 5)}) != 3:
            # 5M 后 Alpha 代（a1.0.17+，可读源 a1.1.1 Slot/SlotInventory）：slotNumber 存父类
            # Slot(LI;I)V ctor（iload2→putfield 唯一 int），x/y 存子类 ctor（iload4/5）＝两段
            # 合并；引擎 field(slotCls) 走超类链直读父字段面。
            if 3 not in imap and 4 in imap and 5 in imap:
                sup = self.C[sl].get("super")
                sc2 = self.C.get(sup)
                if sc2:
                    for k2, b2 in sc2["methods"].items():
                        if not k2.startswith("<init>(") or not b2:
                            continue
                        i2, last2 = {}, None
                        for l in b2.splitlines():
                            m = re.search(r"\biload(?:_(\d)|\s+(\d+))\b", l)
                            if m:
                                last2 = int(m.group(1) if m.group(1) is not None else m.group(2))
                                continue
                            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
                            if m and last2 is not None:
                                i2.setdefault(last2, m.group(1))
                                last2 = None
                        if len(i2.get(2, "")) > 0 and i2[2] not in (imap[4], imap[5]):
                            imap[3] = i2[2]
                            break
        if not all(s in imap for s in (3, 4, 5)) or len({imap[s] for s in (3, 4, 5)}) != 3:
            self.ev.append("container: slotFields iload map fail %s (miss)" % sorted(imap.items()))
            return
        dkeys = [k for k in self.methods(mc) if k.endswith("(L%s;)V" % slash(S))]
        if len(dkeys) != 1:
            self.ev.append("container: display=%d cand (miss)" % len(dkeys))
            return
        dkey = dkeys[0]
        # 5I-3 扩：合成代（0128/0129＝version-index 注「引入合成界面」行）GuiInventory
        # ctor＝(LI;LI;)V 双参（背包＋合成）且 NEW 宿主＝客户端玩家类（主类字段型）非主类
        # 本体——egs 双形并收；宿主＝主类优先，主类无命中方回退主类字段型类。
        Is = slash(I)
        egs = {}
        # 5I-3 勘正（r03 死码案）：subs_of 不含本体⇒G 自身 ctor（0128/0129 b/x＝GuiInventory
        # 本体 (LI;)V）不入候选，主类 d.f()V 真入口无命中＝回退主类字段型类误中死码
        # （g/a.a(LI;)V 全 jar 无调用方）；egs 含 G 本体后主类命中＝seqmc 过滤自收口。
        for s in [G] + self.subs_of(G):
            for ck in self.C[s]["methods"]:
                if re.match(r"<init>\(L%s;(?:L%s;)?\)V$" % (re.escape(Is), re.escape(Is)), ck) or \
                   re.match(r"<init>\(L%s;\[L%s;\)V$" % (re.escape(Is), re.escape(Ks)), ck):  # 5M 后 Alpha 代 (LI;[LK;)V
                    egs[s] = ck[ck.index("("):]
        hosts = [(mc, self.methods(mc))]
        for t, f, st in self.C[mc]["fields"]:
            if not st and t in self.C and t != mc:
                hosts.append((t, self.methods(t)))
        seq = [(h, k, e) for h, ms2 in hosts for k, body in ms2.items() if body
               for e in egs if self._entry_seq(body, e, I, dkey, K)]
        seqmc = [x for x in seq if x[0] == mc]
        if seqmc:
            seq = seqmc
        if not seq or len({e for _, _, e in seq}) != 1 or len({(h, k) for h, k, _ in seq}) != 1:
            self.ev.append("container: entry seq=%s cand (miss)"
                           % sorted({e for _, _, e in seq}))
            return
        ehost, emethod, eg = seq[0]
        # 5I-3 勘正（四窗目验案）：WHEEL 轮读点宿主可异于 ENTRY 宿主——0128/0129 合成代
        # ENTRY 落 g/a（无 getEventDWheel 读点），读点在主类 f()V；盲挂 ENTRY 宿主＝织入端
        # 整类作废连坐 ENTRY＋FLYTICK。wheelHost＝主类内含读点之唯一法；读点已在 entry
        # 宿主体内＝不登（0130 同宿主回退制式）。
        wheel_host = None
        if "org/lwjgl/input/Mouse.getEventDWheel" not in self.methods(ehost).get(emethod, ""):
            wkeys = [k for k, body in self.methods(mc).items()
                     if body and "org/lwjgl/input/Mouse.getEventDWheel" in body]
            if len(wkeys) == 1:
                wheel_host = fmtm(mc, wkeys[0])
            else:
                self.ev.append("container: wheelHost=%d cand (key miss)" % len(wkeys))
        Uset = {nm for nm, c in self.C.items() if I in (c.get("ifaces") or [])}
        pcand = []
        for t, f, st in self.C[mc]["fields"]:
            if st or t not in self.C:
                continue
            x, seen = t, set()
            while x and x in self.C and x not in seen:
                seen.add(x)
                for t2, f2, s2 in self.C[x]["fields"]:
                    if not s2 and t2 in Uset:
                        pcand.append((f, t, f2, t2))
                x = self.C[x].get("super")
        if len(pcand) != 1:
            self.ev.append("container: entryPlayerField=%d cand (miss)" % len(pcand))
            return
        P, T, X, U = pcand[0]
        # 5M 后 Alpha 代（a1.0.15+，本窗四族抽验全同形）：entry ctor＝(LI;[LK;)V——
        # 支内第二次 GETFIELD 链尾＝U 的 K[] 字段（en.c:[Leo;），entrySwap 九步态机 F3 段
        # ＝arg2 定源（同 a1.1.2 L3 entryArmorField 制式）。形含栈参而链验不过＝整层不登（宁缺）。
        entry_stacks = None
        if "[L%s;" % Ks in egs[eg]:
            # 支内定源＝INVOKESPECIAL eg.<init> 前向回扫首个 getfield :[L<K>;（F3 段紧邻位，
            # U 类多 K[] 字段＝不靠唯一性判据）；owner 必＝U，扫不到/型不符＝整层不登（宁缺）。
            elines = self.methods(ehost).get(emethod, "").splitlines()
            hit = None
            for li in range(len(elines) - 1, -1, -1):
                if re.search(r"invokespecial\s+#\d+\s+// Method %s\.\"<init>\":"
                             % re.escape(slash(eg)), elines[li]):
                    for j in range(li - 1, max(-1, li - 16), -1):
                        fm = re.search(r"getfield\s+#\d+\s+// Field ([\w./$]+)\.([\w$]+):\[L%s;"
                                       % re.escape(Ks), elines[j])
                        if fm:
                            hit = (fm.group(1).replace("/", "."), fm.group(2))
                            break
                    break
            if not hit or hit[0] != U:
                self.ev.append("container: entryStacks GETFIELD not found before ctor (miss)")
                return
            entry_stacks = "%s|%s:[L%s;" % (slash(U), hit[1], Ks)
        # 5M carried 双面（后 Alpha 代）：G 无 K 字段＝click 体外主引 :L<K>; 的 owner 类字段＝
        # carriedInvField（owner|name:desc）＋引擎 iu 实例链必备 playerInventoryField（T|X|LU;）。
        carried_extra = []
        if gk is None:
            cm = re.search(r"// Field ([\w./$]+)\.([\w$]+):L%s;" % re.escape(Ks), gc["methods"][gclick])
            if not cm or cm.group(1).replace("/", ".") not in self.C:
                self.ev.append("container: carried owner unresolvable (miss)")
                return
            owner = cm.group(1).replace("/", ".")
            chain, seen = U, set()
            while chain and chain in self.C and chain not in seen:
                seen.add(chain)
                if chain == owner:
                    break
                chain = self.C[chain].get("super")
            else:
                self.ev.append("container: carried owner %s not in U chain (miss)" % owner)
                return
            carried_extra = [
                ("carriedInvField", "%s|%s:L%s;" % (slash(cm.group(1)), cm.group(2), Ks)),
                ("playerInventoryField", "%s|%s|L%s;" % (slash(T), X, slash(U))),
            ]
        # 5M 泛化：bg 钩签名逐代漂移——indev/infdev＝()V（0223 d/d_），alpha＝(F)V
        # （GuiContainer.drawGuiContainerBackgroundLayer(float) 可读源 a1.0.1_01 L20 在位）；
        # 引擎 ShellFactory 端名+desc 锚面直读（beta a:(F)V 注释在册）＝消费面无需改。
        hooks = []
        for kind, owner, name, desc in inv_sites(self.body(G, gdraw), G):
            if (desc in ("()V", "(F)V", "(FII)V") and (not owner or owner.replace("/", ".") == G)
                    and name + desc in gc["methods"] and name + desc in self.C[eg]["methods"]):
                hooks.append("%s:%s" % (name, desc))
        if len(hooks) != 2:
            self.ev.append("container: hooks=%s cand (miss)" % hooks)
            return
        bg, fg = hooks
        bcands = []
        for nm, Bc, bid, barr in pair:
            if nm != K:
                continue
            sup = self._supply_cands(Bc)
            if len(sup) == 1 or (len(sup) > 1 and sup[0][2] > sup[1][2]):
                bcands.append((Bc, bid, barr, sup[0]))
        if len(bcands) > 1:
            bc2 = [b for b in bcands if self._rchain(b[0])]
            if len(bc2) == 1:
                bcands = bc2
        if len(bcands) != 1:
            self.ev.append("container: block/supply=%d cand (miss)" % len(bcands))
            return
        B, bid, barr, (Ss, Ssf, _) = bcands[0]
        imap2, last = {}, None
        for l in self.body(K, "<init>(II)V").splitlines():
            m = re.search(r"\biload(?:_(\d)|\s+(\d+))\b", l)
            if m:
                last = int(m.group(1) if m.group(1) is not None else m.group(2))
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
            if m and last in (1, 2):
                imap2.setdefault(last, m.group(1))
                last = None
        if 1 not in imap2 or 2 not in imap2 or imap2[1] == imap2[2]:
            self.ev.append("container: stackFields iload map fail %s (miss)" % sorted(imap2.items()))
            return
        # 5J 字母无关：H＝恰二枚 void (IIIIII)V 法（不拘名）；梯度择＝体含 iand 色分解支
        # （0420 c.l 实证 a=gradient iand=6 / b=rect iand=0；0130 b/m 金面对榫）。
        Hc = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            six = [k for k in c["methods"] if k[k.index("("):] == "(IIIIII)V"]
            if len(six) != 2:
                continue
            grad = [k for k in six if re.search(r"\biand\b", self.body(nm, k))]
            if len(grad) == 1:
                Hc.append((nm, grad[0], [k for k in six if k != grad[0]][0]))
        if len(Hc) > 1:
            pref = S.rsplit(".", 1)[0]
            Hc2 = [h for h in Hc if h[0].rsplit(".", 1)[0] == pref]
            if Hc2:
                Hc = Hc2
        if len(Hc) > 1:
            gb = "\n".join(self.methods(eg).values()) + "\n".join(gc["methods"].values())
            Hc2 = [h for h in Hc if slash(h[0]) in gb]
            if Hc2:
                Hc = Hc2
        if len(Hc) != 1:
            self.ev.append("container: guiTex H=%d cand (miss)" % len(Hc))
            return
        H, ggrad, grect = Hc[0]
        gs = [k for k in self.C[font]["methods"] if k.endswith("(Ljava/lang/String;III)V")]
        # 腿择＝无阴影支（5F-0e 坑族在册「字体腿借阴影支 a→b」反例）：阴影腿体自调另一
        # (String,III)V 腿＝排除；余恰一方可登。
        gs2 = []
        for k in gs:
            if re.search(r"invoke(?:virtual|special)\s+#\d+\s+// Method (?:%s\.)?[\w$]+:"
                         r"\(Ljava/lang/String;III\)V" % re.escape(slash(font)),
                         self.body(font, k)):
                continue
            gs2.append(k)
        if len(gs2) != 1:
            self.ev.append("container: guiDrawString=%d cand (miss)" % len(gs2))
            return
        scr = [f for t, f, st in self.C[mc]["fields"] if not st and t == S]
        # 5J 字母无关：主屏宽/高＝主类体内 Display.getWidth()/DisplayMode.getWidth() 后紧邻
        # PUTFIELD :I 之字段（0420/0130 金面皆 b/c，形判据自证同值）。
        def _disp_field(getter):
            hit = set()
            for k, body in self.methods(mc).items():
                if not body:
                    continue
                for mm in re.finditer(r"(?:invokestatic\s+#\d+\s+// Method org/lwjgl/opengl/"
                                      r"Display\.%s|invokevirtual\s+#\d+\s+// Method org/lwjgl/"
                                      r"opengl/DisplayMode\.%s):\(\)I" % (getter, getter), body):
                    fm = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b",
                                   body[mm.end():mm.end() + 260])
                    if fm:
                        hit.add(fm.group(1))
            return hit
        dw, dh = _disp_field("getWidth"), _disp_field("getHeight")
        mints = [f for t, f, st in self.C[mc]["fields"] if t == "int" and not st]
        if (len(scr) != 1 or len(dw) != 1 or len(dh) != 1 or dw == dh
                or not (dw <= set(mints) and dh <= set(mints))):
            self.ev.append("container: screenField=%d main wh fail dw=%s dh=%s (miss)"
                           % (len(scr), sorted(dw), sorted(dh)))
            return

        def mkey(k):
            return "%s:%s" % (k[:k.index("(")], k[k.index("("):])

        ms = list(self.C[I]["methods"])
        i2 = [k for k in ms if k.endswith("()I")]
        # 5M 后 Alpha 代：isItemValid 声明于父类 Slot（可读源 a1.1.1）＝超类链找首个
        # ()Z|(LK;)Z 恰一之代；引擎 method(slotCls) 同链反射面。
        canp, scur, seen = None, sl, set()
        while scur and scur in self.C and scur not in seen:
            seen.add(scur)
            kc = [k for k in self.C[scur]["methods"]
                  if k[k.index("("):] in ("()Z", "(L%s;)Z" % Ks)]
            if kc:
                canp = mkey(kc[0]) if len(kc) == 1 else None
                break
            scur = self.C[scur].get("super")
        if canp is None:
            self.ev.append("container: slotCanPlace=%s (miss)" % canp)
            return
        crefs = {
            "guiContainer": slash(G),
            "containerSlotsField": "%s:Ljava/util/List;" % glst,
            "slotClass": slash(sl),
            "slotCtorDesc": "(L%s;L%s;III)V" % (slash(G), slash(I)),
            "slotFields": {"slotNumber": "%s:I" % imap[3], "x": "%s:I" % imap[4],
                           "y": "%s:I" % imap[5]},
            "slotCanPlace": canp,
            "invIface": slash(I),
            # 五法代（0128/0129＝无减栈法，javap 实证）＝getDec 键不登；
            # 引擎 invGetDec 纯影子制＝零依赖在册（5I-3 勘案）。
            "invMethods": dict([("size", mkey(i2[0])),
                                ("get", mkey(next(k for k in ms if k.endswith("(I)L%s;" % Ks)))),
                                ("set", mkey(next(k for k in ms if k.endswith("(IL%s;)V" % Ks)))),
                                ("name", mkey(next(k for k in ms if k.endswith("()Ljava/lang/String;")))),
                                ("limit", mkey(i2[1]))]
                               + ([("getDec", mkey(next(k for k in ms
                                                        if k.endswith("(II)L%s;" % Ks))))]
                                  if any(k.endswith("(II)L%s;" % Ks) for k in ms) else [])
                               # 5J 炸窗案修（0420-r02 AbstractMethodError 活证）：0420+ 代
                               # IInventory 进化出第 7 法＝无参 void（d()V＝changed/update 语义，
                               # 0130 六法代无＝键不产，表驱动裁剪同制）；壳缺法＝Slot.c() 调
                               # inventory.d() 即炸，引擎 genInv changed 分支 no-op 承接。
                               + ([("changed", mkey(next(k for k in ms if k.endswith("()V"))))]
                                  if any(k.endswith("()V") for k in ms) else [])),
            "stackClass": slash(K),
            "stackFields": {"count": "%s:I" % imap2[2], "id": "%s:I" % imap2[1]},
            "stackCtorBlock": "(L%s;I)V" % slash(B),
            "stackCtorId": "(I)V",
            "blockClass": slash(B),
            "clickMethod": fmtm(G, gclick),
            "carriedField": ("%s:L%s;" % (gk, Ks)) if gk is not None else None,
            "screenField": "%s:L%s;" % (scr[0], slash(S)),
            "wheelCall": "org/lwjgl/input/Mouse|getEventDWheel|()I",
            "bgHook": bg,
            "fgHook": fg,
            "guiFields": {
                "width": "%s:I" % gints[0],
                "height": "%s:I" % gints[1],
                "screenW": "%s:I" % intf[0],
                "screenH": "%s:I" % intf[1],
                "mc": "%s:L%s;" % (mcf[0], slash(mc)),
                "font": "%s:L%s;" % (fnt[0][0], slash(font)),
                "allowUserInput": "%s:Z" % blf[0],
            },
            "guiTexRect": "%s|%s" % (slash(H), mkey(grect)),
            "guiGradient": "%s|%s" % (slash(H), mkey(ggrad)),
            "guiDrawString": "%s|%s" % (slash(font), mkey(gs2[0])),
            "mcDisplayWidth": "%s:I" % next(iter(dw)),
            "mcDisplayHeight": "%s:I" % next(iter(dh)),
            "dragPoll": "bgHook",
            "supplyMode": "blockList",
        }
        if crefs["carriedField"] is None:  # 5M 后 Alpha 代＝carriedInvField＋playerInventoryField 双面
            del crefs["carriedField"]
            crefs.update(carried_extra)
        # 5J blockScan 供源键＝Block 自身 static 注册表数组（0420 x.c／0616 y.b／0627 gi.b，
        # 0630 gs.n 同形）。a()I 在得性过滤系 0630 代专属面——5J 全代 B 无 ()I＝纯非空 ID 序
        # 扫描（时代忠实：0624 彩色羊毛整版移除即自然缺席）。歧义/无＝不产键（宁缺）。
        arrf = [f for t, f, st in self.C[B]["fields"] if st and t == B + "[]"]
        if len(arrf) == 1:
            crefs["supplyArray"] = "%s.%s:[L%s;" % (slash(B), arrf[0], slash(B))
        # 5J 物品枚补面（0630 ge.c[256..] 同制）＝Item 取 placeRefs.useMethod receiver 精确位
        # （0627/0629 根包同形类歧义活证＝包扫弃用）＋该类恰一 static 自型数组＋K 有 (LI;)V ctor；
        # 任一不满足＝不产键（盘＝纯块扫描，宁缺）。
        icls = None
        if getattr(self, "place", None) and self.place.get("useMethod"):
            icls = self.place["useMethod"].split("|")[0].replace("/", ".")
        if icls in self.C and icls != B and icls != K:
            ia = [f for t, f, st in self.C[icls]["fields"] if st and t == icls + "[]"]
            if len(ia) == 1 and ("<init>(L%s;)V" % slash(icls)) in self.C[K]["methods"]:
                crefs["itemClass"] = slash(icls)
                crefs["supplyItemArray"] = "%s.%s:[L%s;" % (slash(icls), ia[0], slash(icls))
        elif icls == K or icls not in self.C:
            # 5M fallback（Alpha 案族，本窗实锤）：Alpha useItem 委托形＝stack.a(player,world,IIII)Z
            # 且 Item 分发在 stack 体内⇒useMethod.owner 命中 K 本身，主判据必拒（icls==K）。
            # 候选 X＝K 无参方法返回型（X≠B、X≠K、非 java.*）∧ X 恰一 static 自型数组
            # ∧ K 恰一 <init>(LX;)V ∧ X <init>(I)V 体含 sipush 256（注册表 256 偏移实锤：
            # a1.0.16_02 dd.c／a1.0.1_01 gi.c 同形）；候选≠1＝不产（宁缺）。主判据在位不走此路
            # ＝5J 零 diff 门保护。
            xs = set()
            for mk in self.C[K]["methods"]:
                m = re.match(r"[\w$]+\(\)L([\w.$]+);$", mk)
                if not m:
                    continue
                r = m.group(1)
                if r in (B, K) or r.startswith("java.") or r not in self.C:
                    continue
                xa = [f for t, f, st in self.C[r]["fields"] if st and t == r + "[]"]
                kc = [k2 for k2 in self.C[K]["methods"] if k2 == "<init>(L%s;)V" % slash(r)]
                xb = self.C[r]["methods"].get("<init>(I)V", "")
                if len(xa) == 1 and len(kc) == 1 and re.search(r"sipush\s+256\b", xb):
                    xs.add((r, xa[0]))
            if len(xs) == 1:
                r, fa = xs.pop()
                crefs["itemClass"] = slash(r)
                crefs["supplyItemArray"] = "%s.%s:[L%s;" % (slash(r), fa, slash(r))
        # 5M-j 屏事件泵键（a1.2.6-r05 活证；制式承 b1.6.6 r07 mouseEventHook 先例）：Alpha
        # runTick `if(p!=null) p.d()` 泵先于轮读点抽干 Mouse.next 队列＝@198 stealWheel 开盘态
        # 不可达（盘侧滑轮无消费）。判据＝S（GuiScreen 基）恰一 ()V 法体含 Mouse.next 泵 ∧
        # 轮读宿主（mc 内含 getEventDWheel 之法）在读点之前调该泵 ⇒ 产 mouseEventHook＝泵内
        # Mouse.next 后首个自调 per-event 鼠标法（壳覆写＝dWheel≠0 交 Core.wheel＋吞，
        # ＝0 透传 super；b1.6.6 r07 同制式，ShellFactory 既有消费面零新增）。形不符＝不产
        # （0130/0420 吞轮实测可用＝天然不触发，零 diff 门保护；宁缺）。
        pumps = [k for k, b in self.C[S]["methods"].items()
                 if k.endswith("()V") and "Mouse.next" in b]
        if len(pumps) == 1:
            pk = pumps[0]
            pbody = self.C[S]["methods"][pk]
            m = re.search(r"Mouse\.next", pbody)
            mev = None
            if m:
                mm = re.search(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?([\w$]+):\(\)V"
                               % re.escape(slash(S)), pbody[m.end():])
                mev = mm.group(1) if mm else None
            rt = [k for k, b in self.methods(mc).items() if "getEventDWheel" in b]
            if mev and len(rt) == 1:
                rbody = self.methods(mc)[rt[0]]
                ip = rbody.find("// Method %s.%s:()V" % (slash(S), pk[:pk.index("(")]))
                iw = rbody.find("getEventDWheel")
                if 0 <= ip < iw:
                    crefs["mouseEventHook"] = "%s:()V" % mev
        # 5M-k 创造 9 格回填（a1.2.6 活证，用户在册 2026-12-20）：判据抽段＝_backfill_keys
        # （5N 与 group_R Beta 面共用；逐行等价迁移＝老金门零 diff 保护）。
        self._backfill_keys(crefs, K)
        # 5J 基岩门键＝placeHost（clickMouse）体恰一对 GETSTATIC B.f + IF_ACMPEQ
        # （25 靶实证每靶恰一；运行时审计 23 靶全中＝该字段即 registry[7]，0627/0629 同族代）。
        # 0420 代无原生 gameMode 门（0630 系 ARM 路），b1.8 基座瞬破含基岩＝引擎 PLACE 织
        # 把该 GETSTATIC 换发 ACONST_NULL+NOP×2（等长 3 字节＝帧零扰动）。非恰一＝不产键（宁缺）。
        ph = (self.place or {}).get("placeHost")
        if ph:
            po, pn, pd = ph.split("|")
            pbody = self.methods(po.replace("/", ".")).get(pn + pd, "")
            plines = pbody.splitlines()
            bhits = []
            for li, ln in enumerate(plines):
                bm = re.search(r"getstatic\s+#\d+\s+// Field (?:%s\.)?(\w+):L%s;"
                               % (re.escape(slash(B)), re.escape(slash(B))), ln)
                if bm and li + 1 < len(plines) and "if_acmpeq" in plines[li + 1]:
                    bhits.append(bm.group(1))
            if len(bhits) == 1:
                crefs["bedrockField"] = "%s:L%s;" % (bhits[0], slash(B))
        if gdraw != "a(II)V":
            # 5J：drawScreen 键＝字母/形制偏离金面默认（a(II)V）才登（0130 金面零回归；
            # 0313 起 (IIF)V 代＋0327+ 字母漂移代皆在册）。
            crefs["drawScreen"] = "%s:%s" % (gdraw[:gdraw.index("(")], gdraw[gdraw.index("("):])
        if wheel_host:
            crefs["wheelHost"] = wheel_host
        rb = {"stackClass": slash(K), "stackCtorDesc": "(I)V",
              "blockClass": slash(B), "blockIdField": "%s:I" % bid,
              "blockArrayField": "%s:[L%s;" % (barr, slash(B)),
              "inventoryField": "%s:L%s;" % (X, slash(U)),
              "playerClass": slash(T), "inventoryClass": slash(U)}
        anc = set()
        x = self.C.get(T, {}).get("super")
        while x and x in self.C:
            anc.add(x)
            x = self.C[x].get("super")
        wld = []
        for t, f, st in self.C[mc]["fields"]:
            if st or t not in self.C or t == U:
                continue
            tc = self.C[t]
            if not any(tt == "byte[]" for tt, ff, s2 in tc["fields"]):
                continue
            for t2, f2, s2 in tc["fields"]:
                if s2:
                    continue
                if t2 == T or t2 in anc:
                    wld.append((f, t, f2, t2))
        if len(wld) == 1:
            rb["worldField"] = "%s:L%s;" % (wld[0][0], slash(wld[0][1]))
            rb["playerField"] = "%s:L%s;" % (wld[0][2], slash(wld[0][3]))
        else:
            self.ev.append("container: world chain=%d cand (rebuild key miss)" % len(wld))
        ka = [f for t, f, st in self.C[U]["fields"] if not st and t == "%s[]" % K]
        if len(ka) == 1:
            rb["stackArrayField"] = "%s:[L%s;" % (ka[0], Ks)
        else:
            self.ev.append("container: stackArray=%d cand (rebuild key miss)" % len(ka))
        ui = [f for t, f, st in self.C[U]["fields"] if not st and t == "int"]
        if len(ui) == 1:
            rb["selectedField"] = "%s:I" % ui[0]
        rch = self._rchain(B)
        if rch:
            R, Xc, ifld, rname = rch
            rb["renderBlocksClass"] = slash(R)
            rb["iconsClass"] = slash(Xc)
            rb["iconsField"] = "%s:L%s;" % (ifld, slash(Xc))
            rb["iconDrawMethod"] = "%s:(L%s;)V" % (rname, slash(B))
        else:
            self.ev.append("container: rchain miss (rebuild key miss)")
        tms = self._tm_cands(eg)
        if len(tms) == 1:
            tmf, tmd, Tm = tms[0]
            rb["tmField"] = "%s:L%s;" % (tmf, slash(Tm))
            tml = next(k for k in self.methods(Tm) if k.endswith("(Ljava/lang/String;)I"))
            rb["tmLoadMethod"] = tml[:tml.index("(")] + ":(Ljava/lang/String;)I"
        else:
            self.ev.append("container: tmField=%d cand (rebuild key miss)" % len(tms))
        if "/terrain.png" in " ".join(RE_LDC_STR.findall(self.code_txt)):
            rb["terrainPath"] = "/terrain.png"
        helper = self._helper_jar()
        if helper:
            Hh, on, off = helper
            rb["renderHelperClass"] = slash(Hh)
            rb["lightOnMethod"] = "%s:()V" % on
            rb["lightOffMethod"] = "%s:()V" % off
        self.container = {
            "available": True,
            "mode": "container",
            "entryMethod": fmtm(ehost, emethod),
            "entryGui": slash(eg),
            "guiCtorDesc": egs[eg],
            "entryPlayerField": "%s:L%s;" % (P, slash(T)),
            "entryInventoryField": "%s|%s:L%s;" % (slash(T), X, slash(U)),
            "entryStacksField": entry_stacks,
            "containerRefs": crefs,
            "pickerBase": slash(S),
            "displayMethod": fmtm(mc, dkey),
            "supplyList": "%s.%s:Ljava/util/List;" % (slash(Ss), Ssf),
            "shapeHost": fmtm(ehost, emethod),
            "shapeNew": slash(eg),
            "rebuildRefs": rb,
            "notes": "group_Q 容器代盲推导（5I，金标准＝0130/0223 逐键对账 FAIL=0 门在册）；"
                     "engine 开关非 jar 事实＝转正批手工加；rebuildRefs 缺键＝本代不触/歧义不登。",
        }

    # ---- R 组：Beta 段容器代 L2 containerRefs 键组（5N 盲推导，金标准＝b1.6.6） ----
    def _beta_stack(self):
        """Beta 代 K/B/IT 三元形（5N，实物对榫＝b1.6.6 iw／b1.0 fy）：K＝非 interface＋2~4 枚
        非 static int＋<init>(III)V（stackFields iload 源）＋恰一 ()LK;（copy）。
        IT（Item）＝<init>(LI;)V 参型：恰一 static 自型数组＋<init>(I)V 体 sipush 256 注册表
        偏移＋K 恰一 ()LI; 取型法；B（Block）＝<init>(LB;I)V 参型：恰一 static 自型数组＋
        子类族≥5＋ctor 体恰读 B 一 int 字段＋B≠IT（b1.6.6 活证＝gk 亦满足 Block 形，
        (Lgk;I)V 委托 ctor 混入＝须先钉 IT 再排除）。Indev 制 _pair_cands 对 Beta 不适用＝
        活证：b1.6.6 iw 无 <init>(I)V。返回 [(K, B, IT, barr, iarr)]。"""
        hits = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            ints = [f for t, f, st in c["fields"] if t == "int" and not st]
            if not (2 <= len(ints) <= 4) or "<init>(III)V" not in c["methods"]:
                continue
            ms = c["methods"]
            its = []
            for k in ms:
                m = re.match(r"<init>\(L([\w./$]+);\)V$", k)
                if not m:
                    continue
                IT = m.group(1).replace("/", ".")
                if IT not in self.C or IT == nm or IT.startswith("java."):
                    continue
                iarr = [f for t, f, st in self.C[IT]["fields"] if st and t == "%s[]" % IT]
                if len(iarr) != 1 or len([k2 for k2 in ms
                                          if k2 == "<init>(L%s;)V" % slash(IT)]) != 1:
                    continue
                if not re.search(r"sipush\s+256\b",
                                 self.C[IT]["methods"].get("<init>(I)V", "")):
                    continue
                if len([k2 for k2 in ms
                        if k2[k2.index("("):] == "()L%s;" % slash(IT)]) != 1:
                    continue
                its.append((IT, iarr[0]))
            bs = []
            icand = tuple(i for i, _ in its)
            for k, body in ms.items():
                m = re.match(r"<init>\(L([\w./$]+);I\)V$", k)
                if not m or not body:
                    continue
                B = m.group(1).replace("/", ".")
                if B not in self.C or B == nm or B in icand or len(self.subs_of(B)) < 5:
                    continue
                barr = [f for t, f, st in self.C[B]["fields"] if st and t == "%s[]" % B]
                ids = sorted({x for x in re.findall(
                    r"// Field %s\.([\w$]+):I" % re.escape(m.group(1)), body)})
                if len(barr) == 1 and len(ids) == 1:
                    bs.append((B, barr[0]))
            if len(bs) == 1 and len(its) == 1 and \
               len([k for k in ms if k[k.index("("):] == "()L%s;" % slash(nm)]) == 1:
                hits.append((nm, bs[0][0], its[0][0], bs[0][1], its[0][1]))
        return hits

    def group_R(self):
        """Beta 段 L2 container 形盲推导（5N，金标准＝b1.6.6 逐键对账 FAIL=0 门在册；仅
        --beta-shape 且 group_P/group_Q 未产 L2 时跑）。形漂移六条（考古仓 src-minecraft-beta-1.1
        GuiContainer.java 实证，PROGRESS §本窗）：①G 无 List（槽表在 Container 类＝addSlot 体
        gn.a=e.size() 双钉）；②G＝abstract＋有超类＋恰二 int（ctor sipush 176/166 PUTFIELD 序）
        ＋恰一 Container 基类型字段；③光标栈在 InventoryPlayer 方法面（carriedGet＝()LK; 体直读
        :LK; 字段支，数组元读支自灭）；④mouseClicked (III)V 体＝转调控制器（无 K 字段直引＝
        Indev click 判据必零中）；⑤entryGui ctor＝(Lplayer;)V 单参；⑥backfill 二键承 alpha_bf
        门（_backfill_keys 共用段）。核心链全有或全无（歧义＝整层不登，宁缺勿错）；逐键独立
        面＝containerDrag（b1.0~b1.4 代缺位＝键不产）。"""
        if not getattr(self, "beta_shape", False):
            return
        if self.picker is not None or getattr(self, "container", None) is not None:
            return
        mc = self.main_cls
        fonts = set()
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            ms = c["methods"]
            if any(k.endswith("(Ljava/lang/String;III)V") for k in ms) and \
               any(k.endswith("(Ljava/lang/String;)I") for k in ms):
                fonts.add(nm)

        def dsc(k):
            return k[k.index("("):]

        def mkey(k):
            return "%s:%s" % (k[:k.index("(")], k[k.index("("):])

        # 1) K/B/IT 三元
        stk = self._beta_stack()
        if len(stk) != 1:
            self.ev.append("beta: stack cand=%d (miss)" % len(stk))
            return
        K, B, IT, barr, iarr = stk[0]
        Ks, Bs, ITs = slash(K), slash(B), slash(IT)
        # 2) invIface＝interface 八法形（按返回型＋参型判，d_/y_/a_ 长名代字母无关）
        invs = []
        for nm, c in self.C.items():
            if not c.get("iface"):
                continue
            ms = list(c["methods"])
            if (len([k for k in ms if dsc(k) == "(I)L%s;" % Ks]) == 1
                    and len([k for k in ms if dsc(k) == "(II)L%s;" % Ks]) == 1
                    and len([k for k in ms if dsc(k) == "(IL%s;)V" % Ks]) == 1
                    and len([k for k in ms if dsc(k) == "()Ljava/lang/String;"]) == 1
                    and len([k for k in ms if dsc(k) == "()I"]) == 2
                    and len([k for k in ms if dsc(k) == "()V"]) == 1
                    and len([k for k in ms
                             if re.match(r"^[\w$]+\(L[\w./$]+\;\)Z$", k)]) == 1):
                invs.append(nm)
        if len(invs) != 1:
            self.ev.append("beta: invIface=%d cand (miss)" % len(invs))
            return
        I = invs[0]
        Is = slash(I)
        # 3) Slot＝ctor (LI;III)V 恰一＋自声明 I 型库存字段（真基座 Slot 四件套自声明；
        #    转发子类 ctor 同形零字段＝b1.4 双候选活证 rs extends fi，收形剔之）
        sck = "<init>(L%s;III)V" % Is
        slots = [nm for nm, c in self.C.items()
                 if not c.get("iface") and sck in c["methods"]
                 and len([1 for t, f, st in c["fields"] if t == I and not st]) == 1]
        if len(slots) != 1:
            self.ev.append("beta: slot=%d cand (miss)" % len(slots))
            return
        sl = slots[0]
        # 4) Container 基类＝click (II?ZLP;)LK; 恰一＋add (LS;)V 恰一＋canInteract (LP;)Z 恰一
        # ＋≥1 List 字段（槽表在容器＝Beta 代特征）；控制器基座 nx 同含 click 形＝add 判据自灭。
        Cc = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface"):
                continue
            ms = c["methods"]
            if not [f for t, f, st in c["fields"] if t == "java.util.List" and not st]:
                continue
            clk = [k for k in ms
                   if re.match(r"^[\w$]+\(II(?:Z)?L([\w./$]+);\)L%s;$" % re.escape(Ks), k)]
            if len(clk) != 1:
                continue
            P = re.match(r"^[\w$]+\(II(?:Z)?L([\w./$]+);\)L%s;$" % re.escape(Ks), clk[0]).group(1)
            P = P.replace("/", ".")
            add = [k for k in ms if dsc(k) == "(L%s;)V" % slash(sl)]
            can = [k for k in ms if dsc(k) == "(L%s;)Z" % slash(P)]
            if len(add) == 1 and len(can) == 1:
                Cc.append((nm, clk[0], P, add[0], can[0]))
        if len(Cc) != 1:
            self.ev.append("beta: containerClass=%d cand (miss)" % len(Cc))
            return
        Ccls, cclick, P, cadd, ccan = Cc[0]
        Ps, Cs = slash(P), slash(Ccls)
        if P not in self.C:
            self.ev.append("beta: playerClass unresolvable (miss)")
            return
        drg = [k for k in self.methods(Ccls) if dsc(k) == "(L%s;IIZ)V" % Ks]
        # 5) G＝abstract＋有超类＋恰二 int＋恰一 Container 字段＋draw (IIF)V 体 getfield 双 int
        # ＋mouseClicked＝(III)V 体转调控制器返栈法（b1.6.6 nx.a(IIIZLgq;)Liw;／b1.0
        # ji.a(IIILeh;)Lfy;＝代形差皆中；mouseMovedOrUp 空桩自灭）
        Gc = []
        for nm, c in self.C.items():
            if nm.startswith("java.") or c.get("iface") or not c.get("abstract") \
                    or not c.get("super"):
                continue
            ms = c["methods"]
            nf = [(t, f) for t, f, st in c["fields"] if not st]
            ints = [f for t, f in nf if t == "int"]
            cfs = [f for t, f in nf if t == Ccls]
            if not (len(ints) == 2 and len(cfs) == 1):
                continue
            draws = [k for k in ms
                     if dsc(k) == "(IIF)V"
                     and all(re.search(r"// Field (?:[\w./$]+\.)?%s:I\b" % re.escape(f), ms[k])
                             for f in ints)]
            clicks = [k for k in ms
                      if dsc(k) == "(III)V"
                      and re.search(r"invokevirtual\s+#\d+\s+// Method (?:[\w./$]+\.)?[\w$]+:"
                                    r"\([IZL\w./$;]*L%s;\)L%s;" % (re.escape(Ps), re.escape(Ks)),
                                    ms[k])]
            if len(draws) == 1 and len(clicks) == 1:
                Gc.append((nm, clicks[0], draws[0], cfs[0]))
        if len(Gc) != 1:
            self.ev.append("beta: guiContainer=%d cand (miss)" % len(Gc))
            return
        G, gclick, gdraw, gcf = Gc[0]
        gc = self.C[G]
        gints = [f for t, f, st in gc["fields"] if not st and t == "int"]
        # 宽高序＝ctor 常量 PUTFIELD 序（176→width，166→height）
        ctor = next((k for k in gc["methods"] if k.startswith("<init>")), "")
        cmap, last = {}, None
        for l in gc["methods"].get(ctor, "").splitlines():
            m = re.search(r"\b(?:bipush|sipush)\s+(\d+)\b", l)
            if m:
                last = int(m.group(1))
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
            if m and last is not None and m.group(1) in gints:
                cmap[last] = m.group(1)
                last = None
        if cmap.get(176) is None or cmap.get(166) is None or cmap[176] == cmap[166]:
            self.ev.append("beta: gui wh ctor consts fail %s (miss)" % sorted(cmap.items()))
            return
        S = gc["super"]
        sc = self.C.get(S)
        if not sc:
            self.ev.append("beta: screenBase absent (miss)")
            return
        nstat = [(t, f) for t, f, st in sc["fields"] if not st]
        mcf = [f for t, f in nstat if t == mc]
        intf = [f for t, f in nstat if t == "int"]
        blf = [f for t, f in nstat if t == "boolean"]
        fnt = [(f, t) for t, f in nstat if t in fonts]
        if not (len(mcf) == 1 and len(intf) == 2 and len(blf) == 1 and len(fnt) == 1):
            self.ev.append("beta: screenBase fail mc=%d int=%d bool=%d font=%d (miss)"
                           % (len(mcf), len(intf), len(blf), len(fnt)))
            return
        font = fnt[0][1]
        # 6) 槽表双钉＝addSlot 体「getfield List → List.size → putfield 槽 int」序（du.e＋gn.a；
        # 三 List 字段代＝d/g 不入此序）
        abody = self.body(Ccls, cadd)
        lastl, slotsf, slotnum = None, None, None
        for l in abody.splitlines():
            m = re.search(r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):Ljava/util/List;", l)
            if m:
                lastl = m.group(1)
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
            if m and lastl is not None and slotnum is None:
                slotsf, slotnum = lastl, m.group(1)
        lint = [f for t, f, st in self.C[Ccls]["fields"] if t == "java.util.List" and not st]
        sint = [f for t, f, st in self.C[sl]["fields"] if t == "int" and not st]
        if slotsf not in lint or slotnum not in sint:
            self.ev.append("beta: slotsField/slotNumber pin fail %s/%s (miss)" % (slotsf, slotnum))
            return
        # 7) Slot ctor iload 形：x=iload3、y=iload4、inventory=aload1→putfield :LI;
        imap, invf, lasta = {}, None, None
        for l in self.body(sl, sck).splitlines():
            m = re.search(r"\b(?:iload|aload)(?:_(\d)|\s+(\d+))\b", l)
            if m:
                lasta = int(m.group(1) if m.group(1) is not None else m.group(2))
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):(I|L%s;)\s*$"
                          % re.escape(Is), l)
            if m and lasta is not None:
                if m.group(2) == "I":
                    imap.setdefault(lasta, m.group(1))
                else:
                    invf = m.group(1)
                lasta = None
        if 3 not in imap or 4 not in imap or imap[3] == imap[4] or not invf:
            self.ev.append("beta: slotFields iload map fail %s inv=%s (miss)"
                           % (sorted(imap.items()), invf))
            return
        canp = None
        kc = [k for k in self.methods(sl) if dsc(k) == "(L%s;)Z" % Ks]
        if len(kc) == 1:
            canp = mkey(kc[0])
        else:
            kc = [k for k in self.methods(sl) if dsc(k) == "()Z"]
            if len(kc) == 1:
                canp = mkey(kc[0])
        if canp is None:
            self.ev.append("beta: slotCanPlace fail (miss)")
            return
        # 8) stackFields＝<init>(III)V iload1→id／iload2→count／iload3→damage
        kmap, lastl2 = {}, None
        for l in self.body(K, "<init>(III)V").splitlines():
            m = re.search(r"\biload(?:_(\d)|\s+(\d+))\b", l)
            if m:
                lastl2 = int(m.group(1) if m.group(1) is not None else m.group(2))
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b", l)
            if m and lastl2 in (1, 2, 3):
                kmap.setdefault(lastl2, m.group(1))
                lastl2 = None
        if not all(s in kmap for s in (1, 2, 3)) or len({kmap[s] for s in (1, 2, 3)}) != 3:
            self.ev.append("beta: stackFields iload map fail %s (miss)" % sorted(kmap.items()))
            return
        getter = next((k for k in self.methods(K) if dsc(k) == "()L%s;" % ITs), "")
        mx = [k for k in self.methods(K)
              if dsc(k) == "()I"
              and re.search(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:\(\)L%s;"
                            % (re.escape(Ks), re.escape(getter[:getter.index("(")]),
                               re.escape(ITs)), self.body(K, k))
              and re.search(r"invokevirtual\s+#\d+\s+// Method %s\.[\w$]+:\(\)I"
                            % re.escape(ITs), self.body(K, k))]
        if len(mx) != 1:
            self.ev.append("beta: stackMaxMethod=%d cand (miss)" % len(mx))
            return
        cpy = [k for k in self.methods(K) if dsc(k) == "()L%s;" % Ks]
        if len(cpy) != 1:
            self.ev.append("beta: stackCopyMethod=%d cand (miss)" % len(cpy))
            return
        # 9) 光标方法面＝InventoryPlayer（P 上恰一 I 实现类型字段）＋carriedGet/Set
        Uset = {nm for nm, c in self.C.items()
                if not c.get("iface") and I in (c.get("ifaces") or [])}
        ipf = [(f, t) for t, f, st in self.C[P]["fields"] if not st and t in Uset]
        if len(ipf) != 1:
            self.ev.append("beta: inventoryPlayer=%d cand (miss)" % len(ipf))
            return
        invf2, U = ipf[0]
        cget = [k for k in self.methods(U)
                if dsc(k) == "()L%s;" % Ks
                and re.search(r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?[\w$]+:L%s;"
                              % re.escape(Ks), self.body(U, k))]
        cset = [k for k in self.methods(U) if dsc(k) == "(L%s;)V" % Ks]
        if len(cget) != 1 or len(cset) != 1:
            self.ev.append("beta: carried get=%d set=%d (miss)" % (len(cget), len(cset)))
            return
        # 10) 盘体钩子族：initGui＝()V 体 putfield :LC;（开写位＝openContainerField 定源）；
        # bg＝G 恰一 (F)V；fg＝drawScreen 体自调 ()V；close＝余下 ()V 中体含控制器族
        # (…LP;)V 调用（updateScreen 的 da.r:()V 等非控制器 owner 自灭）。
        cfields = [f for t, f, st in self.C[P]["fields"] if not st and t == Ccls]
        initg, openf = None, None
        for k, body in gc["methods"].items():
            if dsc(k) != "()V" or not body:
                continue
            m = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):L%s;"
                          % re.escape(Cs), body)
            if m:
                if initg is not None:
                    initg = "AMBIG"
                    break
                initg, openf = k, m.group(1)
        bgs = [k for k in gc["methods"] if dsc(k) == "(F)V"]
        fgs = []
        for kind, owner, name, desc in inv_sites(self.body(G, gdraw), G):
            if desc == "()V" and (not owner or owner.replace("/", ".") == G) \
                    and name + desc in gc["methods"]:
                fgs.append(name + desc)
        fgs = sorted(set(fgs))
        ctrl_fam = {o for o in ([self.base] + (self.subs_of(self.base) if self.base else [])) if o}
        closes = []
        for k, body in gc["methods"].items():
            if dsc(k) != "()V" or not body or k == initg or k in fgs:
                continue
            for kind, owner, name, desc in inv_sites(body, G):
                if kind == "virtual" and owner and owner.replace("/", ".") in ctrl_fam \
                        and re.search(r"L%s;\)V$" % re.escape(Ps), desc):
                    closes.append(k)
                    break
        if initg == "AMBIG" or len(bgs) != 1 or len(fgs) != 1 or len(closes) != 1:
            self.ev.append("beta: hooks init=%s bg=%d fg=%s close=%d (miss)"
                           % (initg, len(bgs), fgs, len(closes)))
            return
        if openf not in cfields or len(cfields) != 2:
            self.ev.append("beta: containerFields=%d open=%s (miss)" % (len(cfields), openf))
            return
        craftf = [f for f in cfields if f != openf][0]
        # 11) 渲染 helper：H＝S 祖先链上恰二 (IIIIII)V（rect＝体含 ldc 0.00390625f、gradient＝
        # 体含 iand 双色分解）；guiDrawString＝font 无阴影腿（委托 (String,IIIZ)V 前压 iconst_0）
        H = rect = grad = None
        x = sc.get("super")
        seen = set()
        while x and x in self.C and x not in seen:
            seen.add(x)
            six = [k for k in self.methods(x) if dsc(k) == "(IIIIII)V"]
            if len(six) == 2:
                r = [k for k in six if "float 0.00390625f" in self.body(x, k)]
                g = [k for k in six if re.search(r"\biand\b", self.body(x, k))]
                if len(r) == 1 and len(g) == 1 and r[0] != g[0]:
                    if H is not None:
                        H = "AMBIG"
                        break
                    H, rect, grad = x, r[0], g[0]
            x = self.C[x].get("super")
        if H is None or H == "AMBIG":
            self.ev.append("beta: guiTex H=%s (miss)" % H)
            return
        gs = [k for k in self.methods(font) if dsc(k) == "(Ljava/lang/String;III)V"]
        gs2 = [k for k in gs
               if re.search(r"iconst_0\s*\n\s*\d+:\s*invoke(?:virtual|special)\s+#\d+\s+"
                            r"// Method (?:%s\.)?[\w$]+:\(Ljava/lang/String;IIIZ\)V"
                            % re.escape(slash(font)), self.body(font, k))]
        if len(gs2) != 1:
            self.ev.append("beta: guiDrawString=%d cand (miss)" % len(gs2))
            return
        tms = self._tm_cands(G)
        if len(tms) != 1:
            self.ev.append("beta: renderEngine=%d cand (miss)" % len(tms))
            return
        tmf, tmd, Tm = tms[0]
        tg = [k for k in self.methods(Tm) if k.endswith("(Ljava/lang/String;)I")]
        if len(tg) != 1:
            self.ev.append("beta: texGetMethod=%d cand (miss)" % len(tg))
            return
        # 12) 主类面：display/screenField/屏宽高/mouseEventHook
        dkeys = [k for k in self.methods(mc) if dsc(k) == "(L%s;)V" % slash(S)]
        if len(dkeys) != 1:
            self.ev.append("beta: display=%d cand (miss)" % len(dkeys))
            return
        dkey = dkeys[0]
        scr = [f for t, f, st in self.C[mc]["fields"] if not st and t == S]
        if len(scr) != 1:
            self.ev.append("beta: screenField=%d cand (miss)" % len(scr))
            return

        def _disp_field(getter):
            hit = set()
            for k, body in self.methods(mc).items():
                if not body:
                    continue
                for mm in re.finditer(r"(?:invokestatic\s+#\d+\s+// Method org/lwjgl/opengl/"
                                      r"Display\.%s|invokevirtual\s+#\d+\s+// Method org/lwjgl/"
                                      r"opengl/DisplayMode\.%s):\(\)I" % (getter, getter), body):
                    fm = re.search(r"putfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):I\b",
                                   body[mm.end():mm.end() + 260])
                    if fm:
                        hit.add(fm.group(1))
            return hit
        dw, dh = _disp_field("getWidth"), _disp_field("getHeight")
        mints = [f for t, f, st in self.C[mc]["fields"] if t == "int" and not st]
        if (len(dw) != 1 or len(dh) != 1 or dw == dh
                or not (dw <= set(mints) and dh <= set(mints))):
            self.ev.append("beta: mcDisplay wh fail dw=%s dh=%s (miss)"
                           % (sorted(dw), sorted(dh)))
            return
        mev = [k for k, body in self.C[S]["methods"].items()
               if dsc(k) == "()V" and body and "Mouse.getEvent" in body]
        if len(mev) != 1:
            self.ev.append("beta: mouseEventHook=%d cand (miss)" % len(mev))
            return
        # 13) ENTRY＝主类 NEW eg→DUP→ALOAD0 GETFIELD→INVOKESPECIAL (LP;)V→INVOKEVIRTUAL display
        # 指令序（beta 单参形＝喂玩家；支内 GETFIELD＝entryPlayerField 定源，T 须可派生为 P）
        egs = {}
        for s in [G] + self.subs_of(G):
            for ck in self.C[s]["methods"]:
                if re.match(r"<init>\(L%s;\)V$" % re.escape(Ps), ck):
                    egs[s] = "(L%s;)V" % Ps
        dn, dd = dkey[:dkey.index("(")], dkey[dkey.index("("):]
        hits = []
        for mk, body in self.methods(mc).items():
            if not body:
                continue
            for eg in egs:
                st, gf = 0, None
                for l in body.splitlines():
                    if st == 0:
                        m = RE_NEW.search(l)
                        if m and m.group(1).replace("/", ".") == eg:
                            st = 1
                    elif st == 1:
                        if re.search(r"\bdup\b", l):
                            st = 2
                    elif st == 2:
                        if re.search(r"\baload_0\b", l):
                            st = 3
                    elif st == 3:
                        m = re.search(r"getfield\s+#\d+\s+// Field (?:[\w./$]+\.)?([\w$]+):"
                                      r"L([\w./$]+);", l)
                        if m:
                            gf = (m.group(1), m.group(2).replace("/", "."))
                            st = 4
                    elif st == 4:
                        if re.search(r"invokespecial\s+#\d+\s+// Method %s\.\"<init>\":\(L%s;\)V"
                                     % (re.escape(slash(eg)), re.escape(Ps)), l):
                            st = 5
                    elif st == 5:
                        if re.search(r"invokevirtual\s+#\d+\s+// Method (?:%s\.)?%s:%s"
                                     % (re.escape(slash(mc)), re.escape(dn), re.escape(dd)), l):
                            hits.append((mk, eg, gf))
                            st = 0
        okhits = []
        for mk, eg, gf in hits:
            if not gf:
                continue
            T = gf[1]
            x, seen2 = T, set()
            assignable = False
            while x and x in self.C and x not in seen2:
                seen2.add(x)
                if x == P:
                    assignable = True
                    break
                x = self.C[x].get("super")
            if assignable:
                okhits.append((mk, eg, gf))
        if (not okhits or len({(m, e) for m, e, _ in okhits}) != 1
                or len({gf for _, _, gf in okhits}) != 1):
            self.ev.append("beta: entry seq=%s cand (miss)"
                           % sorted({e for _, e, _ in okhits}))
            return
        emethod, eg, (pf_name, pf_type) = okhits[0]
        # 14) 供源＝itemsList（IT 注册表 static 自型数组）
        ia2 = [f for t, f, st in self.C[IT]["fields"] if st and t == "%s[]" % IT]
        if len(ia2) != 1:
            self.ev.append("beta: itemListField=%d cand (miss)" % len(ia2))
            return
        ms = list(self.C[I]["methods"])
        i2 = [k for k in ms if dsc(k) == "()I"]
        useable = [k for k in ms if dsc(k) == "(L%s;)Z" % Ps]
        if len(useable) != 1:
            self.ev.append("beta: invUseable=%d cand (miss)" % len(useable))
            return
        crefs = {
            "guiContainer": slash(G),
            "containerClass": slash(Ccls),
            "containerSlotsField": "%s:Ljava/util/List;" % slotsf,
            "containerAddMethod": mkey(cadd),
            "containerCtorParam": "L%s;" % Cs,
            "containerClick": fmtm(Ccls, cclick),
            "containerCanInteract": fmtm(Ccls, ccan),
            "slotClass": slash(sl),
            "slotCtorDesc": sck[len("<init>"):],
            "slotFields": {"x": "%s:I" % imap[3], "y": "%s:I" % imap[4],
                           "slotNumber": "%s:I" % slotnum, "inventory": "%s:L%s;" % (invf, Is)},
            "slotCanPlace": canp,
            "invIface": slash(I),
            "invMethods": {"size": mkey(i2[0]),
                           "get": mkey(next(k for k in ms if dsc(k) == "(I)L%s;" % Ks)),
                           "getDec": mkey(next(k for k in ms if dsc(k) == "(II)L%s;" % Ks)),
                           "set": mkey(next(k for k in ms if dsc(k) == "(IL%s;)V" % Ks)),
                           "name": mkey(next(k for k in ms
                                            if dsc(k) == "()Ljava/lang/String;")),
                           "limit": mkey(i2[1]),
                           "changed": mkey(next(k for k in ms if dsc(k) == "()V")),
                           "useable": mkey(useable[0])},
            "stackClass": slash(K),
            "stackFields": {"count": "%s:I" % kmap[2], "id": "%s:I" % kmap[1],
                            "damage": "%s:I" % kmap[3]},
            "stackCtorItem": "(L%s;)V" % ITs,
            "stackCtorBlock": "(L%s;I)V" % Bs,
            "stackMaxMethod": mkey(mx[0]),
            "stackCopyMethod": mkey(cpy[0]),
            "blockClass": slash(B),
            "itemClass": slash(IT),
            "itemListField": "%s|%s|[L%s;" % (ITs, ia2[0], ITs),
            "playerClass": slash(P),
            "inventoryPlayerClass": slash(U),
            "playerInventoryField": "%s|%s|L%s;" % (Ps, invf2, slash(U)),
            "carriedGet": fmtm(U, cget[0]),
            "carriedSet": fmtm(U, cset[0]),
            "openContainerField": "%s|%s|L%s;" % (Ps, openf, Cs),
            "craftContainerField": "%s|%s|L%s;" % (Ps, craftf, Cs),
            "guiFields": {
                "width": "%s:I" % cmap[176],
                "height": "%s:I" % cmap[166],
                "container": "%s:L%s;" % (gcf, Cs),
                "screenW": "%s:I" % intf[0],
                "screenH": "%s:I" % intf[1],
                "mc": "%s:L%s;" % (mcf[0], slash(mc)),
                "font": "%s:L%s;" % (fnt[0][0], slash(font)),
                "allowUserInput": "%s:Z" % blf[0],
            },
            "bgHook": mkey(bgs[0]),
            "fgHook": mkey(fgs[0]),
            "guiCloseHook": mkey(closes[0]),
            "drawScreen": mkey(gdraw),
            "dragPoll": "bgHook",
            "guiTexRect": fmtm(H, rect),
            "guiGradient": fmtm(H, grad),
            "guiDrawString": fmtm(font, gs2[0]),
            "renderEngineField": "%s:L%s;" % (tmf, slash(Tm)),
            "mcDisplayWidth": "%s:I" % next(iter(dw)),
            "mcDisplayHeight": "%s:I" % next(iter(dh)),
            "texGetMethod": fmtm(Tm, tg[0]),
            "screenField": "%s:L%s;" % (scr[0], slash(S)),
            "mouseEventHook": mkey(mev[0]),
            "wheelCall": "org/lwjgl/input/Mouse|getEventDWheel|()I",
            "supplyMode": "itemsList",
        }
        if len(drg) == 1:
            crefs["containerDrag"] = fmtm(Ccls, drg[0])
        else:
            self.ev.append("beta: containerDrag=%d cand (key miss＝b1.0~b1.4 代缺位)" % len(drg))
        self._backfill_keys(crefs, K)
        self.container = {
            "available": True,
            "mode": "container",
            "entryMethod": fmtm(mc, emethod),
            "entryGui": slash(eg),
            "guiCtorDesc": egs[eg],
            "entryPlayerField": "%s:L%s;" % (pf_name, slash(pf_type)),
            "containerRefs": crefs,
            "pickerBase": slash(S),
            "displayMethod": fmtm(mc, dkey),
            "supplyList": "%s.%s:[L%s;" % (slash(IT), ia2[0], slash(IT)),
            "shapeHost": fmtm(mc, emethod),
            "shapeNew": slash(eg),
            "notes": "group_R Beta 容器代盲推导（5N，金标准＝b1.6.6 逐键对账 FAIL=0 门在册）；"
                     "engine 开关/newScreen 壳键非 jar 事实＝转正批手工加；"
                     "containerDrag 缺位代（b1.0~b1.4）＝键不登（宁缺）。",
        }

    # ---- 汇总 ----
    # ---- 5Q 早期段组（0.0.15a～0.0.23a，--classic-early 批制开关） ----
    # 判据母本＝案卷 §1.7 早期段＋本窗 javap（0.0.15a-05311904/0.0.20a_01/0.0.23a_01 三件全同谱）：
    # 物理内联 player/Player.tick()V（无 EP/SP/控制器架构，Entity 可读名 yd/onGround/moveRelative
    # 在位）＝flyRefs 尾缀制式（无 superTick 键）；0.0.20a 起原生盘＝gui 类含 "Select block" 串＋
    # User 静态 List（<clinit> add）＋level 包自指静态数组（Tile.tiles 注册表）＝L2 native＋
    # blockScan 扩列键；主类＝com.mojang.minecraft 直属包装类持 Player 字段（Runnable 局）。
    def run_classic_early(self):
        ent = "com.mojang.minecraft.Entity"
        plr = "com.mojang.minecraft.player.Player"
        C = self.C
        if ent not in C or plr not in C:
            raise SystemExit("NOT EARLY CLASSIC (Entity/Player absent)")
        ef = {f: t for t, f, st in C[ent]["fields"]}
        if ef.get("yd") != "float" or ef.get("onGround") != "boolean" \
                or "moveRelative(FFF)V" not in C[ent]["methods"]:
            raise SystemExit("ENTITY PHYS SHAPE MISS")
        tick = C[plr]["methods"].get("tick()V", "")
        if not tick or "float 0.42" not in tick:
            raise SystemExit("PLAYER TICK SHAPE MISS")
        # MI＝tick 内被调 ()V 的 player 包字段类（inventory 无 tick 调用＝天然排除）
        mi = inf = upn = None
        for t, f, st in C[plr]["fields"]:
            if st or not t.startswith("com.mojang.minecraft."):
                continue
            for kind, o, n, d in inv_sites(tick, plr):
                if kind == "virtual" and o.replace("/", ".") == t and d == "()V":
                    mi, inf, upn = t, f, n
                    break
            if mi:
                break
        if not mi:
            raise SystemExit("MOVEMENT INPUT MISS")
        # jump 键态判据（5Q r01 FAIL 案勘正）＝泵法族 putfield 的 MI Z 字段——本代泵只写
        # jumpHeld（d:Z）；tick 体内写的 c:Z＝跳闸锁存（flyPre/flyTick 两点间无人写＝边沿
        # 永不成立＝双击永不进飞）。泵真身在 MI 子类（MovementInputFromOptions，基类 a()V
        # 空形＝字段写回父链）＝沿 MI 子类链并扫。首写＝jump，次写若存在＝sneak（group_E 同制）。
        zf = []
        chain = [mi] + self.subs_of(mi)
        miz = {f for t, f, st in C[mi]["fields"] if t == "boolean" and not st}
        chain_slash = {slash(x) for x in chain}
        for src in chain:
            pb = self.body(src, upn + "()V")
            for op, o, fl, d in field_sites(pb):
                if op == "putfield" and d == "Z" and fl in miz \
                   and (o or slash(src)) in chain_slash and fl not in zf:
                    zf.append(fl)
        if not zf:
            raise SystemExit("JUMP FLAG MISS")
        # 主类＝com.mojang.minecraft 直属类持 Player 字段
        main = mctor = None
        for nm, c in C.items():
            if not nm.startswith("com.mojang.minecraft.") \
               or "." in nm[len("com.mojang.minecraft."):]:
                continue
            if any(t == plr for t, f, st in c["fields"]):
                k = next((k for k in c["methods"] if k.startswith("<init>")), None)
                if k:
                    main, mctor = nm, k[len("<init>"):]
        if not main:
            raise SystemExit("MAIN CLASS MISS")
        # 原生盘（A 面）：含 "Select block" 串类＋User 静态 List＋level 自指注册表数组
        screen = cur = None
        for line in self.code_txt.splitlines():
            hm = re.match(r"^\S.*\b(?:class|interface) ([\w.$]+)", line)
            if hm:
                cur = hm.group(1)
            elif cur and "// String Select block" in line:
                screen = cur
        supply = None
        for nm, c in C.items():
            for t, f, st in c["fields"]:
                if st and t == "java.util.List" \
                   and "List.add" in c["methods"].get("<clinit>()V", ""):
                    supply = "%s.%s:Ljava/util/List;" % (slash(nm), f)
        # 注册表数组＝自指静态数组候选中「自有型静态枚举字段最多＋含 int 字段（id）」者＝Tile
        # （Liquid/SoundType 自指数组枚数 4～5＝天然落选；Tile≈30＋id:I 双件在位）。
        tarr = None
        best = (0, None, None)
        for nm, c in C.items():
            if not nm.startswith("com.mojang.minecraft.level"):
                continue
            own = sum(1 for t, f, st in c["fields"] if st and t == nm)
            has_int = any(t == "int" for t, f, st in c["fields"])
            for t, f, st in c["fields"]:
                if st and t == nm + "[]" and has_int and own > best[0]:
                    best = (own, nm, f)
        if best[1]:
            tarr = "%s.%s:[L%s;" % (slash(best[1]), best[2], slash(best[1]))
        fly = {
            "movementInputField": "%s:L%s;" % (inf, slash(mi)),
            "spTick": "%s|tick|()V" % slash(plr),
            "updateCall": "%s|%s|()V" % (slash(mi), upn),
            "jumpInputField": "%s:Z" % zf[0],
            "moveMethod": "%s|tick|()V" % slash(plr),
            "factorCall": "moveRelative:(FFF)V",
            # owner 实况＝Player（javac 记静态接收型＝this 类；javap 省前缀活证）＝缺省回退
            # flyMoveMethod.owner 同值，不显式登（0.30 Mob.travel 同制式先例）。
            "factorRecvSlot": 0,
            "endFix": True,
            "motYField": "yd:F",
            "onGroundField": "onGround:Z",
            "notes": "5Q 尾缀制式（superTick 键缺位＝FlyHooks flyTick 落 updateCall 后、"
                     "flyPost 落法体 RETURN 前；重力线皆在其前＝endFix 尾写回）；jump＝泵写键态"
                     "（r01 FAIL 案勘正：tick 体写的 c:Z＝跳闸锁存非键态，两点间值恒等边沿死）；"
                     "无 sneak 面＝缺件在册；FLYFACTOR＝Player.tick 三处 moveRelative(FFF)V "
                     "换发 0.05（水/岩浆支同点位＝0.30 在册微差同轨）。",
        }
        if screen and supply and tarr:
            L2 = {"available": True, "mode": "native",
                  "pickerScreen": slash(screen), "supplyList": supply,
                  "blockScan": True, "tileArray": tarr,
                  "notes": "5Q 原生盘复用＋install 扩列：B 键原生开屏（主类 runTick getEventKey"
                           "==48 无门直开）；盘渲染 supplyList 全量＝blockScan 追加注册表非空枚"
                           "（追加制保头 9 枚＝Inventory 灌槽零行为差）；内部块过滤＝5K 议题延后。"}
            # 5Q PANEL 面板底自适应（21a_01 溢出案，用户裁定 2026-12-22）：盘 render 法＝屏类含
            # `sipush 180`＋fillGradient(IIIIII)V 调用＋8 列/24 距算式者；fill＝该调用 owner/name；
            # height＝fill owner 类第二 int 字段（声明序 width,height＝可读源 Screen.java L15-16）。
            for mk, body in C[screen]["methods"].items():
                if "sipush        180" not in body or "(IIIIII)V" not in body:
                    continue
                cm = re.search(
                    r"invokestatic\s+#\d+\s+// Method (?:([\w/$]+)\.)?(\w+):\(IIIIII\)V", body)
                if not (cm and "bipush        8" in body and "bipush        24" in body):
                    continue
                # 老 javac 继承静态调用省 owner（记当前类）＝fill 声明宿主沿父链找。
                cc = cm.group(1).replace("/", ".") if cm.group(1) else screen
                ints = []
                while cc in C and len(ints) < 2:
                    ints += [f for t, f, st in C[cc]["fields"] if t == "int" and not st]
                    cc = C[cc]["super"]
                if len(ints) < 2:
                    continue
                nm = mk.split("(")[0]
                # fill 声明主＝沿父链首个含 (IIIIII)V 同名法者（老 javac 调用点省 owner 记当前类，
                # 真声明＝Screen 基座；transformer 匹配 name+desc、hook 反射沿链，皆不受影响）。
                fowner = None
                cc2 = screen
                while cc2 in C:
                    if any(k == cm.group(2) + "(IIIIII)V" for k in C[cc2]["methods"]):
                        fowner = slash(cc2)
                        break
                    cc2 = C[cc2]["super"]
                if not fowner:
                    continue
                L2["panelRefs"] = {
                    "host": "%s|%s|%s" % (slash(screen), nm, mk[len(nm):]),
                    "fill": "%s|%s|(IIIIII)V" % (fowner, cm.group(2)),
                    "height": ints[1] + ":I",
                    "cols": 8, "pitch": 24, "gyOff": -48, "floor": 180, "margin": 0,
                    "notes": "5Q 面板底自适应（21a_01 溢出案）：原生布局 8 列×24px、面板底 180"
                             "＝4 行容量（精选 32 枚＝原生形零变化）；blockScan 41 枚溢出＝rows 推"
                             "底扩（5P 同制＝扫描语义布局推论）；面板底与末行下缘齐平（margin 0＝"
                             "0110 引擎同制，r02 窗用户勘正 +12 余量观感偏深）。"}
                break
        else:
            L2 = {"available": False,
                  "reason": "第零形态无盘（案卷 §1.7：0.0.19a 前 creativeTiles＝可视化游标，"
                            "盘＝时代错置进口；本靶串扫/类面负证 screen=%s supply=%s tarr=%s）"
                            % (bool(screen), bool(supply), bool(tarr))}
        L1 = {
            "mainClass": slash(main),
            "injectMethods": ["%s|<init>|%s" % (slash(main), mctor)],
            "hurtChain": "none",
            "notes": "5Q flagOnly：本代游戏本体即创造（无 GameMode/PlayerController，案卷 §1.7"
                     " 0.24 前无模式二分）＝装创退化为纯旗标制（mark＝creativeActive 闸）＋"
                     "blockScan 扩列；无控制器可顶＝5M「Test 都缺」支的早期终形。免伤/瞬破/盘"
                     "织入面皆零（用户裁定 2026-12-22：先做 blockScan＋飞行腿）。",
        }
        # 5Q 基岩门＝原生豁免形（0.0.20a 起，本窗 20a/23a javap 实证）：主类破坏路
        # `getstatic unbreakable+if_acmpne+getfield Player.userType:B+bipush 100+if_icmplt`
        # ＝0630 gi.X:B 同族（3C-r09 ARM 制式＝玩家 ctor 尾 armPlayer 写 100，零换发）。
        # B 面（0.0.15a～0.0.19a）Player 无 byte 字段且破坏路无闸＝原生可破（时代事实）＝不登。
        L3 = {"available": False,
              "reason": "GuiContainer 未出生（<0124-2，案卷 §1.7）"}
        gm = next((f + ":B" for t, f, st in C[plr]["fields"] if t == "byte" and not st), None)
        mbody = "\n".join(C[main]["methods"].values())
        pk = next((k for k in C[plr]["methods"] if k.startswith("<init>")), None)
        pf = next((f for t, f, st in C[main]["fields"] if t == plr), None)
        if gm and pk and pf and gm[:-2] in mbody and "bipush        100" in mbody:
            L3["gameModeField"] = gm
            L3["playerCtor"] = "%s|<init>|%s" % (slash(plr), pk[len("<init>"):])
            L3["playerClass"] = slash(ent)  # ARM 形状见证＝Player.<init> 体内 super ctor owner
            L3["entryPlayerField"] = "%s:L%s;" % (pf, slash(plr))
            L3["notes"] = ("5Q 基岩门原生豁免＝ARM userType=100（3C-r09 同制）；联机登录包会按"
                           "服务端值覆写 userType＝豁免仅单人面（时代语义，案卷注）。")
        out = {
            "version": None, "indexState": "原始", "era": "classic",
            "strategy": "flagOnly",
            "layers": {
                "L1": L1, "L2": L2,
                "L3": L3,
                "flyRefs": fly,
                "wear": {"suppress": False, "anchor": None,
                         "reason": "0131 前无耐久机制（damage-tag 案 §2）"},
            },
        }
        return out

    def run(self):
        self.group_A()
        self.group_B()
        self.group_C()
        self.group_D()
        self.group_F()
        self.group_E()
        self.group_P()
        self.group_Q()
        self.group_R()
        if self.world is None and self.place:
            at = re.findall(r"L([\w./$]+);", self.place["useMethod"].split("|", 2)[-1])
            if len(at) >= 2:
                self.world = at[1].replace("/", ".")
        L1 = {
            "mainClass": slash(self.main_cls),
            "controllerBase": slash(self.base),
            "creativeClass": slash(self.creative),
            "survivalClass": slash(self.survival),
            "creativeCtor": bool(self.ctor_key),
            "ctorDesc": self.ctor_desc,
            "mainControllerField": "%s:L%s;" % (self.ctrl_field, slash(self.base)),
            "baseMcField": self.base_mc,
            "flagField": self.flag,
            "hurtChain": self.hurt_chain,
            "hudMethod": self.hud,
            "injectMethods": self.inject,
            "instanceofCreative": {"creative": self.inst_creative},
        }
        L1["manualFields"] = self.manual
        if self.mp:
            L1["mpClass"] = slash(self.mp)
        if self.hurt_methods:
            L1["hurtMethods"] = [h.replace("|", "|").replace(".", ".") for h in self.hurt_methods]
            L1["entityClasses"] = {"player": slash(self.ep), "entityLiving": slash(self.el),
                                   "entity": slash(self.entity), "world": slash(self.world)}
        L1.update(self.dmg)
        if self.target:
            L1["entityTargetMethod"] = self.target
        if self.click:
            L1["clickMethod"] = self.click
            L1["leftClickField"] = self.leftclick
        out = {"version": None, "era": self.era, "strategy": self.strategy,
               "layers": {"L1": L1, "wear": self.wear}}
        if self.place:
            out["layers"]["placeRefs"] = self.place
        if self.fly:
            out["layers"]["flyRefs"] = self.fly
        if self.picker:
            out["layers"]["L2"] = self.picker
        elif getattr(self, "container", None):
            out["layers"]["L2"] = self.container
        return out

    def run_native(self):
        """5F-1 native 段产锚（spec phase5f §0）：只产 wear 面＋元数据，
        strategy＝L1-native（本段不装 L1/盘/飞行/免伤/放置＝原生零回植）。"""
        self.group_A()
        self.group_B()
        self.group_D()
        self.group_G()
        self.group_N()
        wear = dict(self.wear)
        if self.native_gate:
            wear["nativeGate"] = self.native_gate
        layers = {"wear": wear}
        if self.neutral:
            layers["neutral"] = dict(self.neutral)
        return {"version": None, "era": self.era, "strategy": "L1-native", "layers": layers}


# ---------- 对账 ----------
CMP_L1 = ["mainClass", "controllerBase", "creativeClass", "survivalClass", "mpClass",
          "creativeCtor", "ctorDesc", "mainControllerField", "baseMcField", "flagField",
          "manualFields", "hurtChain", "hurtMethods", "hudMethod", "injectMethods",
          "clickMethod", "leftClickField", "entityTargetMethod",
          "dmgBypassMethod", "dmgWorldField", "dmgGateField", "dmgPlayerField",
          "entityClasses", "instanceofCreative"]
CMP_TOP = ["era", "strategy"]
CMP_WEAR = ["suppress", "anchor", "damageField"]
CMP_PLACE = ["placeHost", "callShape", "useMethod", "stackSizeField", "stackDamageField",
             "swingMcField", "swingIrField", "swingMethod"]
CMP_FLY = ["spTick", "updateCall", "superTick", "moveHost", "moveCall", "moveMethod",
           "factorCall", "factorOwner", "factorRecvSlot", "endFix", "movementInputField",
           "jumpInputField", "sneakInputField", "motYField", "onGroundField"]
# 5F-0b 盘键组（group_P）对账面——金标准 rebuild 靶＝0110；entry* 四键＝5I container 靶（group_Q）面，
# picker 靶两侧皆缺＝天然跳（键缺对账条款承接）
CMP_L2 = ["available", "mode", "pickerBase", "displayMethod", "supplyList",
          "retargetMethod", "shapeHost", "shapeNew",
          "entryMethod", "entryGui", "guiCtorDesc", "entryPlayerField", "entryInventoryField",
          "entryStacksField"]
CMP_L2_REBUILD = ["worldField", "playerField", "inventoryField", "stackArrayField",
                  "selectedField", "stackClass", "stackCtorDesc", "blockClass",
                  "blockIdField", "blockArrayField", "renderBlocksClass", "iconsClass",
                  "iconsField", "iconDrawMethod", "tmField", "tmLoadMethod", "terrainPath",
                  "renderHelperClass", "lightOnMethod", "lightOffMethod",
                  "playerClass", "inventoryClass"]
# 5H pickerRefs 键组对账面（design-picker-engine §2.2）——engine 开关非 jar 事实＝不比（转正批手工加）
CMP_L2_PICKER = ["screenMc", "screenWidth", "screenHeight", "inputFlag", "screenFont",
                 "drawHook", "clickHook", "rectHook", "textHook", "baseCtor"]
# 5I containerRefs 键组对账面（group_Q）——键集＝0130/0223 两金标准 containerRefs 键并集；
# engine 金标准侧有 gen 不产＝WHITELIST_GOLD_ONLY；drawScreen 仅 a(IIF)V 代产（0130 缺省不登＝两侧皆缺跳）
# 5I containerRefs 键组对账面（group_Q）——键集＝0130/0223 两金标准 containerRefs 键并集；
# engine 金标准侧有 gen 不产＝WHITELIST_GOLD_ONLY；drawScreen 仅 a(IIF)V 代产（0130 缺省不登＝两侧皆缺跳）。
# 5N 注：Beta 新键入面必择 group_Q 恒不产者——backfillMethod/backfillPlayerField/mouseEventHook
# 系 group_Q 亦产（alpha_bf 开关/5M-j 泵键）＝入面会把 HEAD 既有「产而不对账」面翻成
# EXTRA-FAIL（0130 --alpha-backfill 活证）＝Beta 面全键对账走 drafts/5n/gold_beta.py 新金门。
CMP_L2_CONTAINER = ["engine", "guiContainer", "containerClass", "containerSlotsField",
                    "containerAddMethod", "containerCtorParam", "containerClick",
                    "containerCanInteract", "containerDrag",
                    "slotClass", "slotCtorDesc",
                    "slotFields", "slotCanPlace", "invIface", "invMethods", "stackClass",
                    "stackFields", "stackCtorBlock", "stackCtorId", "stackCtorItem",
                    "stackMaxMethod", "stackCopyMethod",
                    "blockClass", "clickMethod",
                    "carriedField", "carriedGet", "carriedSet",
                    "playerClass", "inventoryPlayerClass",
                    "openContainerField", "craftContainerField",
                    "screenField", "wheelCall", "wheelHost", "bgHook", "fgHook", "guiCloseHook",
                    "drawScreen",
                    "guiFields", "guiTexRect", "guiGradient", "guiDrawString", "mcDisplayWidth",
                    "mcDisplayHeight", "dragPoll", "supplyMode", "supplyArray",
                    "itemClass", "supplyItemArray", "itemListField", "bedrockField",
                    "renderEngineField", "texGetMethod"]

# 白名单：gen 侧多产但金标准按裁定不登（零织入/时代豁免）——逐靶在册理由
WHITELIST_EXTRA = {
    "in-20100110": {"entityTargetMethod": "时代原生豁免（案卷 §7-12 canPlace 闸灭失代），TARGET 不织",
                    "clickMethod": "同上，clickMouse 冷却旁路原生", "leftClickField": "同上"},
    "in-20091223-1459": {"entityTargetMethod": "原生全盛零织入", "clickMethod": "原生零织入",
                         "leftClickField": "原生零织入"},
    "c0.30-c": {"entityTargetMethod": "原生零织入", "clickMethod": "原生零织入",
                "leftClickField": "原生零织入"},
    "c0.30-s": {"entityTargetMethod": "纯切模式零织入", "clickMethod": "纯切模式零织入",
                "leftClickField": "纯切模式零织入"},
    "in-20100130": {"clickMethod": "clickMouse 冷却旁路原生豁免（锚 notes 在册），键不登",
                    "leftClickField": "同上",
                    "survivalClass": "0130 锚制式不登（剥构造器窗代，官方仅构造 c/b＝install 面单键）",
                    "dmgBypassMethod": None, "dmgWorldField": None, "dmgGateField": None,
                    "dmgPlayerField": None},
    "in-20100223": {"clickMethod": "同 0130 原生豁免", "leftClickField": "同 0130"},
    # 5H 补：5G 窗三靶 era 豁免在册（各锚 L1 notes＝「era 豁免同 0110 制式：
    # entityTargetMethod/clickMethod/leftClickField 原生零织入不登」）
    "in-20100111-2210": {"entityTargetMethod": "时代原生豁免同 0110 制式（锚 notes 在册）",
                         "clickMethod": "同上", "leftClickField": "同上"},
    "in-20100122": {"clickMethod": "era 豁免原生零织入（锚 L1 notes 在册）",
                    "leftClickField": "同上"},
    "in-20091231-2255": {"clickMethod": "era 豁免原生零织入（锚 L1 notes 在册）",
                         "leftClickField": "同上",
                         "entityTargetMethod": "同上"},
    "inf-20100630-1340": {"clickMethod": "0630 clickMouse 原生瞬破零织入", "leftClickField": "同上"},
    "inf-20100630-1835": {"clickMethod": "同上", "leftClickField": "同上"},
    "a1.1.2": {"clickMethod": "alpha clickMouse 原生零织入", "leftClickField": "同上"},
    "b1.6.6": {"hudMethod": "reflectDirect 制式不注 HUD 闸（键面在册差）"},
}
# gen 恒产但金标准侧按制式择代登记＝通用豁免（逐键理由见 spec/报告）
WL_GENERIC_EXTRA = {
    "L1.manualFields": "gen 恒产自有字段表；金标准仅 allocate/部分 reflectDirect 代登记＝制式差非判据差",
    "L1.dmgBypassMethod": "survivalWorld 闸在位代全产；金标准仅 0130/0223 登记（DMG 织入靶）",
    "L1.dmgWorldField": "同上", "L1.dmgGateField": "同上", "L1.dmgPlayerField": "同上",
    "L2.rebuildRefs.playerClass": "5F-0b 新制式冒烟锚键（inventoryField 声明主键）；旧金标准未登",
    "L2.rebuildRefs.inventoryClass": "同上（stackArrayField/selectedField 声明主键）",
    "L2.containerRefs.supplyArray": "5J blockScan 供源新键；金面 0130/0223 未登＝Indev 迁移另批（5K 用户裁定）",
    "L2.containerRefs.itemClass": "同上（0630 物品枚补面键，金面 blockList 不触）",
    "L2.containerRefs.supplyItemArray": "同上",
    "L2.containerRefs.bedrockField": "5J 基岩门新键（0420-r02 案族：无 gameMode 代瞬破含基岩）；"
                                      "金面 0130/0223 未登＝Indev 迁移另批（5K 用户裁定）",
}
# 金标准值＝人工裁定钉而盲形状判据分歧（同代大小写邻名字对）＝DIFF 豁免（gen 候选留痕供抽查）
WL_MANUAL_DIFF = {
    "a1.1.2": {"flyRefs.onGroundField":
               "aV（Entity y()V 落地质疑双写支＝5C-2 人工取证钉，实跑 PASS 在册）vs "
               "av（EL 物理体读点＝跳闸形候选）——形状判据分歧，人工裁定优先（spec §1 miss＝宁缺条款）"},
}
# 金标准侧独有/异形键（gen 不产＝豁免）
WHITELIST_GOLD_ONLY = {
    "in-20100130": {"placeRefs.swingMcField": "5B 手臂动画勘正手工钉（调用侧检测链非形状可盲推）",
                    "placeRefs.swingIrField": "同上", "placeRefs.swingMethod": "同上",
                    "L2.containerRefs.engine": "engine 开关非 jar 事实＝转正批手工加（同 pickerRefs.engine 制式）"},
    "in-20100223": {"L2.containerRefs.engine": "同 0130 制式（4C 切引擎批手工加）"},
    "a1.1.2": {"L1.multiplayerClass": "键名代形（gen 产 mpClass，对账时别名归一）"},
}


def norm(v):
    if isinstance(v, str):
        return v.replace("\\.", ".")
    if isinstance(v, dict):
        return {k: norm(x) for k, x in v.items()}
    if isinstance(v, list):
        return sorted(norm(x) for x in v)
    return v


def diff(gen, gold):
    rows = []
    fails = 0

    def cmp(path, g, d, wl_extra_key=None):
        nonlocal fails
        g, d = norm(g), norm(d)
        if g is None and d is None:
            return
        if g is None:
            if path in WL_GENERIC_EXTRA:
                rows.append((path, "-", d, "WL-GEN")); fails += 0
                return
            wl = WHITELIST_EXTRA.get(gold["version"], {})
            if wl.get(wl_extra_key or path.split(".")[-1]):
                rows.append((path, "-", d, "WL-EXTRA"))
            else:
                rows.append((path, "-", d, "EXTRA-FAIL"))
                fails += 1
            return
        if d is None:
            go = WHITELIST_GOLD_ONLY.get(gold["version"], {})
            if path in go:
                rows.append((path, g, "-", "WL-GOLD"))
            else:
                rows.append((path, g, "-", "MISS-FAIL"))
                fails += 1
            return
        # 类名尾段对榫（斜杠/点号已归一斜杠）
        if g == d:
            rows.append((path, g, d, "OK"))
        elif path in WL_MANUAL_DIFF.get(gold["version"], {}):
            rows.append((path, g, d, "WL-MANUAL"))
        else:
            rows.append((path, g, d, "DIFF-FAIL"))
            fails += 1

    for k in CMP_TOP:
        cmp(k, gold.get(k), gen.get(k))
    gl = gold["layers"]["L1"]
    dl = gen["layers"]["L1"]
    if "multiplayerClass" in gl:
        gl = dict(gl)
        gl["mpClass"] = gl.pop("multiplayerClass")  # 别名归一（a1.1.2 代形）
    for k in CMP_L1:
        if k not in gl and k not in dl:
            continue
        if k == "instanceofCreative":
            gv = (gl.get(k) or {}).get("creative")
            dv = (dl.get(k) or {}).get("creative")
            cmp("L1.instanceofCreative.creative", gv, dv)
            continue
        cmp("L1." + k, gl.get(k), dl.get(k))
    for sec, keys in [("wear", CMP_WEAR), ("placeRefs", CMP_PLACE), ("flyRefs", CMP_FLY)]:
        gg = gold["layers"].get(sec) or {}
        dd = gen["layers"].get(sec) or {}
        if not gg and not dd:
            continue
        if not gg:
            rows.append((sec, "(金标准不登)", "有" if dd else "-", "WL-GOLD"))
            continue
        if not dd:
            rows.append((sec, "有", "-", "MISS-FAIL"))
            fails += 1
            continue
        for k in keys:
            if k not in gg and k not in dd:
                continue
            cmp("%s.%s" % (sec, k), gg.get(k), dd.get(k))
    # 5F-0b 盘键组对账面。5J 收紧：金标准有 L2 而 gen 不产＝判据回归，MISS-FAIL 硬门
    # （旧「gen 产才对账」空转洞＝本窗 colon bug 活证：0130 金门假 PASS）。
    gg = gold["layers"].get("L2") or {}
    dd = gen["layers"].get("L2") or {}
    if gg and not dd:
        rows.append(("L2", "有", "-", "MISS-FAIL"))
        fails += 1
    elif dd:
        if not gg:
            rows.append(("L2", "(金标准不登)", "有", "WL-GOLD"))
        else:
            for k in CMP_L2:
                if k not in gg and k not in dd:
                    continue
                cmp("L2." + k, gg.get(k), dd.get(k))
            gr = gg.get("rebuildRefs") or {}
            dr = dd.get("rebuildRefs") or {}
            cont = dd.get("mode") == "container"
            for k in CMP_L2_REBUILD:
                if k not in gr and k not in dr:
                    continue
                if cont and k not in gr:
                    # container 代锚 rebuildRefs 触面按代裁剪（0223 r2 补钉在册＝不登不取证）＝留痕不炸
                    rows.append(("L2.rebuildRefs." + k, "-", dr.get(k), "WL-CONT"))
                    continue
                cmp("L2.rebuildRefs." + k, gr.get(k), dr.get(k))
            gp = gg.get("pickerRefs") or {}
            dp = dd.get("pickerRefs") or {}
            for k in CMP_L2_PICKER:
                if k not in gp and k not in dp:
                    continue
                cmp("L2.pickerRefs." + k, gp.get(k), dp.get(k))
            gc = gg.get("containerRefs") or {}
            dc = dd.get("containerRefs") or {}
            for k in CMP_L2_CONTAINER:
                if k not in gc and k not in dc:
                    continue
                cmp("L2.containerRefs." + k, gc.get(k), dc.get(k))
    return rows, fails


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--jar", required=True)
    ap.add_argument("--sha1", required=True)
    ap.add_argument("--jdk8", required=True)
    ap.add_argument("--family", default="g2", choices=["g1", "g2"])
    ap.add_argument("--gold", help="金标准 registry JSON（回归门对账）")
    ap.add_argument("--out", required=True)
    ap.add_argument("--native-seg", action="store_true",
                    help="5F-1 native 段模式：只产 wear＋nativeGate（strategy=L1-native）")
    ap.add_argument("--version", help="native-seg 转正件版本名")
    ap.add_argument("--emit", help="native-seg draft JSON 落盘路径")
    ap.add_argument("--alpha-backfill", action="store_true",
                    help="5M-k：产 Alpha 创造控制器 9 格回填键（batch 制＝默认关，"
                         "0420/金面零 diff 门自洽；gen_all.sh 在册）")
    ap.add_argument("--beta-shape", action="store_true",
                    help="5N：Beta 段 L2 container 形（group_R）盲推导（batch 制＝默认关，"
                         "非 Beta 靶/已产 L2 靶零行为变化＝老金门零 diff 保护面）")
    ap.add_argument("--classic-early", action="store_true",
                    help="5Q：早期段 0.0.15a～0.0.23a 一体产锚（run_classic_early＝flagOnly L1"
                         "＋尾缀 flyRefs＋A 面 native/blockScan；批制＝不走 group_A 控制器判据）")
    a = ap.parse_args()

    actual = sha1_of(a.jar)
    if actual != a.sha1.upper():
        print("SHA1 GATE FAIL: jar=%s expect=%s" % (actual, a.sha1.upper()))
        sys.exit(2)

    gen = Gen(a.jar, a.jdk8, a.family)
    gen.alpha_bf = a.alpha_backfill
    gen.beta_shape = a.beta_shape
    if a.classic_early:
        out = gen.run_classic_early()
        out["version"] = a.version or os.path.basename(a.jar)[:-4]
        out["jarSha1"] = a.sha1.upper()
        out["jarFile"] = os.path.basename(a.jar).replace(".jar", "")
        lines = ["# anchor_gen v2 classic-early draft — %s" % out["version"], "```json",
                 json.dumps(out, indent=1, ensure_ascii=False), "```"]
        if gen.ev:
            lines += ["", "## 推导留痕（miss/豁免）", ""] + ["- %s" % e for e in gen.ev]
        with open(a.out, "w", encoding="utf-8") as fp:
            fp.write("\n".join(lines) + "\n")
        if a.emit:
            with open(a.emit, "w", encoding="utf-8") as fp:
                json.dump(out, fp, indent=1, ensure_ascii=False)
                fp.write("\n")
        print("%s CLASSIC-EARLY L2=%s -> %s" % (out["version"],
              out["layers"]["L2"]["available"], a.out))
        sys.exit(0)
    if a.native_seg:
        out = gen.run_native()
        out["version"] = a.version
        out["jarSha1"] = a.sha1.upper()
        out["jarFile"] = os.path.basename(a.jar).replace(".jar", "")
        lines = ["# anchor_gen v2 native-seg draft — %s" % a.version, "```json",
                 json.dumps(out, indent=1, ensure_ascii=False), "```"]
        if a.emit:
            with open(a.emit, "w", encoding="utf-8") as fp:
                json.dump(out, fp, indent=1, ensure_ascii=False)
                fp.write("\n")
        verdict = "NATIVE" if out["layers"]["wear"].get("nativeGate") else "MISS"
        print("%s %s neutral=%s -> %s" % (a.version, verdict,
              "weave" if out["layers"].get("neutral") else "none", a.out))
        sys.exit(0 if verdict == "NATIVE" else 1)
    out = gen.run()
    if a.emit:
        out["version"] = a.version or os.path.basename(a.jar)[:-4]
        out["jarSha1"] = a.sha1.upper()
        out["jarFile"] = os.path.basename(a.jar).replace(".jar", "")
        with open(a.emit, "w", encoding="utf-8") as fp:
            json.dump(out, fp, indent=1, ensure_ascii=False)
            fp.write("\n")
    gold = json.load(open(a.gold, encoding="utf-8")) if a.gold else None
    if gold:
        out["version"] = gold["version"]
        rows, fails = diff(out, gold)
        lines = ["# anchor_gen v2 对账 draft — %s" % gold["version"], "",
                 "## 推导键面", "```json", json.dumps(out, indent=1, ensure_ascii=False), "```", "",
                 "## 逐键 diff", "", "| 键 | 金标准 | 生成 | 判定 |", "|---|---|---|---|"]
        lines += ["| %s | %s | %s | %s |" % r for r in rows]
        lines += ["", "**FAIL=%d**" % fails]
        verdict = "PASS" if fails == 0 else "FAIL"
        lines += ["", "**回归门 %s**" % verdict]
    else:
        lines = ["# anchor_gen v2 draft", "```json", json.dumps(out, indent=1, ensure_ascii=False), "```"]
        verdict = "DRAFT"
    if gen.ev:
        lines += ["", "## 推导留痕（miss/豁免）", ""] + ["- %s" % e for e in gen.ev]
    with open(a.out, "w", encoding="utf-8") as fp:
        fp.write("\n".join(lines) + "\n")
    print("%s FAIL=%d -> %s" % (out.get("version") or a.jar,
                                 0 if not gold else (rows and sum(1 for r in rows if r[3].endswith("FAIL"))), a.out))
    if gold:
        sys.exit(0 if verdict == "PASS" else 1)


if __name__ == "__main__":
    main()
