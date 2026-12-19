package com.creativeredo.agent;

import java.lang.reflect.Field;
import java.util.List;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * 0124-1 容器形创造盘（5F-0e，用户裁定 2026-12-19：「0130 的 CreativeContainer 本身就是自造
 * 创造模式物品栏，无原生一说；0124 只是初代 container，自然也应该用 container 造创造模式物品栏」）。
 * 骨架＝继承原生初代容器 GuiInventory b/s（本窗 javap 实证 2119 mod 件 b/s＝Slot(b.j)/
 * IInventory(a/b) 容器形，与 2310 可读源全同）：绘制全原生（a(II)V final——槽循环 private
 * a(La/b;III)V 块立方＋hover；b()/b_() 覆写背景/前景）。
 * r06 用户实测「bug 还是很多（语义问题），看 CreativeContainer0130 怎么做的」⇒本批取给语义
 * 移植（0130 r8 infiniteClick 同款，案卷 §3c 5F-0e 勘正条）：CSLOT 织入（锚 containerRefs
 * clickMethod＝b/s.a(III)V，宿主态机仅 button==0 支且无递增语义）全拦截点击→盘类影子光标
 * （基类态机封存；l:Lnet/minecraft/client/b/j; 仅供 ghost 绘制路写入，点击路恒不触）——
 * 点供给格 空光标拾 1／同 id 左键 +1（shift＝满堆 64）／右键 −1（≤1→空）／异 id 或空格＝
 * 丢弃光标；点热键栏格 光标非空左键＝空格落栈释放／同 id 合并余量留光标／异 id 换栈
 * （r10/r12 对比窗勘正链：「保留连发」「覆盖」「同 id 交换」三版自创皆作废＝0130 态机同款）
 * ／右单个递减；光标空＝拾起（左整栈／右拆 1）；
 * 窗外矩形＝生成掉落物实体（b1.8 GCC L63-80＋本代原生同式，r15 勘正；mc.f.a(stack) 锚表驱动）。
 * 标题＝"Item selection"@(8,6) 色 4210752（r10 用户裁定：「Select block」系 picker 时代进口
 * 借用，容器代字面回 0130 同径；r10b：无阴影腿 g.b＝0130 同制，本窗 javap 实证 a(...) 系
 * 阴影腿；b/l 静态助手居中制＝错位炸点亦废用）。
 * 影子光标绘制（r09 勘正，本窗 javap 实证）＝ghost Slot 喂基类原生光标路：a(II)V @304 在
 * l!=null 时以鼠位面板坐标 −8、z+32、光照在位态调私有 painter a(La/b;III)V，且 stack.a>1
 * 自动绘计数（@304-393）——自制 b_() 绘制版被否（@362-380 已先关光照/NORMALIZE＝立方黑块，
 * 计数双显＝r09 用户实测「拿方块显式 bug／文字错位」炸点）；l 字段反射写＝锚表 carriedField
 * 驱动（PickerHooks.carriedFieldName），ghost.d=CursorInv 不匹配任何真实槽 ⇒ 供给格恒全显。
 * 语义常数＝b1.8 真源（ContainerCreative L48-55 实物，非 0130 Cr* 二手）：供给 8 列×9 行
 * =72 槽 @(8+18c, 18+18r)＋热键栏 9 @(8+18i, 184)＋面板 176×208＝/gui/cr_creative.png
 * （agent jar 内置 b1.8 切片，资产豁免在册；失败回落平涂 0xC0555555→0xC02A2A3A）。
 * 分页＝真源制 size/8-8+1，本代供给 43 块（Session k.a `<clinit>` add×43 实证）≤72＝单页
 * maxOffset 0⇒滑块不绘（轨道烘焙底图），creativeWheel 空消费＝零 WHEEL 织入。
 * 无限供给＝SupplyInv（get 恒新栈＋set no-op）⇒拾取源永不枯竭。热键栏挂真实玩家库存＝
 * 首帧 b() 延绑（ctor 期 mc 未填，r02 窗 NPE 实证；playerInventory 三跳锚表驱动）。
 * ESC 关屏随基类 a(CI)V 内建行为（key 态机不经 CSLOT，零影响）。
 * 编译路线＝stubs-5g 隔离树（b/s∥b/j∥a/b∥a/d/e 四桩本窗 javap 对齐），运行期
 * Class.forName(l2NewScreen) 装载（doOpen 反射制式，5F-0d 在册）。
 */
public final class PickerScreen0124 extends net.minecraft.client.b.s implements CreativeClickSink {

	private static final int COLS = 8;
	private static final int ROWS = 9;
	private static final int GRID = COLS * ROWS;
	private static final int STACK_MAX = 64;

	private final SupplyInv shop = new SupplyInv();
	private final CursorInv carried = new CursorInv();
	private net.minecraft.a.b hotbar;
	private boolean bound;
	private boolean skin = true;
	private Field lField;
	private net.minecraft.client.b.j ghost;

	public PickerScreen0124() {
		this.a = 176;
		this.i = 208;
		// r13 勘正（用户实测「倒数第三行第三列起选不中」）：上批「槽号封顶 50」规避 painter
		// @42 盔甲占位图支＝副作用砍掉 21 格点击面——正解＝**全 72 槽恒槽号 0**（@42 分支判
		// 槽号非位置，槽号 0 恒不触发；占位图乱入根因随之内消），块索引经 SupplyCell 每格
		// 包装库存＋列表下标双通道承载。
		for (int k = 0; k < GRID; k++) {
			this.j.add(new net.minecraft.client.b.j(this, new SupplyCell(k), 0,
					8 + (k % COLS) * 18, 18 + (k / COLS) * 18));
		}
	}

	@Override
	protected void b() {
		if (!bound) {
			bindHotbar();
			bound = true;
		}
		int left = (this.c - this.a) / 2;
		int top = (this.d - this.i) / 2;
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (skin) {
			try {
				GL11.glBindTexture(3553, PickerHooks.texture(this.b, "/gui/cr_creative.png"));
				b(left, top, 0, 0, this.a, this.i);
				return;
			} catch (Throwable t) {
				skin = false;
				System.out.println("[CreativeRedo] b1.8 skin FAILED, era-native fallback: " + t);
			}
		}
		a(left, top, left + this.a, top + this.i, 0xC0555555, 0xC02A2A3A);
	}

	@Override
	protected void b_() {
		// 标题＝0130 容器系字面 "Item selection"（r10 用户裁定「Select block」系 picker 时代进口
		// 借用作废；r10b 追加裁定：0130 无阴影绘制腿——本窗 javap 实证本代字体 a(...)＝阴影腿
		// （private a(IIIIZ) 传 iconst_1 暗底再绘 b()），b(...)＝无阴影直绘＝0130 g.b 同腿同制）。
		this.g.b("Item selection", 8, 6, 4210752);
	}

	/** 热键栏挂真实库存——延至首帧 b()，锚表三跳反射取 InventoryPlayer；失败＝盘退化纯供给区。 */
	private void bindHotbar() {
		Object inv = PickerHooks.playerInventory(this.b);
		if (inv instanceof net.minecraft.a.b) {
			hotbar = (net.minecraft.a.b) inv;
			for (int i = 0; i < 9; i++) {
				this.j.add(new net.minecraft.client.b.j(this, hotbar, i, 8 + i * 18, 184));
			}
		}
	}

	// ---- CSLOT 取给仲裁（0130 infiniteClick 同款，光标＝影子 (id,count) 非基类 Slot 引用） ----

	public boolean creativeClick(int x, int y, int button) {
		try {
			List<?> slots = this.j;
			for (int k = 0; k < slots.size(); k++) {
				net.minecraft.client.b.j s = (net.minecraft.client.b.j) slots.get(k);
				if (!s.a(x, y)) {
					continue;
				}
				if (k < GRID) {
					supplyClick(k, button); // 块索引＝列表下标（槽号恒 0 双通道制，r13 勘正）
				} else {
					hotbarClick(s.a, button);
				}
				syncGhost();
				return true;
			}
			int left = (this.c - this.a) / 2;
			int top = (this.d - this.i) / 2;
			if (carried.id > 0
					&& (x < left || x >= left + this.a || y < top || y >= top + this.i)) {
				// 窗外＝生成掉落物实体（5F-0e r15 用户勘正：b1.8 GCC L63-80＋本代原生 b/s 窗外支
				// 皆落地，旧「凭空消失」系自创违盘严格语义一致戒律）。左整栈／右拆 1（splitStack 同式）。
				if (button == 0) {
					PickerHooks.dropStack(this.b, carried.stack(carried.count));
					carried.clear();
				} else {
					PickerHooks.dropStack(this.b, carried.stack(1));
					carried.count = carried.count - 1;
					if (carried.count <= 0) {
						carried.clear();
					}
				}
				syncGhost();
			}
			return true;
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] creativeClick FAILED: " + t);
			return false;
		}
	}

	public void creativeWheel(int wheel) {
		// 单页（43≤72）＝零消费（滑块不绘，WHEEL 未织）。
	}

	/** 供给格＝0130 infiniteClick 同式：空光标拾 1（shift 满堆）／同 id 左 +1·右 −1／
	 *  异 id 或空格＝丢弃光标（b1.8 创造盘语义）。 */
	private void supplyClick(int slot, int button) {
		net.minecraft.a.d.e shown = shop.a(slot);
		boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(45);
		if (carried.id > 0) {
			if (shown != null && carried.id == shown.c) {
				if (button == 0) {
					carried.count = shift || carried.count >= STACK_MAX
							? STACK_MAX : carried.count + 1;
				} else if (carried.count <= 1) {
					carried.clear();
				} else {
					carried.count = carried.count - 1;
				}
			} else {
				carried.clear();
			}
		} else if (shown != null && button == 0) {
			carried.id = shown.c;
			carried.count = shift ? STACK_MAX : 1;
		}
	}

	/** 热键栏格＝真实库存读写（a/b 接口直链）：光标非空左键三分（空格落栈即释放／同 id 未满＝
	 *  合并入格余量留光标／异 id 或满堆＝换栈互换）——r10/r12 用户对比窗勘正链：「保留连发」
	 *  「直接覆盖」「同 id 也交换」三版自创语义皆作废＝0130 基类态机同款；右键单个递减，
	 *  异 id 占格＝不动作防毁栈；光标空拾起（左整栈／右拆 1）。 */
	private void hotbarClick(int slot, int button) {
		if (hotbar == null) {
			return;
		}
		if (carried.id > 0) {
			if (button == 0) {
				net.minecraft.a.d.e cur = hotbar.a(slot);
				if (cur == null) {
					hotbar.a(slot, carried.stack(carried.count));
					carried.clear(); // 空格＝放置即释放（b1.8/0130 态机同款）
				} else if (cur.c == carried.id && cur.a < STACK_MAX) {
					int move = carried.count < STACK_MAX - cur.a
							? carried.count : STACK_MAX - cur.a; // 同 id＝合并（r12 用户勘正：
					cur.a = cur.a + move; // 非交换——0130 态机 merge 支同款，余量留光标）
					carried.count = carried.count - move;
					if (carried.count <= 0) {
						carried.clear();
					}
				} else {
					hotbar.a(slot, carried.stack(carried.count));
					carried.id = cur.c; // 异 id（或同 id 满堆）＝换栈（putStacks 互换语义）
					carried.count = cur.a;
				}
			} else {
				net.minecraft.a.d.e cur = hotbar.a(slot);
				if (cur != null && cur.c != carried.id) {
					return;
				}
				if (cur != null && cur.a < STACK_MAX) {
					cur.a = cur.a + 1;
				} else if (cur == null) {
					hotbar.a(slot, carried.stack(1));
				} else {
					return;
				}
				carried.count = carried.count - 1;
				if (carried.count <= 0) {
					carried.clear();
				}
			}
			return;
		}
		net.minecraft.a.d.e cur = hotbar.a(slot);
		if (cur == null) {
			return;
		}
		if (button == 0 || cur.a <= 1) {
			carried.id = cur.c;
			carried.count = cur.a;
			hotbar.a(slot, null);
		} else {
			carried.id = cur.c;
			carried.count = 1;
			cur.a = cur.a - 1;
		}
	}

	/** ghost 光标＝基类原生绘制路（r09 勘正，本窗 javap 实证）：a(II)V @304 在 l!=null 时以
	 *  鼠位面板坐标 −8、z+32、光照在位态调私有 painter a(La/b;III)V，且 stack.a>1 自动绘计数
	 *  （@304-393）；源槽隐藏判定（@13-38）需 l.d==inv 且 l.a==槽号——ghost.d＝CursorInv 与任何
	 *  真实槽不匹配 ⇒ 供给格恒全显（b1.8 创造盘语义）。l 字段名锚表 carriedField 驱动零硬编码。 */
	private void syncGhost() {
		try {
			if (lField == null) {
				String name = PickerHooks.carriedFieldName();
				if (name == null) {
					return; // 锚缺＝不显光标（影子语义仍全在，保守退化）。
				}
				lField = net.minecraft.client.b.s.class.getDeclaredField(name);
				lField.setAccessible(true);
			}
			if (carried.id > 0) {
				if (ghost == null) {
					ghost = new net.minecraft.client.b.j(this, carried, 0, 0, 0);
				}
				lField.set(this, ghost);
			} else {
				lField.set(this, null);
			}
		} catch (Throwable t) {
			System.out.println("[CreativeRedo] picker ghost FAILED: " + t);
		}
	}

	/** 无限供给库存（b1.8 创造语义：产出槽只出不进——get 恒新栈、take 复制、set 吞写；
	 *  越界格＝null＝空格随底图烘焙框显示）。 */
	private final class SupplyInv implements net.minecraft.a.b {

		private final int[] ids;

		SupplyInv() {
			int[] loaded;
			try {
				List<Object> blocks = PickerHooks.supply();
				loaded = new int[blocks.size()];
				for (int k = 0; k < loaded.length; k++) {
					loaded[k] = PickerHooks.blockId(blocks.get(k));
				}
			} catch (Throwable t) {
				System.out.println("[CreativeRedo] picker supply FAILED: " + t);
				loaded = new int[0];
			}
			ids = loaded;
		}

		public int a() {
			return GRID;
		}

		public net.minecraft.a.d.e a(int slot) {
			if (slot < 0 || slot >= ids.length || ids[slot] <= 0) {
				return null;
			}
			return new net.minecraft.a.d.e(ids[slot], 1);
		}

		public net.minecraft.a.d.e a(int slot, int count) {
			net.minecraft.a.d.e s = a(slot);
			if (s != null) {
				s.a = count;
			}
			return s;
		}

		public void a(int slot, net.minecraft.a.d.e stack) {
			// no-op＝供给只出不进（无限源）。
		}

		public String b() {
			return "Crafting";
		}
	}

	/** 单格供给包装库存（r13 勘正制式）：槽号恒 0＝painter @42 盔甲占位支（原生甲袋槽 51+
	 *  遗留，stack==null 且槽号>50 时从 items.png 边缘补绘门/桶/骷髅乱入图）永不触发，
	 *  块索引由捕获 idx 承载；写面吞＝无限源同 SupplyInv。 */
	private final class SupplyCell implements net.minecraft.a.b {

		private final int idx;

		SupplyCell(int idx) {
			this.idx = idx;
		}

		public int a() {
			return 1;
		}

		public net.minecraft.a.d.e a(int slot) {
			return shop.a(idx);
		}

		public net.minecraft.a.d.e a(int slot, int count) {
			net.minecraft.a.d.e s = shop.a(idx);
			if (s != null) {
				s.a = count;
			}
			return s;
		}

		public void a(int slot, net.minecraft.a.d.e stack) {
		}

		public String b() {
			return "Crafting";
		}
	}

	/** 影子光标单格库存（仅供 painter 反射路读取＝绘制载体；写面吞＝真身在 (id,count)）。 */
	private final class CursorInv implements net.minecraft.a.b {

		int id;
		int count;

		void clear() {
			id = 0;
			count = 0;
		}

		net.minecraft.a.d.e stack(int n) {
			return new net.minecraft.a.d.e(id, n);
		}

		public int a() {
			return 1;
		}

		public net.minecraft.a.d.e a(int slot) {
			return id > 0 ? stack(count) : null;
		}

		public net.minecraft.a.d.e a(int slot, int n) {
			return a(slot);
		}

		public void a(int slot, net.minecraft.a.d.e stack) {
		}

		public String b() {
			return "Creative";
		}
	}
}
