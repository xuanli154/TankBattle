package com.tedu.element;

import java.awt.Color;
import java.awt.Graphics;

import static com.tedu.manager.ElementManager.GAME_WIDTH;
import static com.tedu.manager.ElementManager.GAME_HEIGHT;

/**
 * @说明 子弹类
 * @author renjj
 * 
 * 子弹沿固定方向飞行，碰到边界或障碍物后销毁
 */
public class Bullet extends ElementObj {
	// 子弹方向
	public static final int UP = 0;
	public static final int DOWN = 1;
	public static final int LEFT = 2;
	public static final int RIGHT = 3;
	
	/** 方向→(dx, dy) 偏移表，消除 switch */
	private static final int[][] DIR_OFFSETS = {
		{ 0, -1},  // UP
		{ 0,  1},  // DOWN
		{-1,  0},  // LEFT
		{ 1,  0}   // RIGHT
	};
	
	private int dir = UP;
	private int speed = 6;   // 子弹速度（比初始8稍慢一点）
	private String owner; // "player" 或 "enemy"

	@Override
	public void showElement(Graphics g) {
		// 子弹外圈（发光效果）
		g.setColor(new Color(255, 200, 50, 180));
		g.fillOval(this.getX() - 1, this.getY() - 1, this.getW() + 2, this.getH() + 2);
		// 子弹主体 - 根据所有者不同颜色
		if("player1".equals(owner)) {
			g.setColor(Color.WHITE);          // P1 白色子弹
		} else if("player2".equals(owner)) {
			g.setColor(new Color(100, 200, 255)); // P2 青色子弹
		} else {
			g.setColor(new Color(255, 100, 100)); // 敌方子弹偏红
		}
		g.fillOval(this.getX(), this.getY(), this.getW(), this.getH());
		// 高光
		g.setColor(Color.WHITE);
		g.fillOval(this.getX() + 3, this.getY() + 3, this.getW() / 3, this.getH() / 3);
	}

	@Override
	protected void move() {
		// 使用 DIR_OFFSETS 计算位移，消除 switch
		this.setX(this.getX() + DIR_OFFSETS[dir][0] * speed);
		this.setY(this.getY() + DIR_OFFSETS[dir][1] * speed);
		
		// 超出边界则销毁
		if(this.getX() < 0 || this.getX() > GAME_WIDTH || 
		   this.getY() < 0 || this.getY() > GAME_HEIGHT) {
			this.setLive(false);
		}
	}

	@Override
	public ElementObj createElement(String str) {
		// str 格式: "x,y,dir,owner"
		String[] split = str.split(",");
		if(split.length < 4) return null;
		
		this.setX(Integer.parseInt(split[0]));
		this.setY(Integer.parseInt(split[1]));
		this.dir = Integer.parseInt(split[2]);
		this.owner = split[3];
		this.setW(12);  // 贴图增大 8→12
		this.setH(12);
		return this;
	}
	
	public int getDir() {
		return dir;
	}
	
	public String getOwner() {
		return owner;
	}
}
