package com.tedu.manager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

/**
 * @说明 存档管理器，支持3个存档槽位的保存和读取
 * @author renjj
 */
public class SaveManager {
	
	private static final String SAVE_DIR = "save";
	private static final int SLOT_COUNT = 3;
	
	/** hasAnySave 的缓存值，每 1 秒刷新一次，避免频繁创建 File 对象 */
	private static Boolean hasAnySaveCache = null;
	private static long hasAnySaveCacheTime = 0;
	private static final long CACHE_TTL = 1000; // 1秒
	
	/**
	 * 存档数据结构
	 */
	public static class SaveData {
		public int slot;         // 槽位 1~3
		public int level;        // 关卡
		public int score;        // 分数
		public int playerHp;     // 玩家血量
		public String saveTime;  // 存档时间
		public boolean exists;   // 是否存在存档
		
		// === 完整游戏状态（用于精确恢复战场） ===
		public int playerX;           // 玩家 X 坐标
		public int playerY;           // 玩家 Y 坐标
		public int playerDir;         // 玩家方向
		public String enemiesStr;     // 敌人序列化: "x,y,dir,hp,speed,alive;..."
		public String destroyedWallsStr; // 已摧毁墙壁: "type,x,y;type,x,y;..."
		
		// === 双人模式 ===
		public int playerMode;        // 0=单人, 1=双人
		public int player2X, player2Y, player2Dir, player2Hp, player2Score;
		
		@Override
		public String toString() {
			if(!exists) return "空";
			return "关卡 " + level + "  |  HP: " + playerHp + "  |  分数: " + score;
		}
		
		/** 获取血量心形显示 */
		public String getHpHearts() {
			StringBuilder sb = new StringBuilder();
			for(int i = 0; i < playerHp; i++) sb.append("♥ ");
			return sb.toString().trim();
		}
	}
	
	/**
	 * 保存游戏到指定槽位（含完整游戏状态）
	 * @param slot 槽位 0~2
	 * @param level 当前关卡
	 * @param score 当前分数
	 * @param playerHp 玩家血量
	 * @param playerX 玩家 X 坐标
	 * @param playerY 玩家 Y 坐标
	 * @param playerDir 玩家方向
	 * @param enemiesStr 敌人序列化字符串
	 * @param destroyedWallsStr 已摧毁墙壁序列化字符串
	 * @return true 保存成功
	 */
	public static boolean saveGame(int slot, int level, int score, int playerHp,
			int playerX, int playerY, int playerDir,
			String enemiesStr, String destroyedWallsStr,
			int playerMode,
			int player2X, int player2Y, int player2Dir, int player2Hp, int player2Score) {
		ensureSaveDir();
		String filePath = SAVE_DIR + "/slot" + (slot + 1) + ".pro";
		
		Properties pro = new Properties();
		pro.setProperty("level", String.valueOf(level));
		pro.setProperty("score", String.valueOf(score));
		pro.setProperty("hp", String.valueOf(playerHp));
		pro.setProperty("player_x", String.valueOf(playerX));
		pro.setProperty("player_y", String.valueOf(playerY));
		pro.setProperty("player_dir", String.valueOf(playerDir));
		pro.setProperty("enemies", enemiesStr != null ? enemiesStr : "");
		pro.setProperty("player_mode", String.valueOf(playerMode));
		pro.setProperty("player2_x", String.valueOf(player2X));
		pro.setProperty("player2_y", String.valueOf(player2Y));
		pro.setProperty("player2_dir", String.valueOf(player2Dir));
		pro.setProperty("player2_hp", String.valueOf(player2Hp));
		pro.setProperty("player2_score", String.valueOf(player2Score));
		
		pro.setProperty("destroyed_walls", destroyedWallsStr != null ? destroyedWallsStr : "");
		
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
		pro.setProperty("time", sdf.format(new Date()));
		
		try (FileOutputStream out = new FileOutputStream(filePath)) {
			pro.store(out, "Tank Battle Save - Slot " + (slot + 1));
			System.out.println("存档成功: " + filePath);
			return true;
		} catch (IOException e) {
			System.out.println("存档失败: " + e.getMessage());
			e.printStackTrace();
			return false;
		}
	}
	
	/**
	 * 从指定槽位读取存档
	 * @param slot 槽位 0~2
	 * @return SaveData 对象
	 */
	public static SaveData loadGame(int slot) {
		SaveData data = new SaveData();
		data.slot = slot;
		data.exists = false;
		
		String filePath = SAVE_DIR + "/slot" + (slot + 1) + ".pro";
		File file = new File(filePath);
		if(!file.exists()) return data;
		
		Properties pro = new Properties();
		try (FileInputStream in = new FileInputStream(file)) {
			pro.load(in);
			data.level = Integer.parseInt(pro.getProperty("level", "1"));
			data.score = Integer.parseInt(pro.getProperty("score", "0"));
			data.playerHp = Integer.parseInt(pro.getProperty("hp", "3"));
			data.saveTime = pro.getProperty("time", "未知");
			data.exists = true;
			// 读取完整游戏状态
			data.playerX = Integer.parseInt(pro.getProperty("player_x", "360"));
			data.playerY = Integer.parseInt(pro.getProperty("player_y", "520"));
			data.playerDir = Integer.parseInt(pro.getProperty("player_dir", "0"));
			data.enemiesStr = pro.getProperty("enemies", "");
			data.destroyedWallsStr = pro.getProperty("destroyed_walls", "");
			// 双人模式状态
			data.playerMode = Integer.parseInt(pro.getProperty("player_mode", "0"));
			data.player2X = Integer.parseInt(pro.getProperty("player2_x", "460"));
			data.player2Y = Integer.parseInt(pro.getProperty("player2_y", "520"));
			data.player2Dir = Integer.parseInt(pro.getProperty("player2_dir", "0"));
			data.player2Hp = Integer.parseInt(pro.getProperty("player2_hp", "3"));
			data.player2Score = Integer.parseInt(pro.getProperty("player2_score", "0"));
		} catch (IOException e) {
			System.out.println("读档失败: " + e.getMessage());
			e.printStackTrace();
		}
		return data;
	}
	
	/**
	 * 获取所有槽位的存档信息（仅基本信息，不打印日志）
	 * @return SaveData[3]
	 */
	public static SaveData[] getAllSlots() {
		SaveData[] slots = new SaveData[SLOT_COUNT];
		for(int i = 0; i < SLOT_COUNT; i++) {
			slots[i] = loadGame(i);
		}
		return slots;
	}
	
	/**
	 * 删除指定槽位的存档文件
	 * @param slot 槽位 0~2
	 * @return true 删除成功
	 */
	public static boolean deleteSlot(int slot) {
		String filePath = SAVE_DIR + "/slot" + (slot + 1) + ".pro";
		File file = new File(filePath);
		if(file.exists()) {
			boolean deleted = file.delete();
			System.out.println("删除存档: " + filePath + " - " + (deleted ? "成功" : "失败"));
			clearHasAnySaveCache(); // 缓存失效
			return deleted;
		}
		return false;
	}
	
	/**
	 * 检查是否存在任何存档（带缓存，避免高频调用时频繁创建 File 对象）
	 * @return true 至少有一个存档
	 */
	public static boolean hasAnySave() {
		long now = System.currentTimeMillis();
		if(hasAnySaveCache != null && now - hasAnySaveCacheTime < CACHE_TTL) {
			return hasAnySaveCache;
		}
		for(int i = 0; i < SLOT_COUNT; i++) {
			String filePath = SAVE_DIR + "/slot" + (i + 1) + ".pro";
			if(new File(filePath).exists()) {
				hasAnySaveCache = true;
				hasAnySaveCacheTime = now;
				return true;
			}
		}
		hasAnySaveCache = false;
		hasAnySaveCacheTime = now;
		return false;
	}
	
	/**
	 * 清除 hasAnySave 缓存（当执行删除/创建存档时调用）
	 */
	public static void clearHasAnySaveCache() {
		hasAnySaveCache = null;
	}
	
	/**
	 * 确保存档目录存在
	 */
	private static void ensureSaveDir() {
		File dir = new File(SAVE_DIR);
		if(!dir.exists()) {
			dir.mkdirs();
			System.out.println("创建存档目录: " + SAVE_DIR);
		}
	}
}
