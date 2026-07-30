package com.tedu.element;

import java.awt.event.KeyEvent;

/**
 * @说明 玩家2坦克类，方向键移动，小键盘1射击
 * @author renjj
 */
public class PlayerTank2 extends Tank {
	public static final int MAX_HP = 3;

	public PlayerTank2() {
		// 设置方向键码和射击键码，让基类 move()/add() 工作
		directionKeyCodes = new int[]{
			KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT
		};
		fireKeyCodes = new java.util.HashSet<>();
		fireKeyCodes.add(KeyEvent.VK_NUMPAD1);
		fireKeyCodes.add(KeyEvent.VK_K);
	}
	
	@Override
	public ElementObj createElement(String str) {
		String[] split = str.split(",");
		if(split.length < 3) return null;
		
		this.setX(Integer.parseInt(split[0]));
		this.setY(Integer.parseInt(split[1]));
		
		loadDirectionImages(split[2]); // "player2"
		this.hp = 3;
		
		return this;
	}
	
	@Override
	public void keyClick(boolean bl, int key) {
		switch(key) {
			case KeyEvent.VK_UP:
			case KeyEvent.VK_DOWN:
			case KeyEvent.VK_LEFT:
			case KeyEvent.VK_RIGHT:
				handleDirectionKey(key, bl);
				break;
			case KeyEvent.VK_NUMPAD1:
			case KeyEvent.VK_K:
				handleFireKey(key, bl);
				break;
		}
	}
}
