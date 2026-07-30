package com.tedu.controller;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.tedu.element.BotTank;
import com.tedu.element.Bullet;
import com.tedu.element.ElementObj;
import com.tedu.element.PaoPao;
import com.tedu.element.PlayerTank;
import com.tedu.element.PlayerTank2;
import com.tedu.element.Tank;
import com.tedu.element.Wall;
import com.tedu.manager.ElementManager;
import com.tedu.manager.GameElement;
import com.tedu.manager.GameLoad;
import com.tedu.manager.SaveManager;
import com.tedu.manager.SaveManager.SaveData;

/**
 * @说明 游戏主线程，状态机控制：菜单 → 游戏 → 过关/结束/暂停
 * @author renjj
 */
public class GameThread extends Thread{
	// 游戏状态常量
	public static final int STATE_MENU = 0;
	public static final int STATE_PLAYING = 1;
	public static final int STATE_GAME_OVER = 2;
	public static final int STATE_LEVEL_CLEAR = 3;
	public static final int STATE_PAUSED = 4;      // 暂停

	// 全局实例引用（供面板读取）
	public static GameThread instance;
	
	private ElementManager em;
	private boolean gameLoaded = false;
	
	// 游戏状态数据（公开供面板绘制 HUD）
	public int state = STATE_MENU;
	public int score = 0;
	public int level = 1;
	public int playerHp = 3;
	public int enemyCount = 0;
	
	// 菜单导航索引
	public int menuSelected = 0;
	
	// 主菜单选择槽位模式
	public boolean choosingSlot = false;
	// 覆盖确认模式
	public boolean confirmOverwrite = false;
	// 继续游戏选槽位模式（true=继续游戏选存档，false=新游戏选存档）
	public boolean continueMode = false;
	// 双人模式选择（新游戏选完槽位后）
	public boolean choosingMode = false;
	// 当前游戏会话对应的存档槽位（-1 = 未指定）
	public int currentSaveSlot = -1;
	
	// 删除确认模式
	public boolean confirmDelete = false;
	public int deleteSlotTarget = -1;
	
	// 双人模式标志
	public boolean isTwoPlayerMode = false;
	public int player2Hp = 3;
	public int player2Score = 0;
	
	// 记录已摧毁的墙壁位置（用于存档恢复）
	private List<String> destroyedWallsList = new ArrayList<>();
	
	/** 进入当前关卡时的分数快照，阵亡保存时用此值而非 0 */
	private int scoreAtLevelStart = 0;
	
	public GameThread() {
		em=ElementManager.getManager();
		instance = this;
	}
	
	@Override
	public void run() {
		while(true) {
			if(state == STATE_PLAYING) {
				gameTick();
			}
			try {
				sleep(10);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
	
	/**
	 * 一帧游戏逻辑
	 */
	private void gameTick() {
		if(!gameLoaded) return;
		
		Map<GameElement, List<ElementObj>> all = em.getGameElements();
		List<ElementObj> enemys = em.getElementsByKey(GameElement.ENEMY);
		List<ElementObj> bullets = em.getElementsByKey(GameElement.BULLET);
		List<ElementObj> maps = em.getElementsByKey(GameElement.MAPS);
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		
		// 更新所有元素（移动、换装、射击）
		moveAndUpdate(all, System.currentTimeMillis());
		
		// 碰撞检测
		bulletCollision(bullets, maps);
		bulletCollisionWithEnemy(bullets, enemys, players); // 敌方子弹只打玩家
		bulletCollision(bullets, players);
		
		// 坦克与坦克碰撞（玩家 vs 敌人）
		tankCollision();
		
		// 更新剩余敌人数量
		int aliveEnemies = 0;
		for(ElementObj e : enemys) {
			if(e.isLive()) aliveEnemies++;
		}
		enemyCount = aliveEnemies;
		
		// 检查玩家是否死亡（双人模式需全部死亡才结束）
		boolean playerAlive = false;
		for(ElementObj p : players) {
			if(p.isLive()) playerAlive = true;
		}
		if(!playerAlive) {
			String modeInfo = isTwoPlayerMode ? " P1得分="+score+" P2得分="+player2Score : "";
			System.out.println("游戏结束！最终得分: " + score + modeInfo);
			// 清除本关卡的战场信息（敌人/墙壁状态），保存为重置状态，槽位不删除
			// 分数保留进入本关卡时的值（如关卡4阵亡则保存关卡3打完的分数）
			if(currentSaveSlot >= 0) {
				SaveManager.saveGame(currentSaveSlot, level, scoreAtLevelStart, 3,
						360, 520, 0,
						"", "",  // 清空敌人
						isTwoPlayerMode ? 1 : 0,
						460, 520, 0, 3, 0);
			}
			state = STATE_GAME_OVER;
			menuSelected = 0;
			gameLoaded = false;
		}
		
		// 检查是否过关
		if(aliveEnemies == 0 && players.size() > 0) {
			state = STATE_LEVEL_CLEAR;
			gameLoaded = false;
		}
	}
	
	/**
	 * 坦克与坦克碰撞检测（玩家撞敌人）
	 */
	private void tankCollision() {
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		List<ElementObj> enemys = em.getElementsByKey(GameElement.ENEMY);
		
		for(int i = players.size() - 1; i >= 0; i--) {
			ElementObj player = players.get(i);
			if(!player.isLive()) continue;
			
			for(int j = enemys.size() - 1; j >= 0; j--) {
				ElementObj enemy = enemys.get(j);
				if(!enemy.isLive()) continue;
				
				if(player.pk(enemy)) {
					// 互相推开
					int pX = player.getX(), pY = player.getY();
					int eX = enemy.getX(), eY = enemy.getY();
					
					int overlapX = Math.min(pX + player.getW(), eX + enemy.getW())
							- Math.max(pX, eX);
					int overlapY = Math.min(pY + player.getH(), eY + enemy.getH())
							- Math.max(pY, eY);
					
					if(overlapX < overlapY) {
						int push = overlapX / 2 + 1;
						if(pX < eX) {
							player.setX(pX - push);
							enemy.setX(eX + push);
						} else {
							player.setX(pX + push);
							enemy.setX(eX - push);
						}
					} else {
						int push = overlapY / 2 + 1;
						if(pY < eY) {
							player.setY(pY - push);
							enemy.setY(eY + push);
						} else {
							player.setY(pY + push);
							enemy.setY(eY - push);
						}
					}
					
					// 无敌期间只推开，不造成任何伤害
					boolean playerInvincible = (player instanceof Tank 
							&& ((Tank) player).isInvincible());
					
					if(!playerInvincible) {
						// 以血换伤：玩家扣除1血，敌人直接摧毁
						// 玩家受到碰撞伤害
						if(player instanceof PlayerTank) {
							PlayerTank pt = (PlayerTank) player;
							pt.decreaseHp(1);
							playerHp = pt.getHp();
							if(pt.getHp() <= 0) {
								player.setLive(false);
							}
						} else if(player instanceof PlayerTank2) {
							PlayerTank2 pt2 = (PlayerTank2) player;
							pt2.decreaseHp(1);
							player2Hp = pt2.getHp();
							if(pt2.getHp() <= 0) {
								player.setLive(false);
							}
						}
						
						// 直接摧毁敌人（无论剩余多少血量）
						enemy.setLive(false);
						spawnExplosion(enemy.getX(), enemy.getY(), enemy.getW(), enemy.getH());
						score += 10 * level;
					}
					
					break;
				}
			}
		}
	}
	
	/**
	 * 在指定位置生成爆炸特效
	 */
	private void spawnExplosion(int x, int y, int w, int h) {
		int boomX = x + w / 2 - 20;
		int boomY = y + h / 2 - 20;
		String boomStr = boomX + "," + boomY + ",boom";
		PaoPao boom = new PaoPao();
		ElementObj boomObj = boom.createElement(boomStr);
		if(boomObj != null) {
			em.addElement(boomObj, GameElement.DIE);
		}
	}
	
	// ==================== 存档系统 ====================
	
	/**
	 * 保存游戏到指定槽位（收集完整战场状态）
	 */
	public void saveToSlot(int slot) {
		// 收集玩家状态
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		int playerX = 360, playerY = 520, playerDir = 0;
		int p2X = 460, p2Y = 520, p2Dir = 0, p2Hp = 3, p2Score = 0;
		if(!players.isEmpty() && players.get(0) instanceof Tank) {
			Tank p = (Tank) players.get(0);
			playerX = p.getX();
			playerY = p.getY();
			playerDir = p.getDir();
		}
		// 收集 P2 状态（双人模式）
		for(ElementObj p : players) {
			if(p instanceof PlayerTank2) {
				PlayerTank2 pt2 = (PlayerTank2) p;
				p2X = pt2.getX();
				p2Y = pt2.getY();
				p2Dir = pt2.getDir();
				p2Hp = pt2.getHp();
			}
		}
		p2Score = player2Score;
		
		// 收集敌人状态：x,y,dir,hp,speed,alive
		List<ElementObj> enemies = em.getElementsByKey(GameElement.ENEMY);
		StringBuilder enemiesSb = new StringBuilder();
		int eCount = 0;
		for(ElementObj e : enemies) {
			if(e instanceof Tank) {
				Tank t = (Tank) e;
				if(eCount++ > 0) enemiesSb.append(";");
				enemiesSb.append(t.getX()).append(",")
				         .append(t.getY()).append(",")
				         .append(t.getDir()).append(",")
				         .append(t.getHp()).append(",")
				         .append(t.getSpeed()).append(",")
				         .append(t.isLive());
			}
		}
		
		// 收集已摧毁的墙壁：type,x,y（从追踪列表获取，避免被 moveAndUpdate 提前移除）
		StringBuilder wallsSb = new StringBuilder();
		int wCount = 0;
		for(String wallKey : destroyedWallsList) {
			if(wCount++ > 0) wallsSb.append(";");
			wallsSb.append(wallKey);
		}
		
		boolean ok = SaveManager.saveGame(slot, level, score, playerHp,
				playerX, playerY, playerDir,
				enemiesSb.toString(), wallsSb.toString(),
				isTwoPlayerMode ? 1 : 0,
				p2X, p2Y, p2Dir, p2Hp, p2Score);
		if(ok) {
			System.out.println("游戏已保存到槽位 " + (slot + 1));
		}
	}
	
	/**
	 * 从指定槽位加载存档（恢复完整战场状态）
	 */
	public void loadFromSlot(int slot) {
		SaveData data = SaveManager.loadGame(slot);
		if(!data.exists) {
			System.out.println("槽位 " + (slot + 1) + " 无存档！");
			return;
		}
		System.out.println("读档成功: " + slot);
		
		// 恢复游戏状态
		level = data.level;
		score = data.score;
		playerHp = data.playerHp;
		isTwoPlayerMode = (data.playerMode == 1);
		player2Hp = data.player2Hp;
		player2Score = data.player2Score;
		
		// 加载关卡（地图 + 默认玩家 + 默认敌人 + 双人P2）
		state = STATE_PLAYING;
		gameLoaded = false;
		loadLevel();
		
		// ======== 恢复玩家位置和方向 ========
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		if(!players.isEmpty() && players.get(0) instanceof Tank) {
			Tank p = (Tank) players.get(0);
			p.setX(data.playerX);
			p.setY(data.playerY);
			p.setDir(data.playerDir);
			p.setHp(data.playerHp);
			playerHp = p.getHp();
		}
		
		// ======== 恢复 P2 位置和方向 ========
		Tank p1Tank = null;
		if(!players.isEmpty() && players.get(0) instanceof Tank) {
			p1Tank = (Tank) players.get(0);
		}
		if(isTwoPlayerMode) {
			for(ElementObj p : players) {
				if(p instanceof PlayerTank2) {
					Tank pt2 = (Tank) p;
					pt2.setX(data.player2X);
					pt2.setY(data.player2Y);
					pt2.setDir(data.player2Dir);
					pt2.setHp(data.player2Hp);
					player2Hp = pt2.getHp();
					
					// ======== 防止 P1 和 P2 位置重叠卡住 ========
					if(p1Tank != null && p1Tank.isLive() && pt2.isLive()) {
						Rectangle r1 = new Rectangle(p1Tank.getX(), p1Tank.getY(),
								p1Tank.getW(), p1Tank.getH());
						Rectangle r2 = new Rectangle(pt2.getX(), pt2.getY(),
								pt2.getW(), pt2.getH());
						if(r1.intersects(r2)) {
							// 从 P1 右侧偏移 100 像素
							int offsetX = p1Tank.getX() + 100;
							if(offsetX + pt2.getW() > 800) {
								offsetX = p1Tank.getX() - 100; // 左侧
							}
							if(offsetX < 0) offsetX = p1Tank.getX() + 60; // 保底
							pt2.setX(offsetX);
							System.out.println("读档检测到 P1/P2 重叠，已偏移 P2 到 (" +
									offsetX + "," + pt2.getY() + ")");
						}
					}
					break;
				}
			}
		}
		
		// ======== 恢复敌人状态 ========
		if(data.enemiesStr != null && !data.enemiesStr.isEmpty()) {
			// 清掉 loadLevel 生成的默认敌人
			em.getElementsByKey(GameElement.ENEMY).clear();
			String[] parts = data.enemiesStr.split(";");
			for(String part : parts) {
				if(part.isEmpty()) continue;
				String[] vals = part.split(",");
				if(vals.length < 6) continue;
				int ex = Integer.parseInt(vals[0]);
				int ey = Integer.parseInt(vals[1]);
				int edir = Integer.parseInt(vals[2]);
				int ehp = Integer.parseInt(vals[3]);
				int espeed = Integer.parseInt(vals[4]);
				boolean alive = Boolean.parseBoolean(vals[5]);
				
				String enemyStr = ex + "," + ey + ",bot";
				ElementObj obj = GameLoad.getObj("bot");
				if(obj != null) {
					ElementObj enemy = obj.createElement(enemyStr);
					if(enemy instanceof BotTank) {
						BotTank bt = (BotTank) enemy;
						bt.setDir(edir);
						bt.setHp(ehp);
						bt.setSpeed(espeed);
						if(!alive) bt.setLive(false);
					}
					em.addElement(enemy, GameElement.ENEMY);
				}
			}
		}
		
		// ======== 恢复已摧毁的墙壁 ========
		if(data.destroyedWallsStr != null && !data.destroyedWallsStr.isEmpty()) {
			String[] parts = data.destroyedWallsStr.split(";");
			List<ElementObj> maps = em.getElementsByKey(GameElement.MAPS);
			for(String part : parts) {
				if(part.isEmpty()) continue;
				String[] vals = part.split(",");
				if(vals.length < 3) continue;
				int wx = Integer.parseInt(vals[1]);
				int wy = Integer.parseInt(vals[2]);
				for(ElementObj w : maps) {
					if(w.getX() == wx && w.getY() == wy) {
						w.setLive(false);
						break;
					}
				}
			}
		}
		
		// 更新敌人计数
		List<ElementObj> enemys = em.getElementsByKey(GameElement.ENEMY);
		enemyCount = 0;
		for(ElementObj e : enemys) {
			if(e.isLive()) enemyCount++;
		}
		
		continueMode = false;
		gameLoaded = true;
		System.out.println("读档完成！关卡=" + level + " 分数=" + score + " HP=" + playerHp);
	}
	
	/**
	 * 获取当前菜单项的最大索引
	 */
	public int getMaxMenuIndex() {
		switch(state) {
			case STATE_MENU:
				if(confirmDelete) {
					return 1; // 确认删除 / 取消
				} else if(confirmOverwrite) {
					return 1; // 确认覆盖 / 取消
				} else if(choosingMode) {
					return 1; // 单人模式 / 双人模式
				} else if(choosingSlot) {
					if(continueMode) {
						// 只显示有存档的槽位
						int occupied = 0;
						for(int i = 0; i < 3; i++) {
							if(SaveManager.loadGame(i).exists) occupied++;
						}
						return Math.max(0, occupied - 1);
					}
					return 2; // 3个槽位 0~2
				}
				// 主菜单：无存档时只显示"开始新游戏"
				return SaveManager.hasAnySave() ? 1 : 0;
			case STATE_PAUSED:
				return 1; // 继续游戏 / 保存退出
			case STATE_LEVEL_CLEAR:
				return 1; // 继续下一关 / 保存并退出
			case STATE_GAME_OVER:
				return 1; // 重新开始 / 保存退出
			default:
				return 0;
		}
	}
	
	// ==================== 键盘事件处理 ====================
	
	/**
	 * 处理 ESC 键（暂停/继续/返回）
	 */
	public void handleEsc() {
		switch(state) {
			case STATE_MENU:
				if(confirmDelete) {
					// 从删除确认返回槽位选择
					confirmDelete = false;
					deleteSlotTarget = -1;
					choosingSlot = true;
					menuSelected = 0;
					System.out.println("返回槽位选择");
				} else if(confirmOverwrite) {
					// 从覆盖确认返回槽位选择（保持之前的模式）
					confirmOverwrite = false;
					choosingSlot = true;
					menuSelected = 0;
					System.out.println("返回槽位选择");
				} else if(choosingMode) {
					// 从模式选择返回槽位选择
					choosingMode = false;
					choosingSlot = true;
					menuSelected = 0;
					System.out.println("返回槽位选择");
				} else if(choosingSlot) {
					// 从槽位选择返回主菜单
					choosingSlot = false;
					continueMode = false;
					menuSelected = 0;
					System.out.println("返回主菜单");
				}
				break;
			case STATE_PLAYING:
				state = STATE_PAUSED;
				menuSelected = 0;
				System.out.println("游戏暂停");
				break;
			case STATE_PAUSED:
				state = STATE_PLAYING;
				System.out.println("继续游戏");
				break;
			default:
				break;
		}
	}
	
	/**
	 * 处理 UP/DOWN 键（菜单导航）
	 */
	public void handleMenuNav(int direction) {
		int max = getMaxMenuIndex();
		menuSelected += direction;
		if(menuSelected < 0) menuSelected = max;
		if(menuSelected > max) menuSelected = 0;
	}
	
	/**
	 * 从菜单开始新游戏
	 */
	public void startNewGame() {
		choosingSlot = false;
		confirmOverwrite = false;
		continueMode = false;
		choosingMode = false;
		state = STATE_PLAYING;
		score = 0;
		player2Score = 0;
		level = 1;
		playerHp = 3;
		player2Hp = 3;
		loadLevel();
	}
	
	/**
	 * 加载当前关卡
	 */
	private void loadLevel() {
		destroyedWallsList.clear(); // 清空上一局的墙壁摧毁记录
		GameLoad.clearAll();
		GameLoad.loadImg();
		GameLoad.loadObj();
		int mapId = (level - 1) % 10 + 1;
		GameLoad.MapLoad(mapId);
		GameLoad.loadPlay();
		if(isTwoPlayerMode) {
			GameLoad.loadPlay2();
		}
		GameLoad.loadEnemy(level);
		
		// 同步玩家血量到 UI
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		if(!players.isEmpty() && players.get(0) instanceof PlayerTank) {
			playerHp = ((PlayerTank) players.get(0)).getHp();
		}
		if(isTwoPlayerMode) {
			for(ElementObj p : players) {
				if(p instanceof PlayerTank2) {
					player2Hp = ((PlayerTank2) p).getHp();
					break;
				}
			}
		}
		
		// 统计敌人数
		List<ElementObj> enemys = em.getElementsByKey(GameElement.ENEMY);
		enemyCount = 0;
		for(ElementObj e : enemys) {
			if(e.isLive()) enemyCount++;
		}
		
		// 记录进入关卡时的分数快照（阵亡后重置战场时保留此分数）
		this.scoreAtLevelStart = this.score;
		
		gameLoaded = true;
	}
	
	/**
	 * 进入下一关
	 */
	public void nextLevel() {
		level++;
		state = STATE_PLAYING;
		loadLevel();
	}
	
	/**
	 * 处理 DELETE 键（删除当前选中的存档槽位）
	 * 仅在 choosingSlot 模式下可用
	 */
	public void handleDeleteKey() {
		if(!choosingSlot) return;
		int slotIdx = -1;
		if(continueMode) {
			// 跳过空槽位，找到第 menuSelected 个有存档的槽位
			int count = 0;
			for(int i = 0; i < 3; i++) {
				if(SaveManager.loadGame(i).exists) {
					if(count == menuSelected) {
						slotIdx = i;
						break;
					}
					count++;
				}
			}
		} else {
			slotIdx = menuSelected; // 新游戏模式：索引直接对应槽位
		}
		if(slotIdx >= 0 && SaveManager.loadGame(slotIdx).exists) {
			confirmDelete = true;
			deleteSlotTarget = slotIdx;
			menuSelected = 0;
			System.out.println("按 DELETE 删除槽位 " + (slotIdx + 1));
		}
	}
	
	/**
	 * 处理 ENTER 键（菜单确认）
	 */
	public void handleEnter() {
		switch(state) {
			case STATE_MENU:
				if(confirmDelete) {
					// 删除确认模式：menuSelected==0 确认删除，==1 取消
					if(menuSelected == 0) {
						SaveManager.deleteSlot(deleteSlotTarget);
					}
					confirmDelete = false;
					deleteSlotTarget = -1;
					choosingSlot = true;
					menuSelected = 0;
				} else if(confirmOverwrite) {
					// 覆盖确认模式：menuSelected==0 确认覆盖，==1 取消
					if(menuSelected == 0) {
						confirmOverwrite = false;
						// 进入模式选择
						choosingMode = true;
						menuSelected = 0;
					} else {
						confirmOverwrite = false;
						choosingSlot = true;
						menuSelected = 0;
					}
				} else if(choosingMode) {
					// 模式选择：menuSelected==0 单人，==1 双人
					isTwoPlayerMode = (menuSelected == 1);
					choosingMode = false;
					startNewGame();
				} else if(choosingSlot) {
					if(continueMode) {
						// 继续游戏：找到第 menuSelected 个有存档的槽位
						int count = 0;
						for(int i = 0; i < 3; i++) {
							if(SaveManager.loadGame(i).exists) {
								if(count == menuSelected) {
									currentSaveSlot = i;
									choosingSlot = false;
									continueMode = false;
									loadFromSlot(i);
									break;
								}
								count++;
							}
						}
					} else {
						// 新游戏：menuSelected 0~2 对应槽位 0~2
						SaveData sd = SaveManager.loadGame(menuSelected);
						if(sd.exists) {
							// 有旧存档，进入覆盖确认
							confirmOverwrite = true;
							menuSelected = 0;
					} else {
						// 空槽位，直接开始 → 进入模式选择
						currentSaveSlot = menuSelected;
						choosingSlot = false;
						choosingMode = true;
						menuSelected = 0;
					}
					}
				} else if(menuSelected == 0 && SaveManager.hasAnySave()) {
					// "继续游戏" → 进入槽位选择（只显示有存档的）
					choosingSlot = true;
					continueMode = true;
					menuSelected = 0;
				} else {
					// "开始新游戏"（或无存档时唯一选项）→ 进入槽位选择
					choosingSlot = true;
					continueMode = false;
					menuSelected = 0;
				}
				break;
			case STATE_PAUSED:
				if(menuSelected == 0) {
					state = STATE_PLAYING; // 继续游戏
				} else {
					// 保存并返回主界面，直接使用 currentSaveSlot
					if(currentSaveSlot >= 0) {
						saveToSlot(currentSaveSlot);
					} else {
						saveToSlot(0); // 保底
					}
					state = STATE_MENU;
					menuSelected = 0;
					gameLoaded = false;
				}
				break;
			case STATE_GAME_OVER:
				if(menuSelected == 0) {
					// 重新开始当前关卡
					state = STATE_PLAYING;
					loadLevel();
				} else {
					// 保存退出（保留进入本关时的分数，战场重置）
					if(currentSaveSlot >= 0) {
						SaveManager.saveGame(currentSaveSlot, level, scoreAtLevelStart, 3,
								360, 520, 0,
								"", "",
								isTwoPlayerMode ? 1 : 0,
								460, 520, 0, 3, 0);
					}
					state = STATE_MENU;
					menuSelected = 0;
				}
				break;
			case STATE_LEVEL_CLEAR:
				if(menuSelected == 0) {
					nextLevel(); // 继续下一关
				} else {
					// 保存并退出
					int saveSlot = (currentSaveSlot >= 0) ? currentSaveSlot : 0;
					saveToSlot(saveSlot);
					state = STATE_MENU;
					menuSelected = 0;
					gameLoaded = false;
					System.out.println("过关后保存并退出到主菜单");
				}
				break;
			default:
				break;
		}
	}
	
	// ==================== 碰撞检测 ====================
	
	/**
	 * 子弹碰撞检测（通用：可攻击所有目标）
	 */
	private void bulletCollision(List<ElementObj> bullets, List<ElementObj> targets) {
		for(int i = bullets.size() - 1; i >= 0; i--) {
			ElementObj bulletObj = bullets.get(i);
			if(!(bulletObj instanceof Bullet)) continue;
			if(!bulletObj.isLive()) continue;
			
			for(int j = targets.size() - 1; j >= 0; j--) {
				ElementObj target = targets.get(j);
				if(!target.isLive()) continue;
				
				if(bulletObj.pk(target)) {
					bulletObj.setLive(false);
					hitTarget(target, bulletObj);
					break;
				}
			}
		}
	}
	
	/**
	 * 子弹碰撞检测（敌方子弹只攻击玩家，不攻击同类）
	 */
	private void bulletCollisionWithEnemy(List<ElementObj> bullets, 
			List<ElementObj> enemies, List<ElementObj> players) {
		for(int i = bullets.size() - 1; i >= 0; i--) {
			ElementObj bulletObj = bullets.get(i);
			if(!(bulletObj instanceof Bullet)) continue;
			if(!bulletObj.isLive()) continue;
			
			Bullet bullet = (Bullet) bulletObj;
			
			// 敌方子弹不攻击敌人（跳过敌人列表，只检测玩家）
			if("enemy".equals(bullet.getOwner())) {
				// 敌方子弹 vs 墙壁（与通用逻辑一致）
				List<ElementObj> maps = em.getElementsByKey(GameElement.MAPS);
				for(int j = maps.size() - 1; j >= 0; j--) {
					ElementObj wall = maps.get(j);
					if(!wall.isLive()) continue;
					if(bullet.pk(wall)) {
						bullet.setLive(false);
						if(wall instanceof Wall) {
							String wt = ((Wall) wall).getWallType();
							if("RIVER".equals(wt) || "GRASS".equals(wt)) {
								bullet.setLive(true);
								continue;
							}
							if(!"IRON".equals(wt)) {
								wall.setLive(false);
								recordDestroyedWall(wall); // 记录被摧毁的墙壁
							}
						}
						break;
					}
				}
				// 敌方子弹 vs 玩家（支持双人）
				for(int j = players.size() - 1; j >= 0; j--) {
					ElementObj player = players.get(j);
					if(!player.isLive()) continue;
					if(bullet.pk(player)) {
						bullet.setLive(false);
						if(player instanceof PlayerTank) {
							PlayerTank pt = (PlayerTank) player;
							pt.decreaseHp(1);
							playerHp = pt.getHp();
							if(pt.getHp() <= 0) player.setLive(false);
						} else if(player instanceof PlayerTank2) {
							PlayerTank2 pt2 = (PlayerTank2) player;
							pt2.decreaseHp(1);
							player2Hp = pt2.getHp();
							if(pt2.getHp() <= 0) player.setLive(false);
						}
						break;
					}
				}
			} else {
				// 玩家子弹 vs 敌人
				for(int j = enemies.size() - 1; j >= 0; j--) {
					ElementObj enemy = enemies.get(j);
					if(!enemy.isLive()) continue;
					if(bullet.pk(enemy)) {
						bullet.setLive(false);
						hitTarget(enemy, bullet);
						break;
					}
				}
			}
		}
	}
	
	/**
	 * 记录已摧毁墙壁（存档恢复用）
	 */
	private void recordDestroyedWall(ElementObj wall) {
		if(wall instanceof Wall) {
			Wall w = (Wall) wall;
			String key = w.getWallType() + "," + w.getX() + "," + w.getY();
			if(!destroyedWallsList.contains(key)) {
				destroyedWallsList.add(key);
			}
		}
	}
	
	/**
	 * 处理命中目标后的逻辑
	 */
	private void hitTarget(ElementObj target, ElementObj bulletObj) {
		if(target instanceof Wall) {
			String wallType = ((Wall) target).getWallType();
			if("RIVER".equals(wallType) || "GRASS".equals(wallType)) {
				bulletObj.setLive(true);
				return;
			}
			if(!"IRON".equals(wallType)) {
				target.setLive(false);
				recordDestroyedWall(target); // 记录被摧毁的墙壁
			}
		} else if(target instanceof PlayerTank) {
			PlayerTank pt = (PlayerTank) target;
			pt.decreaseHp(1);
			playerHp = pt.getHp();
			if(pt.getHp() <= 0) target.setLive(false);
		} else if(target instanceof PlayerTank2) {
			PlayerTank2 pt2 = (PlayerTank2) target;
			pt2.decreaseHp(1);
			player2Hp = pt2.getHp();
			if(pt2.getHp() <= 0) target.setLive(false);
		} else if(target instanceof BotTank) {
			BotTank bt = (BotTank) target;
			bt.decreaseHp(1);
			if(bt.getHp() <= 0) {
				target.setLive(false);
				spawnExplosion(target.getX(), target.getY(), 
						target.getW(), target.getH());
				// 根据子弹所有者分配得分
				if(bulletObj instanceof Bullet) {
					String owner = ((Bullet) bulletObj).getOwner();
					if("player2".equals(owner)) {
						player2Score += 10 * level;
					} else {
						score += 10 * level;
					}
				} else {
					score += 10 * level;
				}
			}
		}
	}

	/**
	 * 移动并更新所有元素，移除已死亡对象
	 */
	public void moveAndUpdate(Map<GameElement, List<ElementObj>> all, long gameTime) {
		for(GameElement ge:GameElement.values()) {
			List<ElementObj> list = all.get(ge);
			for(int i=list.size()-1;i>=0;i--){	
				ElementObj obj=list.get(i);
				if(!obj.isLive()) {
					obj.die();
					list.remove(i);
					continue;
				}
				obj.model(gameTime);
			}
		}	
	}
	
}
