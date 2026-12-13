#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""反查探针：给定 tiny＋obf 侧引用，打印 named 侧（slotSpec 声明面起草助手）。

引用形态：
  <obfClass>                    类槽
  <owner>|<name>|<desc>         方法三元
  <owner>|<name>:<desc>         带 owner 字段
  <name>:<desc>@<owner>         字段（owner 隐式槽用 @ 显式给出）
用法：python named_probe.py <client.tiny> ref [ref ...]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from anchor_compiler import TinyMap


def probe(tiny, ref):
    if "@" in ref:  # name:desc@owner
        nd, owner = ref.split("@")
        name, desc = nd.split(":", 1)
        hit = tiny.field_by_obf.get((owner, name, desc))
        return "field %s.%s:%s -> %s" % (owner, name, desc, hit)
    if "|" in ref:
        p = ref.split("|")
        if len(p) == 3:
            owner, name, desc = p
            hit = tiny.method_by_obf.get((owner, name, desc))
            return "method %s.%s%s -> %s" % (owner, name, desc, hit)
        owner, nd = p[0], p[1]
        name, desc = nd.split(":", 1)
        hit = tiny.field_by_obf.get((owner, name, desc))
        return "field %s.%s:%s -> %s" % (owner, name, desc, hit)
    n = tiny.obf2named.get(ref)
    if n is None:
        return "class %s -> (无)" % ref
    return "class %s -> %s" % (ref, n)


def main():
    tiny = TinyMap(sys.argv[1])
    for ref in sys.argv[2:]:
        print(probe(tiny, ref))


if __name__ == "__main__":
    main()
