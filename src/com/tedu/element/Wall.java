package com.tedu.element;

import java.awt.Graphics;

import javax.swing.ImageIcon;

import com.tedu.manager.GameLoad;

/**
 * @说明 墙壁元素，用于显示地图中的各种障碍物
 * @author renjj
 *
 * 地图格式: BRICK=x,y;IRON=x,y;GRASS=x,y;RIVER=x,y;BASE=x,y
 */
public class Wall extends ElementObj{
	private String wallType; // BRICK, IRON, GRASS, RIVER, BASE

	@Override
	public void showElement(Graphics g) {
		g.drawImage(this.getIcon().getImage(), 
				this.getX(), this.getY(), 
				this.getW(), this.getH(), null);
	}

	@Override
	public ElementObj createElement(String str) {
		// str 格式: "BRICK,340,40" 或 "IRON,360,160"
		String[] split = str.split(",");
		if(split.length < 3) return null;
		
		this.wallType = split[0]; // BRICK / IRON / GRASS / RIVER / BASE
		
		this.setX(Integer.parseInt(split[1]));
		this.setY(Integer.parseInt(split[2]));
		
		// 根据墙壁类型加载对应图片
		String key = wallType.toLowerCase(); // brick, iron, grass, river, base
		ImageIcon icon = GameLoad.imgMap.get(key);
		if(icon != null) {
			this.setIcon(icon);
			this.setW(icon.getIconWidth());
			this.setH(icon.getIconHeight());
		} else {
			// 默认大小
			this.setW(40);
			this.setH(40);
		}
		return this;
	}
	
	public String getWallType() {
		return wallType;
	}
}
