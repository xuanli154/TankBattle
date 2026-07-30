package com.tedu.manager;

import java.awt.Rectangle;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static com.tedu.manager.ElementManager.GAME_WIDTH;

import javax.swing.ImageIcon;

import com.tedu.element.BotTank;
import com.tedu.element.ElementObj;
import com.tedu.element.Wall;

/**
 * @说明  加载器(工具：用户读取配置文件的工具)工具类,大多提供的是 static方法
 * @author renjj
 *
 */
public class GameLoad {
//	得到资源管理器
	private static ElementManager em=ElementManager.getManager();
	
//	图片集合  使用map来进行存储     枚举类型配合移动(扩展)
	public static Map<String,ImageIcon> imgMap = new HashMap<>();
	
	public static Map<String,List<ImageIcon>> imgMaps;

//	用户读取文件的类
	private static Properties pro =new Properties();	
	/**
	 * @说明 传入地图id有加载方法依据文件规则自动产生地图文件名称，加载文件
	 * @param mapId  文件编号 文件id
	 */
	public static void MapLoad(int mapId) {
//		得到啦我们的文件路径
		String mapName="com/tedu/text/"+mapId+".map";
//		使用io流来获取文件对象   得到类加载器
		ClassLoader classLoader = GameLoad.class.getClassLoader();
		try (InputStream maps = classLoader.getResourceAsStream(mapName)) {
			if(maps ==null) {
				System.out.println("配置文件读取异常,请重新安装");
				return;
			}
//			以后用的 都是 xml 和 json
			pro.clear();
			pro.load(maps);
//			可以直接动态的获取所有的key，有key就可以获取 value
//			java学习中最好的老师 是 java的API文档。
			Enumeration<?> names = pro.propertyNames();
			while(names.hasMoreElements()) {//获取是无序的
//				这样的迭代都有一个问题：一次迭代一个元素。
				String key=names.nextElement().toString();
//				System.out.println(pro.getProperty(key)); // 已注释：地图坐标调试
//				就可以自动的创建和加载 我们的地图啦 
				String [] arrs=pro.getProperty(key).split(";");
				for(int i=0;i<arrs.length;i++) {
					ElementObj obj=getObj("wall");  
					if(obj == null) continue;
					ElementObj element = obj.createElement(key+","+arrs[i]);
//					System.out.println(element);
					if(element != null) {
						em.addElement(element, GameElement.MAPS);
					}
				}
			}	
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	/**
	 *@说明 加载图片代码
	 *加载图片 代码和图片之间差 一个 路径问题 
	 */
	public static void loadImg() {//可以带参数，因为不同的关也可能需要不一样的图片资源
		String texturl="com/tedu/text/GameData.pro";//文件的命名可以更加有规律
		ClassLoader classLoader = GameLoad.class.getClassLoader();
		try (InputStream texts = classLoader.getResourceAsStream(texturl)) {
			pro.clear();
			pro.load(texts);
			Set<Object> set = pro.keySet();//是一个set集合
			for(Object o:set) {
				String url=pro.getProperty(o.toString());
//				System.out.println("加载图片: " + o + " -> " + url);
				ImageIcon icon = new ImageIcon(url);
				if(icon.getImage() == null || icon.getIconWidth() <= 0) {
					System.out.println("图片加载失败: " + url);
				} else {
//					System.out.println("  成功: " + icon.getIconWidth() + "x" + icon.getIconHeight());
				}
				imgMap.put(o.toString(), icon);
			}
			
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
	/**
	 * 扩展： 使用配置文件，来实例化对象 通过固定的key(字符串来实例化)
	 */
	private static Map<String,Class<?>> objMap=new HashMap<>();
	private static boolean objLoaded = false;
	
	public static void loadObj() {
		if(objLoaded) return; // 只加载一次
		String texturl="com/tedu/text/obj.pro";//文件的命名可以更加有规律
		ClassLoader classLoader = GameLoad.class.getClassLoader();
		try (InputStream texts = classLoader.getResourceAsStream(texturl)) {
			if(texts == null) {
				System.out.println("obj.pro 未找到！");
				return;
			}
			pro.clear();
			pro.load(texts);
			Set<Object> set = pro.keySet();//是一个set集合
			for(Object o:set) {
				String classUrl=pro.getProperty(o.toString());
				System.out.println("加载类: " + o + " -> " + classUrl);
				Class<?> forName = Class.forName(classUrl);
				objMap.put(o.toString(), forName);
			}
			objLoaded = true;
		} catch (IOException e) {
			e.printStackTrace();
		} catch (ClassNotFoundException e) {
			System.out.println("类未找到: " + e.getMessage());
			e.printStackTrace();
		}
	}
	
	/**
	 * 检查矩形是否与任何墙壁碰撞
	 * @param x 矩形x
	 * @param y 矩形y
	 * @param w 矩形宽
	 * @param h 矩形高
	 * @return true=与墙体碰撞，false=安全
	 */
	private static boolean overlapsWithWall(int x, int y, int w, int h) {
		List<ElementObj> walls = em.getElementsByKey(GameElement.MAPS);
		Rectangle tankRect = new Rectangle(x, y, w, h);
		for(ElementObj wall : walls) {
			if(!wall.isLive()) continue;
			if(wall instanceof Wall) {
				String wallType = ((Wall) wall).getWallType();
				// 草地、河流不阻挡坦克生成
				if("GRASS".equals(wallType) || "RIVER".equals(wallType)) {
					continue;
				}
				if(tankRect.intersects(wall.getRectangle())) {
					return true;
				}
			}
		}
		return false;
	}
	
	/**
	 * 在水平方向寻找安全生成位置
	 * @param baseX 基准x
	 * @param y y坐标
	 * @param w 坦克宽
	 * @param h 坦克高
	 * @return 安全的x坐标，找不到返回-1
	 */
	private static int findSafeX(int baseX, int y, int w, int h) {
		// 先检查当前位置
		if(!overlapsWithWall(baseX, y, w, h)) {
			return baseX;
		}
		// 左右试探偏移
		int[] offsets = {20, -20, 40, -40, 60, -60, 80, -80, 100, -100, 120, -120};
		for(int offset : offsets) {
			int tryX = baseX + offset;
			// 边界检查
			if(tryX < 0 || tryX + w > GAME_WIDTH) continue;
			if(!overlapsWithWall(tryX, y, w, h)) {
				return tryX;
			}
		}
		return -1; // 找不到安全位置
	}
	
	/**
	 * 加载玩家（带墙体碰撞检测）
	 */
	public static void loadPlay() {
		loadObj();
		// 默认玩家位置
		int playerX = 360;
		int playerY = 520;
		int tankW = 40;
		int tankH = 40;
		
		// 获取玩家坦克实际尺寸（如果有图片）
		ImageIcon upIcon = imgMap.get("player1_up");
		if(upIcon != null) {
			tankW = upIcon.getIconWidth();
			tankH = upIcon.getIconHeight();
		}
		
		// 检测并调整位置
		int safeX = findSafeX(playerX, playerY, tankW, tankH);
		if(safeX >= 0) {
			playerX = safeX;
		} else {
			// 如果水平全堵，尝试向上找位置
			for(int tryY = playerY; tryY > 100; tryY -= 40) {
				safeX = findSafeX(playerX, tryY, tankW, tankH);
				if(safeX >= 0) {
					playerX = safeX;
					playerY = tryY;
					break;
				}
			}
		}
		
		String playStr = playerX + "," + playerY + ",player1";
		ElementObj obj = getObj("player1");
		if(obj != null) {
			ElementObj play = obj.createElement(playStr);
			if(play != null) {
				em.addElement(play, GameElement.PLAY);
			}
		}
	}
	
	/**
	 * 加载玩家2（双人模式使用），偏移 P1 后方安全位置
	 */
	public static void loadPlay2() {
		loadObj();
		// 找 P1 的位置来确定 P2 偏移
		List<ElementObj> players = em.getElementsByKey(GameElement.PLAY);
		int p2X = 460, p2Y = 520;
		int tankW = 40, tankH = 40;
		
		// 获取 P2 图片尺寸
		ImageIcon upIcon = imgMap.get("player2_up");
		if(upIcon != null) {
			tankW = upIcon.getIconWidth();
			tankH = upIcon.getIconHeight();
		}
		
		if(!players.isEmpty()) {
			p2X = players.get(0).getX() + 100; // 偏移 P1 右侧100像素
			p2Y = players.get(0).getY();
		}
		
		// 墙体碰撞检测
		int safeX = findSafeX(p2X, p2Y, tankW, tankH);
		if(safeX >= 0) {
			p2X = safeX;
		} else {
			// 水平堵住，尝试向上
			for(int tryY = p2Y; tryY > 100; tryY -= 40) {
				safeX = findSafeX(p2X, tryY, tankW, tankH);
				if(safeX >= 0) {
					p2X = safeX;
					p2Y = tryY;
					break;
				}
			}
			if(safeX < 0) {
				p2X = 460; // 保底
				p2Y = 520;
			}
		}
		
		String play2Str = p2X + "," + p2Y + ",player2";
		ElementObj obj = getObj("player2");
		if(obj != null) {
			ElementObj p2 = obj.createElement(play2Str);
			if(p2 != null) {
				em.addElement(p2, GameElement.PLAY);
			}
		}
	}
	
	/**
	 * 加载敌方坦克（按关卡难度，带墙体碰撞检测）
	 * @param level 当前关卡数，影响敌人血量和速度
	 */
	public static void loadEnemy(int level) {
		int count = 3 + level; // 关卡越高敌人越多
		if(count > 8) count = 8;
		int[][] enemyPos = {{100, 0}, {350, 0}, {600, 0}, {200, 0}, {500, 0}, {50, 0}, {400, 0}, {750, 0}};
		int tankW = 40;
		int tankH = 40;
		
		// 获取敌人坦克实际尺寸
		ImageIcon botUp = imgMap.get("bot_up");
		if(botUp != null) {
			tankW = botUp.getIconWidth();
			tankH = botUp.getIconHeight();
		}
		
		int spawned = 0;
		for(int i = 0; i < enemyPos.length && spawned < count; i++) {
			int baseX = enemyPos[i][0];
			int baseY = enemyPos[i][1];
			
			// 检测并调整位置（避开墙体）
			int safeX = findSafeX(baseX, baseY, tankW, tankH);
			if(safeX < 0) {
	//			System.out.println("警告: 敌人位置 (" + baseX + "," + baseY + ") 被墙体阻挡，跳过");
				continue; // 找不到安全位置，跳过此敌人
			}
			
			String enemyStr = safeX + "," + baseY + ",bot";
			ElementObj obj = getObj("bot");
			if(obj != null) {
				ElementObj enemy = obj.createElement(enemyStr);
				if(enemy instanceof BotTank) {
					// 敌人移速减慢: 1 + level/3, 最高4
					int enemySpeed = 1 + level / 3;
					if(enemySpeed > 4) enemySpeed = 4;
					((BotTank) enemy).setHp(level);
					((BotTank) enemy).setSpeed(enemySpeed);
				}
				if(enemy != null) {
					em.addElement(enemy, GameElement.ENEMY);
					spawned++;
				}
			}
		}
//		System.out.println("实际生成敌人: " + spawned + "/" + count);
	}
	
	/**
	 * 清空所有元素（重新开始游戏时调用）
	 */
	public static void clearAll() {
		em.getGameElements().clear();
		for(GameElement ge : GameElement.values()) {
			em.getGameElements().put(ge, new java.util.ArrayList<>());
		}
		objLoaded = false;
		objMap.clear();
	}
	
	public static ElementObj getObj(String str) {
		try {
			Class<?> class1 = objMap.get(str);
			if(class1 == null) {
				System.out.println("getObj: 未找到类映射 key=" + str);
				return null;
			}
			// 使用 Constructor.newInstance() 替代废弃的 Class.newInstance()
			Constructor<?> constructor = class1.getDeclaredConstructor();
			Object newInstance = constructor.newInstance();
			if(newInstance instanceof ElementObj) {
				return (ElementObj)newInstance;   //这个对象就和 new Play()等价
//				新建立啦一个叫  GamePlay的类
			}
		} catch (InstantiationException | IllegalAccessException e) {
			e.printStackTrace();
		} catch (InvocationTargetException e) {
			e.getCause().printStackTrace();
		} catch (NoSuchMethodException e) {
			System.out.println("getObj: 类缺少无参构造方法: " + str);
			e.printStackTrace();
		}
		return null;
	}
	
//	用于测试
	public static void main(String[] args) {
		MapLoad(5);
		
		
		try {
//			通过类路径名称， com.tedu.Play
			Class<?> forName = Class.forName("");
//			通过类名  可以直接访问到这个类
			Class<?> forName1=GameLoad.class;
//			通过实体对象 获取 反射对象
			GameLoad gameLoad = new GameLoad();
			Class<? extends GameLoad> class1 = gameLoad.getClass();
			
			
			
		} catch (ClassNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}
	
	
	
	
}
