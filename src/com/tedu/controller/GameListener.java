package com.tedu.controller;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.tedu.element.ElementObj;
import com.tedu.manager.ElementManager;
import com.tedu.manager.GameElement;

/**
 * @说明 监听类，处理游戏内键盘事件和菜单/状态切换事件
 * @author renjj
 */
public class GameListener implements KeyListener{
	private ElementManager em=ElementManager.getManager();
	
	private Set<Integer> set=new HashSet<Integer>();
	
	@Override
	public void keyTyped(KeyEvent e) {
	}

	@Override
	public void keyPressed(KeyEvent e) {
		int key=e.getKeyCode();
		GameThread gt = GameThread.instance;
		if(gt == null) return;
		
		// ========== ESC：暂停/继续 ==========
		if(key == KeyEvent.VK_ESCAPE) {
			gt.handleEsc();
			return;
		}
		
		// ========== 菜单导航（UP/DOWN/W/S），兼容所有有菜单选项的状态 ==========
		if(gt.state == GameThread.STATE_MENU || 
		   gt.state == GameThread.STATE_PAUSED ||
		   gt.state == GameThread.STATE_LEVEL_CLEAR) {
			if(key == KeyEvent.VK_UP || key == KeyEvent.VK_W) {
				gt.handleMenuNav(-1);
				return;
			}
			if(key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) {
				gt.handleMenuNav(1);
				return;
			}
		}
		
		// ========== DELETE 删除存档（仅在槽位选择模式可用） ==========
		if(key == KeyEvent.VK_DELETE) {
			if(gt.state == GameThread.STATE_MENU && gt.choosingSlot && !gt.confirmDelete) {
				gt.handleDeleteKey();
				return;
			}
		}
		
		// ========== ENTER 确认 ==========
		if(key == KeyEvent.VK_ENTER) {
			gt.handleEnter();
			return;
		}
		
		// ========== 游戏未运行时不处理方向/射击键 ==========
		if(gt.state != GameThread.STATE_PLAYING) return;
		
		if(set.contains(key)) {
			return;
		}
		set.add(key);
		List<ElementObj> play = em.getElementsByKey(GameElement.PLAY);
		for(ElementObj obj:play) {
			obj.keyClick(true, e.getKeyCode());
		}
	}

	@Override
	public void keyReleased(KeyEvent e) {
		GameThread gt = GameThread.instance;
		if(gt == null || gt.state != GameThread.STATE_PLAYING) return;
		
		if(!set.contains(e.getKeyCode())) {
			return;
		}
		set.remove(e.getKeyCode());
		List<ElementObj> play = em.getElementsByKey(GameElement.PLAY);
		for(ElementObj obj:play) {
			obj.keyClick(false, e.getKeyCode());
		}
	}

}
