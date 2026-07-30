package com.tedu.element;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.ImageIcon;

import com.tedu.manager.ElementManager;
import com.tedu.manager.GameElement;
import com.tedu.manager.GameLoad;
import static com.tedu.manager.ElementManager.GAME_WIDTH;
import static com.tedu.manager.ElementManager.GAME_HEIGHT;

/**
 * @说明 坦克基类，提供方向控制、移动、射击等公共方法
 * @author renjj
 */
public abstract class Tank extends ElementObj {
	public static final int UP = 0;
	public static final int DOWN = 1;
	public static final int LEFT = 2;
	public static final int RIGHT = 3;
	
	/** 方向→(dx, dy) 偏移表，消除 switch 重复 */
	protected static final int[][] DIR_OFFSETS = {
		{ 0, -1},  // UP
		{ 0,  1},  // DOWN
		{-1,  0},  // LEFT
		{ 1,  0}   // RIGHT
	};
	
	protected int dir = UP;           // 当前方向
	protected int speed = 4;          // 移动速度
	protected long lastFireTime = 0;  // 上次开火时间
	protected long fireInterval = 400; // 开火间隔(毫秒)
	protected int hp = 1;            // 生命值
	
	// ======== 无敌帧系统 ========
	protected long invincibleUntil = 0;  // 无敌截止时间戳（毫秒）
	
	/** 当前是否处于无敌状态 */
	public boolean isInvincible() {
		return System.currentTimeMillis() < invincibleUntil;
	}
	
	/** 设置 ms 毫秒的无敌时间 */
	public void makeInvincible(long ms) {
		this.invincibleUntil = System.currentTimeMillis() + ms;
	}
	
	// 四个方向的图片
	protected Map<Integer, ImageIcon> dirImages = new HashMap<>();
	
	// 标识玩家类型："player1" / "player2" / "bot"
	protected String baseKey = "";
	
	// ======== 玩家键盘状态（由子类 keyClick 填充） ========
	protected Set<Integer> pressedKeys = new HashSet<>();
	protected boolean firing = false;
	/** 子类通过构造/init 设置方向键码数组：[UP键, DOWN键, LEFT键, RIGHT键] */
	protected int[] directionKeyCodes = null;
	/** 子类可设置射击键码集合（可选，不使用时不检查） */
	protected Set<Integer> fireKeyCodes = null;
	
	@Override
	public void showElement(Graphics g) {
		// 无敌期间闪烁：每 100ms 交替显示/隐藏
		if(isInvincible()) {
			if((System.currentTimeMillis() / 100) % 2 == 0) return;
		}
		ImageIcon icon = dirImages.get(dir);
		if(icon != null) {
			g.drawImage(icon.getImage(), this.getX(), this.getY(), 
					this.getW(), this.getH(), null);
		}
	}
	
	/**
	 * 加载四个方向的图片
	 * @param baseKey 图片key前缀，如 "player1" 对应 player1_up/player1_down/...
	 */
	protected void loadDirectionImages(String baseKey) {
		this.baseKey = baseKey; // 记录标识，fire() 中用于子弹 owner
		ImageIcon upIcon = GameLoad.imgMap.get(baseKey + "_up");
		ImageIcon downIcon = GameLoad.imgMap.get(baseKey + "_down");
		ImageIcon leftIcon = GameLoad.imgMap.get(baseKey + "_left");
		ImageIcon rightIcon = GameLoad.imgMap.get(baseKey + "_right");
		
		if(upIcon != null) dirImages.put(UP, upIcon);
		if(downIcon != null) dirImages.put(DOWN, downIcon);
		if(leftIcon != null) dirImages.put(LEFT, leftIcon);
		if(rightIcon != null) dirImages.put(RIGHT, rightIcon);
		
		// 设置默认大小
		ImageIcon first = dirImages.get(UP);
		if(first != null) {
			this.setW(first.getIconWidth());
			this.setH(first.getIconHeight());
		} else {
			this.setW(40);
			this.setH(40);
		}
	}
	
	/**
	 * 尝试朝当前方向移动
	 * @param moveX 偏移量
	 * @param moveY 偏移量
	 * @return true表示可以移动，false表示有碰撞不可移动
	 */
	protected boolean tryMove(int moveX, int moveY) {
		int newX = this.getX() + moveX;
		int newY = this.getY() + moveY;
		
		// 边界检查
		if(newX < 0 || newX + this.getW() > GAME_WIDTH) return false;
		if(newY < 0 || newY + this.getH() > GAME_HEIGHT) return false;
		
		// ======== 坦克碰撞体积检查（防止与其他坦克重叠） ========
		Rectangle newRect = new Rectangle(newX, newY, this.getW(), this.getH());
		
		// 检查与所有玩家坦克的碰撞（排除自身）
		// 敌方坦克不阻挡与玩家重叠（碰撞伤害由 tankCollision() 统一处理）
		List<ElementObj> players = ElementManager.getManager().getElementsByKey(GameElement.PLAY);
		for(ElementObj obj : players) {
			if(obj == this || !obj.isLive()) continue;
			// BotTank 可以进入玩家区域，碰撞由 tankCollision 处理
			if(this instanceof BotTank) continue;
			if(newRect.intersects(obj.getRectangle())) return false;
		}
		
		// 检查与所有敌方坦克的碰撞（排除自身）
		// 玩家坦克不阻挡与敌方重叠（碰撞伤害由 tankCollision() 统一处理）
		List<ElementObj> enemies = ElementManager.getManager().getElementsByKey(GameElement.ENEMY);
		for(ElementObj obj : enemies) {
			if(obj == this || !obj.isLive()) continue;
			// 玩家坦克可以进入敌方区域，碰撞由 tankCollision 处理
			if(this instanceof PlayerTank || this instanceof PlayerTank2) continue;
			if(newRect.intersects(obj.getRectangle())) return false;
		}
		
		this.setX(newX);
		this.setY(newY);
		return true;
	}
	
	/**
	 * 发射子弹
	 * @param gameTime 当前游戏时间
	 * @return 创建的子弹对象，如果冷却中返回null
	 */
	protected Bullet fire(long gameTime) {
		// 冷却检查
		if(System.currentTimeMillis() - lastFireTime < fireInterval) {
			return null;
		}
		lastFireTime = System.currentTimeMillis();
		
		// 计算子弹出生位置（坦克中心）
		int bulletX = this.getX() + this.getW() / 2 - 4;
		int bulletY = this.getY() + this.getH() / 2 - 4;
		
		// 根据方向调整（使用 DIR_OFFSETS 消去 switch）
		bulletX += DIR_OFFSETS[dir][0] * (this.getW() / 2 + 4);
		bulletY += DIR_OFFSETS[dir][1] * (this.getH() / 2 + 4);
		
		// owner: "player1"/"player2"/"enemy"
		String owner = (baseKey != null && baseKey.startsWith("player")) ? baseKey : "enemy";
		String bulletStr = bulletX + "," + bulletY + "," + dir + "," + owner;
		
		Bullet bullet = new Bullet();
		return (Bullet) bullet.createElement(bulletStr);
	}
	
	/**
	 * 子类 keyClick 中调用的辅助方法：处理方向键按下/松开
	 * @param keyCode 按键码
	 * @param pressed true=按下 false=松开
	 */
	protected void handleDirectionKey(int keyCode, boolean pressed) {
		if(pressed) {
			pressedKeys.add(keyCode);
			// 更新方向
			if(directionKeyCodes != null) {
				if(keyCode == directionKeyCodes[0]) setDir(UP);
				else if(keyCode == directionKeyCodes[1]) setDir(DOWN);
				else if(keyCode == directionKeyCodes[2]) setDir(LEFT);
				else if(keyCode == directionKeyCodes[3]) setDir(RIGHT);
			}
		} else {
			pressedKeys.remove(keyCode);
		}
	}
	
	/**
	 * 子类 keyClick 中调用的辅助方法：处理射击键按下/松开
	 * @param keyCode 按键码
	 * @param pressed true=按下 false=松开
	 */
	protected void handleFireKey(int keyCode, boolean pressed) {
		if(pressed) {
			firing = true;
		} else if(fireKeyCodes != null && fireKeyCodes.contains(keyCode)) {
			firing = false;
		}
	}
	
	/**
	 * 统一的移动方法（使用 DIR_OFFSETS 和 directionKeyCodes），
	 * PlayerTank/PlayerTank2 不再需要各自重写。
	 */
	@Override
	protected void move() {
		if(directionKeyCodes == null) return; // AI坦克走自己的 move()
		
		// 使用 DIR_OFFSETS 计算移动量，消除 switch
		int moveX = DIR_OFFSETS[dir][0] * speed;
		int moveY = DIR_OFFSETS[dir][1] * speed;
		
		// 检查是否有任何方向键被按下
		boolean anyKeyPressed = false;
		for(int key : directionKeyCodes) {
			if(pressedKeys.contains(key)) { anyKeyPressed = true; break; }
		}
		if(!anyKeyPressed) return;
		
		int oldX = this.getX();
		int oldY = this.getY();
		
		if(!tryMove(moveX, moveY)) return;
		
		// 检测与墙壁的碰撞（如果撞墙则回退）
		List<ElementObj> mapsList = ElementManager.getManager()
				.getElementsByKey(GameElement.MAPS);
		
		for(ElementObj wall : mapsList) {
			if(wall instanceof Wall && this.pk(wall)) {
				String wallType = ((Wall) wall).getWallType();
				// 草地和河流不阻挡坦克
				if("GRASS".equals(wallType) || "RIVER".equals(wallType)) continue;
				// 碰撞，回退位置
				this.setX(oldX);
				this.setY(oldY);
				return;
			}
		}
	}
	
	/**
	 * 统一的射击逻辑，PlayerTank/PlayerTank2 不再需要各自重写。
	 */
	@Override
	protected void add(long gameTime) {
		if(firing) {
			Bullet bullet = fire(gameTime);
			if(bullet != null) {
				ElementManager.getManager().addElement(bullet, GameElement.BULLET);
			}
		}
	}
	
	public String getBaseKey() { return baseKey; }
	
	public int getDir() {
		return dir;
	}
	
	public void setDir(int dir) {
		this.dir = dir;
	}
	
	public int getHp() { return hp; }
	public void setHp(int hp) { this.hp = hp; }
	public void decreaseHp(int dmg) { 
		// 无敌期间不受伤害
		if(isInvincible()) return;
		this.hp -= dmg; 
		if(this.hp < 0) this.hp = 0;
		// 玩家受伤后自动进入 3 秒无敌
		if(baseKey != null && baseKey.startsWith("player")) {
			makeInvincible(3000);
		}
	}
	public int getSpeed() { return speed; }
	public void setSpeed(int speed) { this.speed = speed; }
}
