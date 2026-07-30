package com.tedu.element;

import java.util.List;
import java.util.Random;

import com.tedu.manager.ElementManager;
import com.tedu.manager.GameElement;

/**
 * @说明 敌方坦克AI，自动移动和射击
 * @author renjj
 */
public class BotTank extends Tank {
	private Random random = new Random();
	private long dirChangeTime = 0;  // 方向改变时间
	private long dirChangeInterval = 1000; // 方向改变间隔(毫秒)
	private long bornTime; // 出生时间，用于延迟第一次射击

	@Override
	public ElementObj createElement(String str) {
		// str 格式: "x,y,bot"
		String[] split = str.split(",");
		if(split.length < 2) return null;
		
		this.setX(Integer.parseInt(split[0]));
		this.setY(Integer.parseInt(split[1]));
		
		// 加载敌人方向图片
		loadDirectionImages("bot");
		
		// 初始方向向下
		setDir(DOWN);
		
		bornTime = System.currentTimeMillis();
		dirChangeTime = System.currentTimeMillis();
		
		return this;
	}
	
	@Override
	protected void move() {
		long now = System.currentTimeMillis();
		
		// 定时改变方向
		if(now - dirChangeTime > dirChangeInterval) {
			dirChangeTime = now;
			// 随机方向：主要向下，偶尔左右
			int r = random.nextInt(10);
			if(r < 5) setDir(DOWN);
			else if(r < 7) setDir(LEFT);
			else if(r < 9) setDir(RIGHT);
			else setDir(UP);
			
			dirChangeInterval = 500 + random.nextInt(1500);
		}
		
		int moveX = DIR_OFFSETS[dir][0] * speed;
		int moveY = DIR_OFFSETS[dir][1] * speed;
		
		int oldX = this.getX();
		int oldY = this.getY();
		
		if(!tryMove(moveX, moveY)) {
			// 边界碰撞，立即换方向
			setDir(random.nextInt(4));
			return;
		}
		
		// 检测与墙壁碰撞
		List<ElementObj> mapsList = ElementManager.getManager()
				.getElementsByKey(GameElement.MAPS);
		
		for(ElementObj wall : mapsList) {
			if(wall instanceof Wall && this.pk(wall)) {
				String wallType = ((Wall) wall).getWallType();
				if("GRASS".equals(wallType) || "RIVER".equals(wallType)) {
					continue;
				}
				this.setX(oldX);
				this.setY(oldY);
				setDir(random.nextInt(4));
				return;
			}
		}
	}
	
	@Override
	protected void add(long gameTime) {
		// 出生后延迟一会再射击
		if(System.currentTimeMillis() - bornTime < 1000) return;
		
		// 随机射击
		if(random.nextInt(100) < 3) { // 约3%概率每帧
			Bullet bullet = fire(gameTime);
			if(bullet != null) {
				ElementManager.getManager().addElement(bullet, GameElement.BULLET);
			}
		}
	}
}
