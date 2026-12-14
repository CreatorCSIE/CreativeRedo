# design-4b — 形状匹配器取证节（路线 B 最小闭环）

> 批＝[phase4 spec §2-4B](file:///e:/4k/github-projects/CreativeRedo/specs/phase4-demojification.md)；
> 工具＝[shape_matcher.py](file:///e:/4k/github-projects/CreativeRedo/tools/shape-matcher/shape_matcher.py)
> （纯 javap 管线，零映射依赖；输入 jar＋SHA1 闸门）。draft 报告落 `drafts/`（F7 不入库）。

## 1. 判据实装（案卷 §8 五层 → 规则）

| 层 | 实装 | 活例注记 |
|---|---|---|
| 1 JDK 类型 | 主类候选＝声明 `void run()` 的类；G1 分表＝`extends Applet` 加分（本批未试田） | a1.1.2/0630 皆 G2 |
| 2 LWJGL 调用面 | 候选法体 `Display./Keyboard./Mouse.` 引用计数（lw≥5 入围） | a1.1.2 lw=55、0630 aw lw=54 |
| 3 字符串常量 | `ldc // String` 计数÷4 加分（ProGuard 不洗 ldc） | a1.1.2 ldc=61 |
| 4 内联 keycode | `bipush` 紧邻 `isKeyDown` ×3 加分 | 两田 key=3~4 |
| 5 指令形状 | 全 jar 扫 `putfield 主类.f:LX;`（外类写＝owner 显形，本类写＝owner 省略，两形皆吃）→ 基类候选＝**非 JDK 型且 jar 内有子类**，站点最多者；子类 ctor 写基类 boolean 字段分 creative(1)/survival(0)，无写点时兜底＝**无构造点子类＝creative**（创造整删代活形状）＋基类唯一 Z 字段＝旗标 | a1.1.2 构造点在外类 jq/gy（主类零写点）；0630 构造点在 aw 自身 `<init>`（owner 省略形） |

策略槽推导＝ctor 死活 × 全 jar `new creative` 计数：活+0⇒`reflectNewInstance+putfield`；
死⇒`allocateInstance+manualFields`；活+≥1⇒`new-direct`。

## 2. 试验田结果（盲推导 vs 金标准）

| 件 | 主面命中 | 证据 |
|---|---|---|
| a1.1.2（无 tiny 语料，金标准活体 A 级） | **9/9**（mainClass/controllerBase=hq/creative=il/survival=ia/flag=b:Z/字段=b:Lhq;/ctorDesc/baseMcField/hudMethod=d:()Z＋strategy=reflectNewInstance+putfield） | [drafts/4b-a112.md](file:///e:/4k/github-projects/CreativeRedo/drafts/4b-a112.md) |
| inf-20100630-1（登记名无索引行对应） | **9/9** 对 [inf-20100630-1340.json](file:///e:/4k/github-projects/CreativeRedo/java/agent/registry/fingerprints/inf-20100630-1340.json)（base=aj/creative=bt/survival=bb/hud=e:()Z） | [drafts/4b-0630-1.md](file:///e:/4k/github-projects/CreativeRedo/drafts/4b-0630-1.md) |

**附带三态定性（plan.md 可选末项达成）**：`inf-20100630-1.jar` 实算 SHA1=`121FFF417950AD72005CA4D882CA6269E874547B`
＝`inf-20100630-1340.jar` **同件**——登记面系重复件而非高仿件；形状推导与 1340 金标准全等＝互证。
（F3 口径：线索定性，非验收对象；本件不入 registry。）

## 3. 工具返工钉（本窗实装教训，禁复刻）

1. javap `-c` 字段注释＝`// Field owner.name:desc`，**本类字段省略 owner**（`<owner>.<name>` 尖括号形是 `-v` 面）——首版正则全空转。
2. javap `-p` 构造器行名与括号**无空格**（`public il(net...);`），常规方法正则会把修饰词吃成返回型——ctor 查找须双形兼容。
3. 基类选择禁裸取站点最多者：主类 String 字段写点（`new String→putfield`）即噪声，须"非 JDK 型＋jar 内有子类"双过滤。

## 4. 边界与不做（承 spec §2-4B）

- 输出＝Weak 候选 draft（injectMethods 为 javap 参数面形，转正须人工换 JVM descriptor＋活体复核）；命中≠事实（§9.5 边界 2）。
- L2/L3 面不做（三刀退化区不强攻）；G1 判据分表已实现候选逻辑但未试田（c0.30 家族可读名件无盲测必要）。
- indev 家族（0130/0223 构造器活且有 new 点）未试田——旗标写入判据在该代应走主判据分支，留作后续工具回归样本。
