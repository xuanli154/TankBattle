package com.tedu.show;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.List;
import java.util.Map;

import javax.swing.ImageIcon;
import javax.swing.JPanel;

import com.tedu.controller.GameThread;
import com.tedu.element.ElementObj;
import com.tedu.element.PlayerTank;
import com.tedu.element.PlayerTank2;
import com.tedu.manager.ElementManager;
import com.tedu.manager.GameElement;
import com.tedu.manager.GameLoad;
import com.tedu.manager.SaveManager;
import com.tedu.manager.SaveManager.SaveData;

/**
 * @说明 游戏主面板，负责绘制所有元素和 UI 覆盖层，支持鼠标点击
 * @author renjj
 */
public class GameMainJPanel extends JPanel implements Runnable, MouseListener{
	private ElementManager em;
	
	/** 信息栏高度：顶部专属区域，游戏元素不可进入 */
	private static final int INFO_BAR_HEIGHT = 55;

	public GameMainJPanel() {
		init();
		this.addMouseListener(this); // 注册鼠标监听
	}

	public void init() {
		em = ElementManager.getManager();
		this.setPreferredSize(new Dimension(ElementManager.GAME_WIDTH, ElementManager.GAME_HEIGHT + INFO_BAR_HEIGHT));
	}

	@Override
	public void paint(Graphics g) {
		super.paint(g);
		
		GameThread gt = GameThread.instance;
		int state = gt != null ? gt.state : GameThread.STATE_MENU;
		
		// ========== 主菜单 ==========
		if(state == GameThread.STATE_MENU) {
			drawMenu(g, gt);
			return;
		}
		
		// ========== 暂停时，先绘制游戏画面再叠加暂停菜单 ==========
		boolean isPaused = (state == GameThread.STATE_PAUSED);
		
		// ========== 信息栏（顶部专属区域，游戏元素不可进入） ==========
		if((state == GameThread.STATE_PLAYING || isPaused) && gt != null) {
			drawInfoBar(g, gt);
		}
		
		// ========== 绘制游戏元素（整体下移 INFO_BAR_HEIGHT，移到地图上方） ==========
		Graphics g2 = g.create();
		g2.translate(0, INFO_BAR_HEIGHT);
		// 使用快照避免与游戏线程的 ConcurrentModificationException
		Map<GameElement, List<ElementObj>> snapshot = em.getSnapshot();
		for(GameElement ge : GameElement.values()) {
			List<ElementObj> list = snapshot.get(ge);
			for(int i = 0; i < list.size(); i++) {
				ElementObj obj = list.get(i);
				obj.showElement(g2);
			}
		}
		g2.dispose();
		
		// ========== 暂停覆盖层 ==========
		if(isPaused && gt != null) {
			drawPauseMenu(g, gt);
		}
		
		// ========== 游戏结束覆盖层（含二选一菜单） ==========
		if(state == GameThread.STATE_GAME_OVER && gt != null) {
			drawGameOverOverlay(g, gt);
		}
		
		// ========== 过关覆盖层（含二选一菜单） ==========
		if(state == GameThread.STATE_LEVEL_CLEAR && gt != null) {
			drawLevelClearOverlay(g, gt);
		}
	}
	
	/**
	 * 绘制主菜单（含普通/槽位选择/覆盖确认三种模式）
	 */
	private void drawMenu(Graphics g, GameThread gt) {
		// 背景（背景图本身已包含"坦克大战"标题文字）
		int winH = 600 + INFO_BAR_HEIGHT; // 655
		ImageIcon bgIcon = GameLoad.imgMap.get("menu_bg");
		if(bgIcon != null && bgIcon.getImage() != null) {
			g.drawImage(bgIcon.getImage(), 0, 0, 800, winH, null);
		} else {
			g.setColor(Color.BLACK);
			g.fillRect(0, 0, 800, winH);
		}
		
		if(!gt.choosingMode) {
			g.setColor(new Color(0, 0, 0, 120));
			if(gt.choosingSlot) {
				g.fillRoundRect(560, 10, 230, 55, 10, 10);
				g.setColor(new Color(200, 200, 200));
				g.setFont(new Font("宋体", Font.PLAIN, 14));
				g.drawString("↑ ↓ 选择  ENTER 确认", 575, 32);
				g.drawString("ESC 返回  DELETE 删除", 575, 52);
			} else {
				g.fillRoundRect(580, 10, 210, 55, 10, 10);
				g.setColor(new Color(200, 200, 200));
				g.setFont(new Font("宋体", Font.PLAIN, 14));
				g.drawString("↑ ↓ 选择", 600, 32);
				g.drawString("ENTER 确认  ESC 返回", 600, 52);
			}
		}
		
		int selected = gt.menuSelected;
		int panelX = 220, panelW = 360;
		
		if(gt.choosingMode) {
			// ======== 模式选择（单人/双人） ========
			int panelY = 220, panelH = 260;
			g.setColor(new Color(0, 0, 0, 150));
			g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
			
			int cx = 400; // 居中参考
			
			g.setColor(Color.WHITE);
			g.setFont(new Font("黑体", Font.BOLD, 26));
			String title = "选 择 游 戏 模 式";
			int tw = g.getFontMetrics().stringWidth(title);
			g.drawString(title, cx - tw / 2, panelY + 45);
			
			g.setFont(new Font("宋体", Font.PLAIN, 14));
			g.setColor(new Color(200, 200, 200));
			String h1 = "P1: WASD 移动 | J/空格 射击";
			tw = g.getFontMetrics().stringWidth(h1);
			g.drawString(h1, cx - tw / 2, panelY + 75);
			String h2 = "P2: ↑↓←→ 移动 | 小键盘1 射击";
			tw = g.getFontMetrics().stringWidth(h2);
			g.drawString(h2, cx - tw / 2, panelY + 95);
			
			String[] modes = {"单 人 模 式", "双 人 模 式"};
			for(int i = 0; i < modes.length; i++) {
				int y = panelY + 120 + i * 60;
				if(i == selected) {
					String arrow = "► ";
					g.setColor(new Color(255, 215, 0, 60));
					g.fillRoundRect(250, y - 6, 300, 45, 10, 10);
					g.setColor(Color.YELLOW);
					g.setFont(new Font("宋体", Font.BOLD, 22));
					tw = g.getFontMetrics().stringWidth(modes[i]);
					g.drawString(modes[i], cx - tw / 2, y + 28);
					g.drawString(arrow, cx - tw / 2 - g.getFontMetrics().stringWidth(arrow), y + 28);
				} else {
					g.setColor(new Color(200, 200, 255));
					g.setFont(new Font("宋体", Font.PLAIN, 20));
					tw = g.getFontMetrics().stringWidth(modes[i]);
					g.drawString(modes[i], cx - tw / 2, y + 28);
				}
			}
			
		} else if(gt.confirmOverwrite) {
			// ======== 覆盖确认模式 ========
			int panelY = 260, panelH = 260;
			g.setColor(new Color(0, 0, 0, 150));
			g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
			
			int cx = 400;
			
			g.setColor(Color.RED);
			g.setFont(new Font("黑体", Font.BOLD, 26));
			String t1 = "确定覆盖旧存档?";
			int tw = g.getFontMetrics().stringWidth(t1);
			g.drawString(t1, cx - tw / 2, 320);
			
			g.setColor(new Color(200, 200, 200));
			g.setFont(new Font("宋体", Font.PLAIN, 16));
			String s1 = "该操作将覆盖已保存的进度";
			tw = g.getFontMetrics().stringWidth(s1);
			g.drawString(s1, cx - tw / 2, 360);
			String s2 = "且无法恢复，请确认！";
			tw = g.getFontMetrics().stringWidth(s2);
			g.drawString(s2, cx - tw / 2, 385);
			
			String[] opts = {"确 认 覆 盖", "取 消"};
			for(int i = 0; i < opts.length; i++) {
				int y = 410 + i * 50;
				if(i == selected) {
					g.setColor(new Color(255, 215, 0, 60));
					g.fillRoundRect(270, y - 6, 260, 40, 10, 10);
					g.setColor(Color.YELLOW);
					g.setFont(new Font("宋体", Font.BOLD, 20));
					tw = g.getFontMetrics().stringWidth(opts[i]);
					g.drawString(opts[i], cx - tw / 2, y + 18);
				} else {
					g.setColor(new Color(200, 200, 255));
					g.setFont(new Font("宋体", Font.PLAIN, 18));
					tw = g.getFontMetrics().stringWidth(opts[i]);
					g.drawString(opts[i], cx - tw / 2, y + 18);
				}
			}
			
		} else if(gt.choosingSlot) {
			if(gt.confirmDelete) {
				// ======== 删除确认模式 ========
				int cdPanelY = 260, cdPanelH = 260;
				g.setColor(new Color(0, 0, 0, 150));
				g.fillRoundRect(panelX, cdPanelY, panelW, cdPanelH, 20, 20);
				
				int cx = 400;
				g.setColor(Color.RED);
				g.setFont(new Font("黑体", Font.BOLD, 26));
				String t1 = "确定删除该存档?";
				int tw = g.getFontMetrics().stringWidth(t1);
				g.drawString(t1, cx - tw / 2, 320);
				
				g.setColor(new Color(200, 200, 200));
				g.setFont(new Font("宋体", Font.PLAIN, 16));
				String s1 = "删除后数据将无法恢复！";
				tw = g.getFontMetrics().stringWidth(s1);
				g.drawString(s1, cx - tw / 2, 360);
				
			String[] dopts = {"确 认 删 除", "取 消"};
			for(int i = 0; i < dopts.length; i++) {
				int dy = 410 + i * 50;
				if(i == selected) {
					g.setColor(new Color(255, 215, 0, 60));
					g.fillRoundRect(270, dy - 6, 260, 40, 10, 10);
					g.setColor(Color.YELLOW);
					g.setFont(new Font("宋体", Font.BOLD, 20));
					tw = g.getFontMetrics().stringWidth(dopts[i]);
					g.drawString(dopts[i], cx - tw / 2, dy + 18);
				} else {
					g.setColor(new Color(200, 200, 255));
					g.setFont(new Font("宋体", Font.PLAIN, 18));
					tw = g.getFontMetrics().stringWidth(dopts[i]);
					g.drawString(dopts[i], cx - tw / 2, dy + 18);
				}
			}
				
			} else if(gt.continueMode) {
				// ======== 继续游戏 - 只显示有存档的槽位 ========
				SaveData[] saves = SaveManager.getAllSlots();
				int occupiedCount = 0;
				for(SaveData sd : saves) if(sd.exists) occupiedCount++;
				
				int panelH = 75 + occupiedCount * 80;
				int panelY = Math.max(250, 370 - panelH / 2);
				g.setColor(new Color(0, 0, 0, 150));
				g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
				
				g.setColor(Color.WHITE);
				g.setFont(new Font("宋体", Font.BOLD, 24));
				int tw = g.getFontMetrics().stringWidth("继 续 游 戏 - 选择存档");
				g.drawString("继 续 游 戏 - 选择存档", 400 - tw / 2, panelY + 40);
				
				int idx = 0; // 实际菜单索引
				for(int i = 0; i < 3; i++) {
					if(!saves[i].exists) continue; // 跳过空槽位
					
					int y = panelY + 70 + idx * 80;
					SaveData sd = saves[i];
					
				// 高亮背景
				if(idx == selected) {
					g.setColor(new Color(255, 215, 0, 60));
					g.fillRoundRect(panelX + 10, y - 5, panelW - 20, 65, 10, 10);
				}
				
				// == 第一行：关卡（左中列）+ 单人/双人（靠右） ==
				g.setFont(new Font("宋体", Font.PLAIN, 16));
				g.setColor(Color.CYAN);
				g.drawString("关卡 " + sd.level, panelX + 180, y + 19);
				// 单人/双人 靠右对齐
				int rightEdge = panelX + panelW - 15;
				String modeStr = sd.playerMode == 1 ? "【双人】" : "【单人】";
				g.setColor(sd.playerMode == 1 ? new Color(180, 100, 255) : Color.GREEN);
				int modeW = g.getFontMetrics().stringWidth(modeStr);
				g.drawString(modeStr, rightEdge - modeW, y + 19);
				// 槽位名（左列，跨两行垂直居中）
				g.setFont(new Font("宋体", Font.BOLD, 20));
				g.setColor(idx == selected ? Color.YELLOW : Color.WHITE);
				g.drawString("存 档 位 " + (i + 1), panelX + 20, y + 33);
				
				// == 第二行：血量（左列）+ 分数（中列）+ 删除按钮（靠右） ==
				g.setFont(new Font("宋体", Font.PLAIN, 16));
				g.setColor(Color.RED);
				g.drawString(sd.getHpHearts(), panelX + 20, y + 47);
				g.setColor(Color.YELLOW);
				g.drawString("分数: " + sd.score, panelX + 180, y + 47);
				
				// 删除按钮（靠右，与单人/双人上下对齐，字号与"分数"一致）
				int delBtnX = rightEdge - 60;
				g.setColor(new Color(200, 50, 50, 180));
				g.fillRoundRect(delBtnX, y + 31, 60, 22, 5, 5);
				g.setColor(Color.WHITE);
				g.setFont(new Font("宋体", Font.PLAIN, 16));
				int delW = g.getFontMetrics().stringWidth("删除");
				g.drawString("删除", delBtnX + (60 - delW) / 2, y + 47);
					
					idx++;
				}
			} else {
				// ======== 开始新游戏 - 显示全部3个槽位 ========
				int panelY = 260, panelH = 310;
				g.setColor(new Color(0, 0, 0, 150));
				g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
				
				g.setColor(Color.WHITE);
				g.setFont(new Font("宋体", Font.BOLD, 24));
				int tw = g.getFontMetrics().stringWidth("开始新游戏 - 选择存档");
				g.drawString("开始新游戏 - 选择存档", 400 - tw / 2, panelY + 40);
				
				SaveData[] saves = SaveManager.getAllSlots();
				for(int i = 0; i < 3; i++) {
					int y = panelY + 70 + i * 80;
					SaveData sd = saves[i];
					
					if(i == selected) {
						g.setColor(new Color(255, 215, 0, 60));
						g.fillRoundRect(panelX + 10, y - 5, panelW - 20, 65, 10, 10);
					}
					
					if(sd.exists) {
						// == 有存档：两列布局 ==
						g.setFont(new Font("宋体", Font.PLAIN, 16));
						g.setColor(Color.CYAN);
						g.drawString("关卡 " + sd.level, panelX + 180, y + 19);
						// 单人/双人 靠右对齐
						int rightEdge = panelX + panelW - 15;
						String modeStr = sd.playerMode == 1 ? "【双人】" : "【单人】";
						g.setColor(sd.playerMode == 1 ? new Color(180, 100, 255) : Color.GREEN);
						int modeW = g.getFontMetrics().stringWidth(modeStr);
						g.drawString(modeStr, rightEdge - modeW, y + 19);
						// 槽位名（左列，跨两行垂直居中）
						g.setFont(new Font("宋体", Font.BOLD, 20));
						g.setColor(i == selected ? Color.YELLOW : Color.WHITE);
						g.drawString("存 档 位 " + (i + 1), panelX + 20, y + 33);
						
						g.setFont(new Font("宋体", Font.PLAIN, 16));
						g.setColor(Color.RED);
						g.drawString(sd.getHpHearts(), panelX + 20, y + 47);
						g.setColor(Color.YELLOW);
						g.drawString("分数: " + sd.score, panelX + 180, y + 47);
						
						// 删除按钮（靠右，与单人/双人上下对齐，字号与"分数"一致）
						int delBtnX = rightEdge - 60;
						g.setColor(new Color(200, 50, 50, 180));
						g.fillRoundRect(delBtnX, y + 31, 60, 22, 5, 5);
						g.setColor(Color.WHITE);
						g.setFont(new Font("宋体", Font.PLAIN, 16));
						int delW = g.getFontMetrics().stringWidth("删除");
						g.drawString("删除", delBtnX + (60 - delW) / 2, y + 47);
					} else {
						// == 空存档：两行提示 ==
						g.setFont(new Font("宋体", Font.PLAIN, 16));
						g.setColor(Color.GRAY);
						g.drawString("— 空 —", panelX + 180, y + 47);
						// 槽位名（左列，跨两行垂直居中）
						g.setFont(new Font("宋体", Font.BOLD, 20));
						g.setColor(i == selected ? Color.YELLOW : Color.WHITE);
						g.drawString("存 档 位 " + (i + 1), panelX + 20, y + 33);
					}
				}
			}
			
		} else {
			// ======== 普通主菜单模式 ========
			boolean hasSave = SaveManager.hasAnySave();
			int itemCount = hasSave ? 2 : 1;
			int panelH = 29 + itemCount * 70;
			int panelY = 350 - panelH / 2;
			g.setColor(new Color(0, 0, 0, 150));
			g.fillRoundRect(panelX, panelY, panelW, panelH, 20, 20);
			
			String[] items = hasSave ? 
				new String[]{"继 续 游 戏", "开 始 新 游 戏"} : 
				new String[]{"开 始 新 游 戏"};
			int centerX = 400; // 800居中
			for(int i = 0; i < items.length; i++) {
				int y = panelY + 30 + i * 70;
				
				if(i == selected) {
					String arrow = "► ";
					g.setColor(new Color(255, 215, 0, 60));
					g.fillRoundRect(panelX + 30, y - 8, panelW - 60, 55, 10, 10);
					g.setColor(Color.YELLOW);
					g.setFont(new Font("宋体", Font.BOLD, 24));
					int tw = g.getFontMetrics().stringWidth(items[i]);
					g.drawString(items[i], centerX - tw / 2, y + 30);
					g.drawString(arrow, centerX - tw / 2 - g.getFontMetrics().stringWidth(arrow), y + 30);
				} else {
					g.setColor(Color.WHITE);
					g.setFont(new Font("宋体", Font.PLAIN, 22));
					int tw = g.getFontMetrics().stringWidth(items[i]);
					g.drawString(items[i], centerX - tw / 2, y + 30);
				}
			}
		}
	}
	
	/**
	 * 绘制暂停菜单（两个选项：继续 / 保存退出）
	 */
	private void drawPauseMenu(Graphics g, GameThread gt) {
		// 半透明遮罩（覆盖全窗口）
		g.setColor(new Color(0, 0, 0, 160));
		g.fillRect(0, 0, 800, 600 + INFO_BAR_HEIGHT);
		
		// 暂停标题（居中）
		g.setColor(Color.WHITE);
		g.setFont(new Font("黑体", Font.BOLD, 42));
		String title = "游 戏 暂 停";
		int tw = g.getFontMetrics().stringWidth(title);
		g.drawString(title, (800 - tw) / 2, 180);
		
		// 菜单面板
		int panelX = 240, panelW = 320;
		g.setColor(new Color(30, 30, 60, 220));
		g.fillRoundRect(panelX, 220, panelW, 200, 20, 20);
		
		String[] items = {"继 续 游 戏", "保存并返回主界面"};
		int selected = gt.menuSelected;
		int cx = panelX + panelW / 2; // 面板居中 x = 400
		
		for(int i = 0; i < items.length; i++) {
			int y = 270 + i * 70;
			
			if(i == selected) {
				String arrow = "► ";
				g.setColor(new Color(255, 215, 0, 60));
				g.fillRoundRect(270, y - 8, 260, 50, 10, 10);
				g.setColor(Color.YELLOW);
				g.setFont(new Font("宋体", Font.BOLD, 22));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 30);
				g.drawString(arrow, cx - tw / 2 - g.getFontMetrics().stringWidth(arrow), y + 30);
			} else {
				g.setColor(new Color(200, 200, 255));
				g.setFont(new Font("宋体", Font.PLAIN, 20));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 30);
			}
		}
		
		// 底部：当前存档信息
		String slotInfo = (gt.currentSaveSlot >= 0) ?
				"保存到槽位 " + (gt.currentSaveSlot + 1) : "";
		g.setColor(Color.GRAY);
		g.setFont(new Font("宋体", Font.PLAIN, 14));
		g.drawString("当前: 第 " + gt.level + " 关 | 分数 " + gt.score + "  " + slotInfo,
				240, 470);
		
		// 提示（居中）
		String hint = "↑ ↓ 选择    ENTER 确认    ESC 继续";
		g.setColor(new Color(180, 180, 180));
		g.setFont(new Font("宋体", Font.PLAIN, 14));
		int hintW = g.getFontMetrics().stringWidth(hint);
		g.drawString(hint, (800 - hintW) / 2, 520);
	}

	/**
	 * 绘制顶部信息栏（移出到地图上方，双方都不能走到该位置）
	 * 布局：左→ P1血量+P1分数→ P2血量+P2分数→ 总得分→ 剩余敌人 | 中→ 关卡 | 右→ ESC菜单(可点击)
	 */
	private void drawInfoBar(Graphics g, GameThread gt) {
		int barH = INFO_BAR_HEIGHT;
		// 背景
		g.setColor(new Color(0, 0, 0, 180));
		g.fillRect(0, 0, 800, barH);
		// 底部边框线
		g.setColor(new Color(60, 60, 60));
		g.drawLine(0, barH - 1, 800, barH - 1);
		
		g.setFont(new Font("宋体", Font.BOLD, 14));
		FontMetrics fm = g.getFontMetrics();
		int textY = barH / 2 + fm.getAscent() / 2; // 文字基线垂直居中
		int hpCircleY = textY - 6; // 血量圆圈的 Y 位置
		
		int cursorX = 10; // 从左开始
		
		if(gt.isTwoPlayerMode) {
			// ---- P1 血量（绿色圆圈） + 分数 ----
			g.setColor(new Color(0, 200, 0));
			g.drawString("P1", cursorX, textY);
			cursorX += fm.stringWidth("P1") + 3;
			cursorX = drawHpCircles(g, cursorX, hpCircleY, gt.playerHp, PlayerTank.MAX_HP);
			g.setColor(new Color(0, 200, 0));
			String p1Score = " " + gt.score + "分";
			g.drawString(p1Score, cursorX, textY);
			cursorX += fm.stringWidth(p1Score) + 16; // 有点空隙
			
			// ---- P2 血量（蓝色圆圈） + 分数 ----
			g.setColor(new Color(100, 200, 255));
			g.drawString("P2", cursorX, textY);
			cursorX += fm.stringWidth("P2") + 3;
			cursorX = drawHpCircles(g, cursorX, hpCircleY, gt.player2Hp, PlayerTank2.MAX_HP);
			g.setColor(new Color(100, 200, 255));
			String p2Score = " " + gt.player2Score + "分";
			g.drawString(p2Score, cursorX, textY);
			cursorX += fm.stringWidth(p2Score) + 16; // 有点空隙
			
			// ---- 总得分 ----
			g.setColor(Color.YELLOW);
			String totalStr = "总得分:" + (gt.score + gt.player2Score);
			g.drawString(totalStr, cursorX, textY);
			cursorX += fm.stringWidth(totalStr) + 14;
			
			// ---- 剩余敌人 ----
			g.setColor(Color.ORANGE);
			String remainStr = "剩余:" + gt.enemyCount;
			g.drawString(remainStr, cursorX, textY);
		} else {
			// ---- P1 血量（红色圆圈） ----
			cursorX = drawHpCircles(g, cursorX, hpCircleY, gt.playerHp, PlayerTank.MAX_HP);
			g.setColor(Color.WHITE);
			String hpNumStr = "[" + gt.playerHp + "/" + PlayerTank.MAX_HP + "]";
			g.drawString(hpNumStr, cursorX + 3, textY);
			cursorX += 3 + fm.stringWidth(hpNumStr) + 16; // 有点空隙
			
			// ---- 分数 ----
			g.setColor(Color.YELLOW);
			String scoreStr = "分数:" + gt.score;
			g.drawString(scoreStr, cursorX, textY);
			cursorX += fm.stringWidth(scoreStr) + 10;
			
			// ---- 总得分 ----
			String totalStr = "总得分:" + gt.score;
			g.drawString(totalStr, cursorX, textY);
			cursorX += fm.stringWidth(totalStr) + 14;
			
			// ---- 剩余敌人 ----
			g.setColor(Color.ORANGE);
			String remainStr = "剩余:" + gt.enemyCount;
			g.drawString(remainStr, cursorX, textY);
		}
		
		// ---- 关卡（正中） ----
		g.setColor(Color.CYAN);
		String levelStr = "关卡 " + gt.level;
		int levelX = (800 - fm.stringWidth(levelStr)) / 2;
		g.drawString(levelStr, levelX, textY);
		
		// ---- ESC菜单（右上角，可鼠标点击） ----
		String escStr = "ESC菜单";
		int escX = 800 - 15 - fm.stringWidth(escStr);
		int escY = textY;
		// 圆角背景框
		g.setColor(new Color(200, 200, 200, 30));
		g.fillRoundRect(escX - 6, escY - fm.getAscent() + 2, 
				fm.stringWidth(escStr) + 12, fm.getHeight() - 2, 6, 6);
		g.setColor(new Color(180, 180, 180));
		g.drawRoundRect(escX - 6, escY - fm.getAscent() + 2, 
				fm.stringWidth(escStr) + 12, fm.getHeight() - 2, 6, 6);
		g.setColor(Color.LIGHT_GRAY);
		g.drawString(escStr, escX, escY);
	}
	
	/**
	 * 使用实心圆形绘制血量指示器（始终可见，空位画暗色实心圈）
	 * @param g 画笔
	 * @param x 起始X坐标
	 * @param y 圆心Y坐标
	 * @param hp 当前血量
	 * @param maxHp 最大血量
	 * @return 绘制结束后的X坐标
	 */
	private int drawHpCircles(Graphics g, int x, int y, int hp, int maxHp) {
		int size = 10;         // 圆圈直径
		int gap = 4;           // 圆圈间距
		for(int i = 0; i < maxHp; i++) {
			int cx = x + i * (size + gap);
			if(i < hp) {
				// 已满：红色实心圈 + 亮色高光
				g.setColor(new Color(220, 30, 30));
				g.fillOval(cx, y, size, size);
				g.setColor(new Color(255, 120, 120));
				g.fillOval(cx + 2, y + 1, size / 2, size / 2);
			} else {
				// 空位：暗色实心圈（始终可见）
				g.setColor(new Color(60, 60, 60));
				g.fillOval(cx, y, size, size);
				g.setColor(new Color(40, 40, 40));
				g.drawOval(cx, y, size, size);
			}
		}
		return x + maxHp * (size + gap);
	}
	
	/**
	 * 绘制半透明覆盖层（游戏结束/过关共用）
	 */
	private void drawOverlay(Graphics g, String title, Color titleColor, 
			String sub1, String sub2) {
		g.setColor(new Color(0, 0, 0, 150));
		g.fillRect(0, 0, 800, 600 + INFO_BAR_HEIGHT);
		
		g.setColor(titleColor);
		g.setFont(new Font("宋体", Font.BOLD, 56));
		g.drawString(title, 200, 260);
		
		g.setColor(Color.WHITE);
		g.setFont(new Font("宋体", Font.PLAIN, 24));
		g.drawString(sub1, 290, 330);
		
		g.setColor(Color.LIGHT_GRAY);
		g.setFont(new Font("宋体", Font.PLAIN, 18));
		g.drawString(sub2, 290, 380);
	}

	/**
	 * 绘制过关覆盖层（含继续下一关 / 保存并退出 两个选项）
	 */
	private void drawLevelClearOverlay(Graphics g, GameThread gt) {
		g.setColor(new Color(0, 0, 0, 150));
		g.fillRect(0, 0, 800, 600 + INFO_BAR_HEIGHT);
		
		// 标题（居中）
		g.setColor(Color.GREEN);
		g.setFont(new Font("宋体", Font.BOLD, 52));
		String titleStr = "第 " + gt.level + " 关 通 过!";
		int tw = g.getFontMetrics().stringWidth(titleStr);
		g.drawString(titleStr, (800 - tw) / 2, 200);
		
		// 得分（居中）
		String scoreText;
		if(gt.isTwoPlayerMode) {
			scoreText = "P1得分: " + gt.score + "  |  P2得分: " + gt.player2Score
					+ "  |  总分: " + (gt.score + gt.player2Score);
		} else {
			scoreText = "当前得分: " + gt.score;
		}
		g.setColor(Color.WHITE);
		g.setFont(new Font("宋体", Font.PLAIN, 22));
		int scoreW = g.getFontMetrics().stringWidth(scoreText);
		g.drawString(scoreText, (800 - scoreW) / 2, 260);
		
		// 选项面板
		int panelX = 240, panelW = 320;
		int cx = panelX + panelW / 2; // 面板居中 x = 400
		g.setColor(new Color(30, 30, 60, 220));
		g.fillRoundRect(panelX, 280, panelW, 170, 20, 20);
		
		String[] items = {"继 续 下 一 关", "保 存 并 退 出"};
		int selected = gt.menuSelected;
		
		for(int i = 0; i < items.length; i++) {
			int y = 313 + i * 70;
			if(i == selected) {
				g.setColor(new Color(255, 215, 0, 60));
				g.fillRoundRect(270, y - 8, 260, 50, 10, 10);
				g.setColor(Color.YELLOW);
				g.setFont(new Font("宋体", Font.BOLD, 22));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 22);
			} else {
				g.setColor(new Color(200, 200, 255));
				g.setFont(new Font("宋体", Font.PLAIN, 20));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 22);
			}
		}
		
		// 提示（居中）
		String hint = "↑ ↓ 选择    ENTER 确认";
		g.setColor(new Color(180, 180, 180));
		g.setFont(new Font("宋体", Font.PLAIN, 14));
		int hintW = g.getFontMetrics().stringWidth(hint);
		g.drawString(hint, (800 - hintW) / 2, 500);
	}
	
	/**
	 * 绘制游戏结束覆盖层（含重新开始 / 保存退出 两个选项）
	 */
	private void drawGameOverOverlay(Graphics g, GameThread gt) {
		int winH = 600 + INFO_BAR_HEIGHT;
		g.setColor(new Color(0, 0, 0, 150));
		g.fillRect(0, 0, 800, winH);
		
		// 标题（居中）
		g.setColor(Color.RED);
		g.setFont(new Font("宋体", Font.BOLD, 52));
		String titleStr = "游 戏 结 束";
		int tw = g.getFontMetrics().stringWidth(titleStr);
		g.drawString(titleStr, (800 - tw) / 2, 200);
		
		// 得分（居中）
		String scoreText;
		if(gt.isTwoPlayerMode) {
			scoreText = "P1得分: " + gt.score + "  |  P2得分: " + gt.player2Score
					+ "  |  总分: " + (gt.score + gt.player2Score);
		} else {
			scoreText = "最终得分: " + gt.score;
		}
		g.setColor(Color.WHITE);
		g.setFont(new Font("宋体", Font.PLAIN, 22));
		int scoreW = g.getFontMetrics().stringWidth(scoreText);
		g.drawString(scoreText, (800 - scoreW) / 2, 260);
		
		// 选项面板
		int panelX = 240, panelW = 320;
		int cx = panelX + panelW / 2;
		g.setColor(new Color(60, 30, 30, 220));
		g.fillRoundRect(panelX, 280, panelW, 170, 20, 20);
		
		String[] items = {"重 新 开 始", "保 存 退 出"};
		int selected = gt.menuSelected;
		
		for(int i = 0; i < items.length; i++) {
			int y = 313 + i * 70;
			if(i == selected) {
				g.setColor(new Color(255, 215, 0, 60));
				g.fillRoundRect(270, y - 8, 260, 50, 10, 10);
				g.setColor(Color.YELLOW);
				g.setFont(new Font("宋体", Font.BOLD, 22));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 22);
			} else {
				g.setColor(new Color(255, 200, 200));
				g.setFont(new Font("宋体", Font.PLAIN, 20));
				tw = g.getFontMetrics().stringWidth(items[i]);
				g.drawString(items[i], cx - tw / 2, y + 22);
			}
		}
		
		// 提示（居中）
		String hint = "↑ ↓ 选择    ENTER 确认";
		g.setColor(new Color(180, 180, 180));
		g.setFont(new Font("宋体", Font.PLAIN, 14));
		int hintW = g.getFontMetrics().stringWidth(hint);
		g.drawString(hint, (800 - hintW) / 2, 500);
	}
	
	// ==================== 鼠标事件 ====================
	
	@Override
	public void mouseClicked(MouseEvent e) {
	}

	@Override
	public void mousePressed(MouseEvent e) {
		GameThread gt = GameThread.instance;
		if(gt == null) return;
		
		int mx = e.getX();
		int my = e.getY();
		
		switch(gt.state) {
			case GameThread.STATE_MENU:
				handleMenuClick(mx, my, gt);
				break;
			case GameThread.STATE_PLAYING:
				// 检测点击 "ESC菜单" 按钮（信息栏右上角）
				if(isEscMenuClicked(mx, my, gt)) {
					gt.handleEsc(); // 暂停
				}
				break;
			case GameThread.STATE_PAUSED:
				// 暂停时也检测点击 ESC菜单 → 恢复游戏
				if(my < INFO_BAR_HEIGHT && isEscMenuClicked(mx, my, gt)) {
					gt.handleEsc(); // 恢复游戏
					return;
				}
				handlePauseClick(mx, my, gt);
				break;
			case GameThread.STATE_GAME_OVER:
				handleGameOverClick(mx, my, gt);
				break;
			case GameThread.STATE_LEVEL_CLEAR:
				handleLevelClearClick(mx, my, gt);
				break;
		}
	}
	
	/**
	 * 判断是否点击了右上角的 "ESC菜单" 按钮
	 */
	private boolean isEscMenuClicked(int mx, int my, GameThread gt) {
		// 重新计算 ESC菜单 文字位置（与 drawInfoBar 保持一致）
		String escStr = "ESC菜单";
		FontMetrics fm = getFontMetrics(new Font("宋体", Font.BOLD, 15));
		int escX = 800 - 15 - fm.stringWidth(escStr);
		int escW = fm.stringWidth(escStr) + 12;
		int escH = fm.getHeight() - 2;
		int textY = INFO_BAR_HEIGHT / 2 + fm.getAscent() / 2;
		int escBtnY = textY - fm.getAscent() + 2; // 按钮左上Y
		
		return mx >= escX - 6 && mx <= escX - 6 + escW &&
			   my >= escBtnY && my <= escBtnY + escH;
	}
	
	/**
	 * 处理主菜单鼠标点击（普通/槽位选择/覆盖确认三种模式）
	 */
	private void handleMenuClick(int mx, int my, GameThread gt) {
		int panelX = 220, panelW = 360; // 与 drawMenu 保持一致
		
		if(gt.confirmDelete) {
			// 删除确认：2个按钮，y = 410 + i*50
			if(mx < 270 || mx > 530) return;
			for(int i = 0; i < 2; i++) {
				int yTop = 410 + i * 50 - 6;
				int yBottom = 410 + i * 50 + 34;
				if(my >= yTop && my <= yBottom) {
					gt.menuSelected = i;
					gt.handleEnter();
					return;
				}
			}
		} else if(gt.choosingMode) {
			// 模式选择：2个选项，y = panelY(220) + 120 + i*60, i=0,1 → 340, 400
			if(mx < 250 || mx > 550) return;
			for(int i = 0; i < 2; i++) {
				int yTop = 340 + i * 60 - 6;
				int yBottom = 340 + i * 60 + 39;
				if(my >= yTop && my <= yBottom) {
					gt.menuSelected = i;
					gt.handleEnter();
					return;
				}
			}
		} else if(gt.confirmOverwrite) {
			// 覆盖确认：2个按钮，y = 410 + i*50
			if(mx < 270 || mx > 530) return;
			for(int i = 0; i < 2; i++) {
				int yTop = 410 + i * 50 - 6;
				int yBottom = 410 + i * 50 + 34;
				if(my >= yTop && my <= yBottom) {
					gt.menuSelected = i;
					gt.handleEnter();
					return;
				}
			}
		} else if(gt.choosingSlot) {
			if(mx < panelX + 10 || mx > panelX + panelW - 10) return;
			
			if(gt.continueMode) {
				// 继续游戏：只显示有存档的槽位，需要动态计算位置
				SaveData[] saves = SaveManager.getAllSlots();
				int occupiedCount = 0;
				for(SaveData sd : saves) if(sd.exists) occupiedCount++;
				int panelH = 75 + occupiedCount * 80;
				int panelY = Math.max(250, 370 - panelH / 2);
				
				int idx = 0;
				for(int i = 0; i < 3; i++) {
					if(!saves[i].exists) continue; // 跳过空槽位
					int y = panelY + 70 + idx * 80;
					// 检查是否点中删除按钮（靠右，与单人/双人上下对齐）
					int delBtnLeft = panelX + panelW - 75;
					int delBtnRight = panelX + panelW - 15;
					if(my >= y + 31 && my <= y + 53 && mx >= delBtnLeft && mx <= delBtnRight) {
						gt.confirmDelete = true;
						gt.deleteSlotTarget = i;
						gt.menuSelected = 0;
						return;
					}
					int yTop = y - 5;
					int yBottom = y + 60;
					if(my >= yTop && my <= yBottom) {
						gt.menuSelected = idx;
						gt.handleEnter();
						return;
					}
					idx++;
				}
			} else {
				// 新游戏：显示全部3个槽位
				SaveData[] saves = SaveManager.getAllSlots();
				int newPanelY = 260;
				for(int i = 0; i < 3; i++) {
					int y = newPanelY + 70 + i * 80;
					// 先检查是否点中删除按钮（仅限有存档的槽位，靠右对齐）
					int delBtnLeft = panelX + panelW - 75;
					int delBtnRight = panelX + panelW - 15;
					if(saves[i].exists && my >= y + 31 && my <= y + 53
							&& mx >= delBtnLeft && mx <= delBtnRight) {
						gt.confirmDelete = true;
						gt.deleteSlotTarget = i;
						gt.menuSelected = 0;
						return;
					}
					int yTop = y - 5;
					int yBottom = y + 60;
					if(my >= yTop && my <= yBottom) {
						gt.menuSelected = i;
						gt.handleEnter();
						return;
					}
				}
			}
		} else {
			// 普通主菜单：根据是否有存档决定选项数量
			boolean hasSave = SaveManager.hasAnySave();
			int itemCount = hasSave ? 2 : 1;
			int panelH = 29 + itemCount * 70;
			int panelY = 350 - panelH / 2;
			if(mx < panelX + 10 || mx > panelX + panelW - 10) return;
			for(int i = 0; i < itemCount; i++) {
				int y = panelY + 30 + i * 70;
				int yTop = y - 8;
				int yBottom = y + 47;
				if(my >= yTop && my <= yBottom) {
					gt.menuSelected = i;
					gt.handleEnter();
					return;
				}
			}
		}
	}
	
	/**
	 * 处理暂停菜单鼠标点击（2个选项）
	 * item i: y = 270 + i*70, 点击区域 [270, 530] x [y-8, y+42]
	 */
	private void handlePauseClick(int mx, int my, GameThread gt) {
		if(mx < 270 || mx > 530) return;
		for(int i = 0; i < 2; i++) {
			int yTop = 270 + i * 70 - 8;
			int yBottom = 270 + i * 70 + 42;
			
			if(my >= yTop && my <= yBottom) {
				gt.menuSelected = i;
				gt.handleEnter();
				return;
			}
		}
	}
	
	/**
	 * 处理过关覆盖层鼠标点击（2个选项）
	 * item i: y = 313 + i*70, 点击区域 [270, 530] x [y, y+50] 匹配绘制高亮范围
	 */
	private void handleLevelClearClick(int mx, int my, GameThread gt) {
		if(mx < 270 || mx > 530) return;
		for(int i = 0; i < 2; i++) {
			int y = 313 + i * 70;
			int yTop = y;
			int yBottom = y + 50;
			
			if(my >= yTop && my <= yBottom) {
				gt.menuSelected = i;
				gt.handleEnter();
				return;
			}
		}
	}
	
	/**
	 * 处理游戏结束菜单鼠标点击（2个选项）
	 */
	private void handleGameOverClick(int mx, int my, GameThread gt) {
		if(mx < 270 || mx > 530) return;
		for(int i = 0; i < 2; i++) {
			int y = 313 + i * 70;
			int yTop = y;
			int yBottom = y + 50;
			
			if(my >= yTop && my <= yBottom) {
				gt.menuSelected = i;
				gt.handleEnter();
				return;
			}
		}
	}

	@Override
	public void mouseReleased(MouseEvent e) {
	}

	@Override
	public void mouseEntered(MouseEvent e) {
	}

	@Override
	public void mouseExited(MouseEvent e) {
	}
	
	@Override
	public void run() {
		while(true) {
			this.repaint();
			try {
				Thread.sleep(30);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}		
		}
	}
}
