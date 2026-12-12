# Phase 0 冒烟实跑记录 — phase0-smoke

> 验收对象：spec [phase0-skeleton.md](file:///e:/4k/github-projects/CreativeRedo/specs/phase0-skeleton.md) V3～V5
> 日期：2026-12-12 ｜ 结果：**PASS**

## 环境

| 项 | 值 |
|---|---|
| 游戏版本 | Classic c0.30-c（原始件） |
| JAR SHA1 | `51bc951530207b538596941a6f353f87dfc24233`（betacraft 基地＝考古仓索引"原始版本"行；legacyfix skin64 亦独立命中其在册 c0.30_c 同 SHA 行，双旁证） |
| Java 运行环境 | JDK 1.8.0_202（`C:\Program Files\Java\jdk1.8.0_202`） |
| Agent 版本 | `java/agent/out/creativeredo-agent.jar`（Phase 0 骨架批，build.ps1 全绿产物） |
| 启动通路 | [launch-smoke.cjs](file:///e:/4k/github-projects/CreativeRedo/integrations/attic/launch-smoke.cjs)：require `@attic/runtime` → `dryRunLaunch(launchMethod=ClassicMpWithSaving)` → 自 spawn，jar 经 SHA1 闸门投放 `.attic\versions\` |
| 共存 agent | legacyfix-26.12-attic.5 ＋ l10n-agent-0.2.4 ＋ CreativeRedo（三者 transformer 各自注册，无冲突） |

## 识别与转换

- 识别结果：premain 挂点存活，`retransform=true; redefine=false`（JDK8 Instrumentation 实态）。
- 实际命中的类/方法：**无**——Phase 0 边界=零织入，不注册 transformer。
- 转换结果：无字节码改动（验收点即"不破坏"）。

## 实机行为

- 游戏窗口正常弹出（854×480，AppletLauncher 容器——c0.30-c jar 内无任何 `main`，`java -jar` 直启不成立，README 冒烟命令已修正为 harness 通路）。
- 进世界游玩后正常退出：stdout 尾行 `Shutting down...`，进程 exit code 0。
- 全程无 CreativeRedo 异常栈；stderr 仅 LWJGL 常规提示。

## 证据文件

- `game-stdout.log` / `game-stderr.log`：游戏全量输出（含 `[CreativeRedo] premain attached` 行）。
- `launch-config.json`：dryRunLaunch 产出的 LaunchConfig（classpath/jvmArgs/agentMount 全貌）。

## 结论

Phase 0 验收标准 V1～V5 全部满足；证据分级 **B**（字节码/日志与实机结果闭环）。
下一步：Phase 1 spec（L1 六锚批＋锚表 JSON 格式定稿）。
