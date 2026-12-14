# phase4c-genrename-1340 — L3 gen 标签改钉实跑点验（2026-12-14）

> 批＝4C 尾项：`layers.L3.gen` 枚举值 `no-container → unwrapped` 改钉（用户裁定 2026-12-14，
> 承 e927838 容器谱系正名——旧「无 Container 代」误名键值一并清退）。
> 连动六处＝[inf-20100630-1340.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1340.json)／
> [inf-20100630-1835.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1835.json) 键值＋
> [ContainerScreens.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/src/com/creativeredo/agent/ContainerScreens.java) 分路键＋
> [AnchorSmokeTest.java](file:///e:/4k/github-projects/CreativeRedo/java/agent/tests/AnchorSmokeTest.java) 判据＋
> tools/anchor-compiler/slots 两文件 reason（补正名在册）。

- 命令：`node integrations/attic/launch-smoke.cjs --version inf-20100630-1340 --sha 121FFF417950AD72005CA4D882CA6269E874547B --timeout 600 --out out/phase4c-genrename-1340`
- 证据：`MATCH inf-20100630-1340`＋`installed via r`＋`creative screen opened (com.creativeredo.agent.CrGuiInfdev)`——
  分路键换值后 ENTRY→unwrapped 支（与 alpha 同支）实跑命中；零 FAILED/VerifyError。
- 静态面：构建 ✓＋冒烟 11 锚全 PASS（标签显示 `L3 unwrapped`）✓；批量替换引入的 BOM 已剥回，
  `git diff` 仅意图行。
- 用户口令：「通过，提交」。
