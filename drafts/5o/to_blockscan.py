#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""5O 改判落产：container 代 30 靶供源切 blockScan（用户裁定 2026-12-20 在册＝
全 Container 体系统一方块 ID 扫描；本窗重申）。registry 为唯一载体，draft 不回写。"""
import json
import io
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                    "..", "..", "java", "agent", "registry", "fingerprints")

IDS = ["in-20100128-2200", "in-20100129-1447", "in-20100129-2332",
       "in-20100131-2156", "in-20100131-2229", "in-20100131-2236", "in-20100131-2241",
       "in-20100204-1541", "in-20100204-2027", "in-20100205-1558", "in-20100205-2241",
       "in-20100206-1437", "in-20100206-2034", "in-20100207-1647", "in-20100211-2327",
       "in-20100218-0011",
       "inf-20100227-1414", "inf-20100325-1545", "inf-20100330-1203", "inf-20100616-2210",
       "a1.0.1", "a1.0.2", "a1.0.5-2133", "a1.0.6_02", "a1.0.8", "a1.0.17", "a1.0.17_01",
       "a1.1.0-101840", "a1.2.1", "a1.2.2-1617"]

SENT = ("供源改判（用户裁定 2026-12-20 在册＝全 Container 体系统一方块 ID 扫描，"
        "本窗 2026-12-22 重申纠正「Indev 维持 blockList」误述）：supplyMode blockList→blockScan，"
        "supplyList 换注 blockArrayField 注册表数组（引擎 CreativeContainerCore newState blockScan 路，"
        "5J 制式＝ID 序全扫非空⇒供源＋物品枚补）。")

changed = 0
for vid in IDS:
    p = os.path.join(ROOT, vid + ".json")
    with io.open(p, "r", encoding="utf-8") as f:
        doc = json.load(f)
    l2 = doc["layers"]["L2"]
    cr = l2["containerRefs"]
    assert cr.get("supplyMode") == "blockList", vid
    arr = cr.get("supplyArray")
    assert arr and "[" in arr, vid + " no supplyArray"
    cr["supplyMode"] = "blockScan"
    l2["supplyList"] = arr
    notes = l2.get("notes", "")
    if "供源改判" not in notes:
        l2["notes"] = notes + SENT
    if vid == "in-20100128-2200":
        l2["notes"] += ("物品枚补缺腿实判＝本件 ItemStack（net/minecraft/a/c/h）四 ctor＝"
                        "(LB;I)V/(I)V/(II)V/(LTagCompound;)V 无 (LItem;)V＝还原件现实，"
                        "blockScan 只扫方块注册表（q.d），不硬造 ctor。")
    with io.open(p, "w", encoding="utf-8") as f:
        f.write(json.dumps(doc, ensure_ascii=False, indent=2) + "\n")
    changed += 1
print("changed=%d" % changed)
