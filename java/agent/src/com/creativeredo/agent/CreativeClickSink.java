package com.creativeredo.agent;

/** 0130 r8 勘正批：容器盘点击/滚轮仲裁接口（CSLOT/WHEEL 织入守卫与盘类的跨类面）。
 *  织入体只认本接口（agent 侧类型，系统类路径委派＝游戏 loader 与 agent 同类面），
 *  非创造盘（原生 b/a/d 等）恒不命中＝零影响。 */
public interface CreativeClickSink {

	/** 供给槽点击仲裁（屏幕坐标，press 态）：接管返回 true（织入体吞原状态机），
	 *  热键栏/窗外透传 false。 */
	boolean creativeClick(int x, int y, int button);

	/** runTick 偷轮转交（stealWheel 已判 sink 在位）：分页消费。 */
	void creativeWheel(int wheel);
}
