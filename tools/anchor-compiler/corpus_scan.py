#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""4A-0 语料登记表扫描器：索引行 ↔ src-minecraft tiny 件 ↔ 本地 jar 三向对榫。

纪律来源＝docs/architecture/phase4-demojification.md §1（F1/F2/F3）：
  - 索引唯一权威：version-index.md 行（含「源码目录」列＝语料映射权威，禁凭目录名猜）。
  - 本地 jar＝SHA1 实算；已入表锚另对 registry jarSha1 复核。
  - tiny↔jar 归属实证：tiny 首列混淆类名集合 vs jar .class 条目（集合差＝漂移证据）。
输出 corpus.json（本目录）＝逐件结论登记表。
"""
import hashlib
import json
import os
import re
import sys
import zipfile

ARCH = r"e:\4k\github-projects\minecraft-verification-analysis"
INDEX = os.path.join(ARCH, "indexes", "version-index.md")
SRCROOT = os.path.join(ARCH, "src-minecraft")
VERSIONS = os.path.join(os.environ["APPDATA"], ".betacraft", "versions")
REGISTRY = r"e:\4k\github-projects\CreativeRedo\java\agent\registry\fingerprints"
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "corpus.json")

# 4A-0 人工判语（本窗对榫后钉入；键=indexId 或语料目录名）
VERDICTS = {
    "in-20100131-2244": "漂移：tiny 独有 7 类（e/a 包）在 jar 整包灭失⇒语料疑属相邻构建，不入管线，待人工 javap 重验（F6）",
    "in-20100201-0025": "漂移：同 0131-2244 形（e/a 包整缺），不入管线（F6）",
    "in-20100201-2227": "漂移：同形（e/a 包整缺），不入管线（F6）",
    "in-20100202": "漂移：b/a 包（GuiContainer 族！）整缺——若本代入表须 javap 实钉容器面，tiny 不可信（F6 先例区）",
    "rd-132211": "G1 可读名家族，不入 tiny 管线（F9）",
    "rd-132328": "G1（F9）",
    "rd-160052": "G1（F9）",
    "rd-161348": "G1（F9）",
    "a1.1.2": "索引行引用 src-minecraft-alpha-v1.1.2＝源码树在、client.tiny 缺⇒路线 B 天然试验田（有金标准可对账）",
    "src-minecraft-0.27-st": "索引行源码目录列『-』＝未登记语料，不入管线待裁（F1）",
    "src-minecraft-alpha-v1.2.5": "索引行源码目录列『-』＝未登记语料，不入管线待裁（F1）",
}


def unesc(s):
    return s.replace("\\_", "_").replace("\\-", "-").strip()


def parse_index():
    """抽全部表行：{id, status, jarState, srcDir}——只认含「社区名称」表头的表。"""
    rows = []
    cols = None
    with open(INDEX, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line.lstrip().startswith("|"):
                cols = None
                continue
            cells = [unesc(c) for c in line.strip().strip("|").split("|")]
            if "社区名称" in cells:
                cols = {}
                for i, c in enumerate(cells):
                    if c == "社区名称":
                        cols["id"] = i
                    elif c == "状态":
                        cols["status"] = i
                    elif "jar状态" in c:
                        cols["jarState"] = i
                    elif c == "源码目录":
                        cols["srcDir"] = i
                continue
            if cols is None or set("".join(cells)) <= set("-: "):
                continue
            if len(cells) <= max(cols.values()):
                continue
            rid = cells[cols["id"]]
            if not rid or rid == "社区名称":
                continue
            src = cells[cols["srcDir"]] if "srcDir" in cols else "-"
            rows.append({
                "id": rid,
                "status": cells[cols["status"]] if "status" in cols else "",
                "jarState": cells[cols["jarState"]] if "jarState" in cols else "",
                "srcDir": src.replace("\\", os.sep),
            })
    return rows


def jar_sha1(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for blk in iter(lambda: f.read(1 << 20), b""):
            h.update(blk)
    return h.hexdigest().upper()


def tiny_classes(path):
    """tiny v2 首列类条目（c<TAB>obf<TAB>named...）→ obf 集合。"""
    out = set()
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if len(p) >= 3 and p[0] == "c":
                out.add(p[1])
    return out


def jar_classes(path):
    with zipfile.ZipFile(path) as z:
        return {n[:-6] for n in z.namelist() if n.endswith(".class")}


def three_state(jar_state_text):
    t = jar_state_text
    if "无对应jar" in t:
        return "无jar"
    if "原始" in t:
        return "原始"
    if "mod过" in t or "高仿" in t or "重建" in t:
        return "高仿"
    return "未明"


def main():
    rows = parse_index()
    # 语料目录索引（含 client.tiny 才算可入管线件）
    corpus = {}
    for d in sorted(os.listdir(SRCROOT)):
        t = os.path.join(SRCROOT, d, "client.tiny")
        if os.path.isfile(t):
            corpus[d] = t
    used = set()
    entries = []
    # 已入表锚 SHA1（对榫复核）
    anchor_sha = {}
    for fn in os.listdir(REGISTRY):
        if fn.endswith(".json") and fn != "index.json":
            with open(os.path.join(REGISTRY, fn), encoding="utf-8") as f:
                j = json.load(f)
            anchor_sha[j.get("version", fn)] = j.get("jarSha1", "").upper()

    for r in rows:
        sd = r["srcDir"]
        if sd in ("-", ""):
            continue
        dirname = sd.split(os.sep)[-1] if os.sep in sd else sd
        tiny = corpus.get(dirname)
        if tiny is None:
            # 索引引用了源码目录但语料无件/无 tiny
            entries.append({"indexId": r["id"], "srcDir": dirname, "tiny": None,
                            "conclusion": "缺件", "threeState": three_state(r["jarState"])})
            continue
        used.add(dirname)
        e = {"indexId": r["id"], "srcDir": dirname,
             "tiny": os.path.relpath(tiny, ARCH).replace("\\", "/"),
             "threeState": three_state(r["jarState"])}
        # 本地 jar 对榫（社区名称直落名惯例）
        jpath = os.path.join(VERSIONS, r["id"] + ".jar")
        if os.path.isfile(jpath):
            sha = jar_sha1(jpath)
            e["jar"] = os.path.basename(jpath)
            e["jarSize"] = os.path.getsize(jpath)
            e["jarSha1"] = sha
            if r["id"] in anchor_sha:
                e["anchorSha1Match"] = (sha == anchor_sha[r["id"]])
            # tiny↔jar 类集合归属实证
            tc = tiny_classes(tiny)
            jc = jar_classes(jpath)
            inter = len(tc & jc)
            e["tinyClasses"] = len(tc)
            e["jarClasses"] = len(jc)
            e["classInter"] = inter
            # 混淆家族 jar 才有 tiny；可读名家族（G1）tiny 首列≈jar 类名，交集仍高，另标 era
            e["conclusion"] = "对榫" if (tc and inter >= 0.98 * len(tc)) else "漂移"
        else:
            e["jar"] = None
            e["conclusion"] = "无本地件"
            e["verdict"] = "索引行在、本地无同名件⇒取证不可达，不入管线（F2）"
        if r["id"] in VERDICTS:
            e["verdict"] = VERDICTS[r["id"]]
        entries.append(e)

    unreg = sorted(set(corpus) - used)
    for u in unreg:
        if u in VERDICTS:
            entries.append({"indexId": None, "srcDir": u, "conclusion": "未登记",
                            "verdict": VERDICTS[u]})
    doc = {
        "generated": "4A-0 corpus_scan.py",
        "discipline": "docs/architecture/phase4-demojification.md §1 F1/F2/F3",
        "indexRowsWithSrc": len(entries),
        "corpusDirsWithoutIndexRow": unreg,
        "entries": entries,
    }
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=1)
    # 控制台摘要
    by = {}
    for e in entries:
        by[e["conclusion"]] = by.get(e["conclusion"], 0) + 1
    print("entries=%d  by-conclusion=%s" % (len(entries), by))
    print("corpus-dirs-without-index-row: %s" % (unreg if unreg else "none"))
    bad = [e for e in entries if e.get("anchorSha1Match") is False or e["conclusion"] == "漂移"]
    for e in bad:
        print("ALERT %s %s" % (e["indexId"], json.dumps(e, ensure_ascii=False)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
