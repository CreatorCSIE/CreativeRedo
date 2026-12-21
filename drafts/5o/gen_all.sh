#!/bin/bash
# 5O 产线：Indev/Infdev/Alpha 缺口 47 靶（1 原始 in-20100104-2258＋46 高仿）逐靶 anchor_gen 产 draft
# 制式＝5M（group_Q 自动代形＋--alpha-backfill），无 --beta-shape
set -u
cd /e/4k/github-projects/CreativeRedo
mkdir -p drafts/5o/json drafts/5o/md
JDK="C:/Program Files/Java/jdk1.8.0_202/bin"
ok=0; bad=0
while IFS=$'\t' read -r v sha jar; do
  [ "$v" = "version" ] && continue
  [ "$sha" = "MISSING" ] && { echo "SKIP $v (no jar)"; bad=$((bad+1)); continue; }
  if python tools/shape-matcher/anchor_gen.py --jar "$jar" --sha1 "$sha" --jdk8 "$JDK" \
       --version "$v" --alpha-backfill --out "drafts/5o/md/$v.md" --emit "drafts/5o/json/$v.json" > "drafts/5o/md/$v.log" 2>&1; then
    ok=$((ok+1)); echo "OK   $v"
  else
    bad=$((bad+1)); echo "FAILGEN $v -> see drafts/5o/md/$v.log"
  fi
done < drafts/5o/targets.tsv
echo "==== gen done ok=$ok bad=$bad"
