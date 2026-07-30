package com.tedu.element;

import java.awt.event.KeyEvent;

/**
 * @说明 玩家坦克类，WASD移动，J键射击
 * @author renjj
 */
public class PlayerTank extends Tank {
	public static final int MAX_HP = 3; // 最大血量（用于HUD显示）

	public PlayerTank() {
		// 设置方向键码和射击键码，让基类 move()/add() 工作
		directionKeyCodes = new int[]{
			KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_A, KeyEvent.VK_D
		};
		fireKeyCodes = new java.util.HashSet<>();
		fireKeyCodes.add(KeyEvent.VK_J);
		fireKeyCodes.add(KeyEvent.VK_SPACE);
	}
	
	@Override
	public ElementObj createElement(String str) {
		// str 格式: "x,y,imageBaseKey" 如 "200,400,player1"
		String[] split = str.split(",");
		if(split.length < 3) return null;
		
		this.setX(Integer.parseInt(split[0]));
		this.setY(Integer.parseInt(split[1]));
		
		// 加载方向图片
		loadDirectionImages(split[2]);
		
		this.hp = 3; // 玩家初始3条命
		
		return this;
	}
	
	@Override
	public void keyClick(boolean bl, int key) {
		switch(key) {
			case KeyEvent.VK_W:
			case KeyEvent.VK_S:
			case KeyEvent.VK_A:
			case KeyEvent.VK_D:
				handleDirectionKey(key, bl);
				break;
			case KeyEvent.VK_J:
			case KeyEvent.VK_SPACE:
				handleFireKey(key, bl);
				break;
		}
	}
}
