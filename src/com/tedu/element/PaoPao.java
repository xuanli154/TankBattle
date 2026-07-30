package com.tedu.element;

import java.awt.Graphics;

import javax.swing.ImageIcon;

import com.tedu.manager.GameLoad;

/**
 * @author renjj
 * 爆炸特效类，支持单次播放后自销毁
 */
public class PaoPao extends ElementObj{
	private int imgx=0;       // 当前帧索引
	private long imgtime=0;   // 上次换帧时间
	private long frameInterval = 120; // 每帧显示时间(毫秒)
	private boolean oneShot = true;   // true=播放一次后销毁, false=循环播放

	@Override
	public void showElement(Graphics g) {
		if(this.getIcon() == null || this.getIcon().getImage() == null) return;
		
		int sw = this.getW();   // 源图总宽
		int sh = this.getH();   // 源图总高
		int frameCount = 4;     // 总帧数
		int frameW = sw / frameCount; // 每帧宽度
		
		g.drawImage(this.getIcon().getImage(), 
				this.getX(), this.getY(), 
				this.getX() + this.getW(), this.getY() + this.getH(), 
				imgx * frameW, 0, 
				(imgx + 1) * frameW, sh, 
				null);
	}
	
	@Override
	protected void updateImage(long time) {
		if(time - imgtime > frameInterval) {
			imgtime = time;
			imgx++;
			if(oneShot) {
				if(imgx >= 4) { // 4帧播完，自销毁
					this.setLive(false);
				}
			} else {
				if(imgx > 3) {
					imgx = 0;
				}
			}
		}
	}
	
	@Override
	public void die() {
		// 爆炸结束时无需额外操作
	}
	
	@Override
	protected void move() {
		// 爆炸不移动
	}
	
	@Override
	public ElementObj createElement(String str) {
		String[] split = str.split(",");
		if(split.length < 3) return null;
		
		this.setX(Integer.parseInt(split[0]));
		this.setY(Integer.parseInt(split[1]));
		
		ImageIcon icon = GameLoad.imgMap.get(split[2]);
		if(icon != null) {
			this.setIcon(icon);
			// 显示大小 = 源图高度（正方形单帧）
			int frameH = icon.getIconHeight();
			this.setW(frameH);
			this.setH(frameH);
		} else {
			this.setW(40);
			this.setH(40);
		}
		
		// 支持第4个参数 "loop" 表示循环播放
		if(split.length >= 4 && "loop".equals(split[3])) {
			oneShot = false;
		}
		
		return this;
	}
	
}
