# run-record — 5F-0f 引擎窗 r02（in-20100124-2119，关账窗）

- jar＝`%APPDATA%\.attic\versions\in-20100124-2119.jar` SHA1=`3E2763615B4EFA0A35A5E03428FB4CD77A83672F`（gate 命中复用）
- agent＝out/creativeredo-agent.jar（r01 引擎制式＋**盘界钉形勘正**：ghostClick 窗外判形＝相对
  坐标直接撞 0..176×0..208，不再二次减 left/top）
- 冒烟＝29 锚全 PASS（重编重跑）

## 开屏证据（game-stdout.log）
- `engine shell opened (items=43 maxOffset=0)` → `engine container opened (RETARGET)` 两次；
  **零 FAILED／零 VerifyError／零异常栈**

## 目验结论（用户 2026-12-19）
- r01 细节 bug（「在 gui 内也可丢弃生成掉落物」）修复复验：盘内空点持光标点击＝不动作；
  盘外左整栈／右拆 1 落地不回退。
- 用户 r02「**通过**」＝**in-20100124-2119 引擎化转正关账**——此后 container 代新靶＝只产锚
  JSON＋实跑，零手盘类（AGENTS.md 盘路数据化戒律首兑现；手盘叶 PickerScreen0124 转对照回落组）。

## 坑补录（5F-0e 坑族延伸，戒律向）
- **坐标制式混用坑**：引擎 clickSink 入口统一做「绝对→面板相对」换算（indev 制式＝原生
  isAtCursorPos 体内自减），新增后端分支若再按绝对界判形＝双重减偏移误判——**同一仲裁链内
  坐标空间必须单点换算、下游全用同一空间**（本案活证＝r01 盘内误丢）。
