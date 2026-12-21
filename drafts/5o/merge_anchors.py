#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""5O 批并入：anchor_gen draft JSON → registry/fingerprints 锚 JSON（47 靶＝Indev 33＋Infdev 4＋Alpha 10）。
制式＝各代在册金面（indev container＝0130 形 blockList／infdev·alpha＝blockScan／picker＝0110 rebuild 形／
L2 零产＝1459 native 块）；indexState＝in-20100104-2258 原始∥其余高仿（2026-12-19 裁定：高仿可转正，
三态入 notes 留痕）。"""
import json
import os
import sys

REG = "java/agent/registry/fingerprints"
ORIG = {"in-20100104-2258"}

L3_CONT = {"available": False,
           "reason": "容器代不入 L3 字段组（承 0130/b1.6.6 制式）——L2 mode=container＋engine 承载"}
L3_PICK = {"available": False, "reason": "GuiContainer 未出生（<0124-2，案卷 §1.7）"}


def era_of(v):
    if v.startswith("inf-"):
        return "infdev"
    if v.startswith("a1."):
        return "alpha"
    return "indev"


def merge(v):
    d = json.load(open("drafts/5o/json/%s.json" % v, encoding="utf-8"))
    L = d["layers"]
    era = era_of(v)
    state = "原始" if v in ORIG else "高仿"
    l1 = dict(L["L1"])
    l1.pop("notes", None)
    if not l1.get("entityTargetMethod"):
        for k in ("dmgBypassMethod", "dmgWorldField", "dmgGateField", "dmgPlayerField"):
            l1.pop(k, None)
    tri = ("三态＝原始（version-index 已存档行，jar SHA1 对表）" if state == "原始" else
           "三态＝高仿（原始件已丢失，本地 jar＝mod 还原件，不可直接作事实依据＝案卷总则 5；"
           "用户裁定 2026-12-19：高仿件可转正与验收，验收语义＝还原版特性对齐）")
    l1["notes"] = ("5O 批产线锚（anchor_gen group_Q 代形盲推导，金门 b1.6.6/0130/0223/0110/0420 回归在册）；"
                   "%s。hurtChain/回填/免伤＝各代在册制式同谱。" % tri)
    l2src = L.get("L2")
    if l2src:
        l2 = dict(l2src)
        mode = l2.get("mode")
        if mode == "container":
            cr = dict(l2["containerRefs"])
            cr["engine"] = True
            l2["containerRefs"] = cr
            assert cr.get("supplyMode") in ("blockList", "blockScan"), "%s 供源代形失配" % v
            assert l2.get("supplyList") or cr.get("supplyItemArray"), "%s 供源键面缺" % v
            l3 = L3_CONT
        else:  # rebuild（picker 引擎）
            pr = dict(l2["pickerRefs"])
            pr["engine"] = True
            l2["pickerRefs"] = pr
            l3 = L3_PICK
        l2.pop("notes", None)
        l2["notes"] = ("5O 批（group_Q 产线直出；engine:true＝5H-i 引擎唯一路制式，无 newScreen 键）；"
                       "%s。" % tri)
    else:
        l2 = {"available": False, "mode": "native",
              "notes": ("5O 批 L2 零产＝盘面判据 miss（早 0.31 构建 picker 形未合 0110 金标准谱，"
                        "drafts/5o/md/%s.md 留痕）；盘面宁缺＝不登记，L1 装创面在册可用。" % v)}
        l3 = L3_PICK
    wear = dict(L.get("wear", {}))
    if "suppress" not in wear:
        wear.setdefault("suppress", False)
        wear.setdefault("anchor", None)
    out = {
        "version": v,
        "indexState": state,
        "jarFile": v + ".jar",
        "jarSha1": d["jarSha1"],
        "era": era,
        "strategy": d["strategy"],
        "layers": {"L1": l1, "L2": l2, "L3": l3},
        "provenance": ("5O 批＝anchor_gen v4（group_Q 代形）产线直出＋金门回归；draft＝drafts/5o/json/"
                       "%s.json；jar＝本地弹药（%s）。实跑窗留待后续口令（本批＝静态产线裁定 2026-12-21）。"
                       % (v, "原始件" if state == "原始" else "高仿还原件")),
    }
    for k in ("placeRefs", "flyRefs"):
        if k in L:
            out["layers"][k] = L[k]
    out["layers"]["wear"] = wear
    p = os.path.join(REG, "%s.json" % v)
    with open(p, "w", encoding="utf-8") as fp:
        json.dump(out, fp, indent=2, ensure_ascii=False)
        fp.write("\n")
    print("wrote", p)


if __name__ == "__main__":
    vs = sys.argv[1:]
    if not vs:
        vs = [r.split("\t")[0] for r in open("drafts/5o/targets.tsv", encoding="utf-8").read().splitlines()
              if r.strip() and not r.startswith("version")]
    for v in vs:
        merge(v)
