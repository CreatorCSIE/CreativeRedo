# 🎉 CreativeRedo v0.1.0 发布！

> [!NOTE]
> 首版主题：**锚表 217 版全量入列（Classic 0.0.12a ～ 1.0.0 全时线原始件全覆盖）** + **fat jar 发布制式**（ASM 9.7 遮蔽进私有包，单 jar 零外部依赖）。三层供给面（L1 特权控制器／L2 picker 盘／L3 container 盘）＋飞行回植＋免伤＋瞬破＋无限耐久（12w17a 语义）全部在册。历史版本变更请看各 Release 页面（本文件只含本版增量）。

---

## ⚠️ 重要说明 / Important Notice

* **这是什么**：老版 Minecraft（**Classic / Indev / Infdev / Alpha / Beta ～ 1.0.0**）创造形态 **javaagent**——把 b1.8 式创造体验（物品栏盘＋飞行＋免伤＋瞬破）在运行期回植到无此形态的旧版，对 b1.8+ 原生段只做逐项特性看齐。**零改游戏文件**：不重写 jar、不落盘补丁，启动时运行期注入，删除参数即恢复原状。

* **运行前提**：**JDK / JRE 8**（老件 class 版本 49/50，反射 `defineClass`／`Unsafe` 全开的环境边界）＋经启动器拉起（BetaCraft / Attic / LegacyFix 生态；Classic 系为 applet 形态，`java -jar` 直启不成立）。

* **版权与授权**：本 Release **不分发任何官方 Minecraft `.jar`**。唯一资产例外＝创造盘 GUI 纹理切片（b1.8 `allitems.png` 的 (0,0)-(176,224) 区域裁片，内置 jar 内 `gui/cr_creative.png`，版权归 **Mojang Studios / Microsoft**，仅供历史研究/怀旧用途）。内嵌 **ASM 9.7**（BSD-3-Clause，遮蔽进 `com.creativeredo.agent.shaded.asm.*` 私有副本，与宿主自带 ASM 互不干扰）。源码 **GPL-3.0** 强制开源。

---

### 🛠️ 能力清单 (What's in v0.1.0)

* **[锚表]** **217 版登记入册**（`java/agent/registry/fingerprints/`，未登记＝不支持）：Classic 0.0.12a～0.30、Indev 1223～0223、Infdev、Alpha 全段、Beta 全段（含 b1.7 系补洞与 b1.8/b1.9-pre 早构建）、b1.9-pre～1.0.0 看齐面。策略谱＝`flagOnly`／`directCtor`／`allocateInstance+manualFields`／`reflectNewInstance+putfield`／`reflectDirect`／`L1-native` 六形按代际对表。

* **[L1 特权层]** 全时线可达：控制器顶替（创造/Test 系实例换位，instanceof 判定幂等）＋免伤闸（`attackEntityFrom` disableDamage 早退）＋9 格回填等原生法复原。

* **[L2 picker 盘]** 0.27～0124 前自造选块屏（图标阵＋点击直写热键栏）；**[L3 container 盘]** 0124-1 起容器语义（容器骨架＋光标＋infiniteClick 取给），通用引擎制（profile＋锚表 `containerRefs`/`pickerRefs`，零手盘叶子类）。

* **[飞行回植]** b1.8 真源制式：`PlayerCapabilities` 四旗标＋双击跳边沿检测；早代（无 movementInput 面）走 flyTick 单钩入口制。**[瞬破／无限耐久]** 对全靶织入；耐久抑制＝12w17a（1.3.1 系）语义前移（b1.8 原生照常耗耐久）。

* **[验证]** 产线三门制在册：anchor_gen 生成器＋AnchorSmokeTest 全键 PASS（217 靶）＋族内实跑窗目验（盘/飞行/免伤/瞬破逐项，b1.7.2／b1.8-pre1-081459／b1.9-pre3-1350 等代表窗全绿）。

---

### 📦 构件下载与使用说明

1. 下载附件 **`creativeredo-agent.jar`**（单文件 fat jar，~0.8MB；含 218 锚资源＋GUI 切片＋遮蔽 ASM）。
2. 给游戏启动参数追加（要求 Java 8）：

   ```
   -javaagent:<目录>\creativeredo-agent.jar
   ```

   调试可加 `=verbose=true` 打印锚装载与织入行。无需任何外部依赖 jar。
3. 校验：对照附件 **`pin-table.md`** 的 sha256/size（CI 构建产出）。启动后进世界出现 `[CreativeRedo] <版本>: Creative installed …`＝注入成功；开创造盘见 202 项列表＋双击空格飞行即全链就位。疑难排查时加 `=verbose=true`，可见 `MATCH <版本>`／`WROTE <类> (n method(s))`／`anchor loaded ×217` 全诊断链与异常栈（默认只打成功里程碑与 FAILED 单行）。
4. 卸载：删除该启动参数即恢复原状（游戏文件全程未被修改）。

---

### 💡 小提示

* **支持范围口径**：以 `registry/fingerprints/` 为准，**未登记版本＝不支持**。本版不含：ST 段三枚（挂起在册）、b1.2_02-20110517（未混淆 dev 件）与 b1.3_01-pcg（demo 件）（均经裁定不做）；0.0.18a/0.0.19a 两件第零形态默认关（盘对它们是时代错置进口，红线在册）。
* **高仿件说明**：原始件灭失的版本以 mod 还原/高仿件转正与验收（三态结论入锚 notes 留痕），语义可信度与原始件有别，逐锚可查。
* **已知不做/挂账**：放置不消耗（b1.8 实物待形核）；怪物对创造中立（b1.9-pre5 语义，可选未做）；虚空伤害旁路（在册不实现）；1.3.1 形态分页盘＝未来 Addon 意向。
* 下一版方向：Phase 5 议题池（5B 放置不消耗取证、ST 段裁定、飞行面早代扩展）。
