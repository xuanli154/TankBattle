# 坦克大战游戏项目文档

> 本文档由 AI 自动维护。每次修改后请同步更新本文档，确保新对话中的 AI 能快速理解项目全貌。
> 维护此文档任务优先级为最高

---

## 一、项目基本信息

| 字段 | 值 |
|------|----|
| **项目名称** | hnsfGameFram（华南师范坦克大战游戏框架） |
| **开发语言** | Java（JDK 8+） |
| **UI 框架** | Java Swing（JFrame + JPanel） |
| **项目类型** | Eclipse Java Project |
| **入口类** | `src/com/tedu/game/GameStart.java` |
| **主窗口** | 客户区 800×655（信息栏 55px + 游戏区 600px），标题"坦克大战" |
| **关卡数量** | 10 个内置地图（循环通关） |
| **作者** | renjj |

---

## 二、技术栈

| 技术 | 说明 |
|------|------|
| **Java SE** | 核心语言，JDK 8+ |
| **Swing** | GUI 界面（JFrame / JPanel / Graphics） |
| **多线程** | GameThread（帧循环，10ms）、GameMainJPanel（刷新线程，30ms+快照安全绘制） |
| **反射** | GameLoad 通过 `Class.forName()` + `newInstance()` 动态加载游戏元素（类缓存 `objMap`，避免重复反射） |
| **IO / Properties** | 配置文件解析（.pro 映射文件、.map 地图文件、存档文件） |
| **集合框架** | HashMap / ArrayList 管理游戏元素，`Set<Integer>` 管理键盘按键状态 |
| **设计模式** | 单例（ElementManager）、模板方法（`ElementObj.model()` 为 `final`，固定 `updateImage→move→add` 顺序）、MVC |
| **DIR_OFFSETS 查表** | 方向→(dx,dy) 二维数组消除全部 switch，应用于 Tank 移动/射击、Bullet 飞行 |
| **Rectangle 缓存** | `ElementObj.getRectangle()` 复用 `rectCache` 避免每帧 new Rectangle（GC 优化） |
| **快照安全绘制** | `ElementManager.getSnapshot()` 逐个复制 List，避免绘制线程与游戏线程的 `ConcurrentModificationException` |

---

## 三、项目结构

```
hnsfGameFram/
├── README.md                     ← 本技术文档（AI 自动读取）
├── .classpath / .project         ← Eclipse 项目配置
├── 华南师范授课时间.txt           ← 课程安排说明
├── save/                         ← 存档目录（运行后自动生成，slot1~3.pro）
├── image/                        ← 图片资源
│   ├── tank/play1/               ← P1 坦克四方向贴图（player1_up/down/left/right.png）
│   ├── tank/play2/               ← P2 坦克四方向贴图（player2_up/down/left/right.png）
│   ├── tank/bot/                 ← 敌方坦克四方向贴图（bot_up/down/left/right.png）
│   ├── wall/                     ← 墙壁贴图（brick/iron/grass/river/base/break_base.png）
│   ├── boom/boom.png             ← 爆炸 4 帧合图
│   ├── tool/                     ← 道具图标素材（未使用）
│   └── login_background.png      ← 主菜单背景
│   └── icon.png                  ← 窗口图标
├── src/com/tedu/
│   ├── game/GameStart.java       ← 程序入口（main）
│   ├── controller/
│   │   ├── GameListener.java     ← 键盘监听（WASD/射击/ESC/UP/DOWN/ENTER/DELETE）
│   │   └── GameThread.java       ← 游戏主线程（状态机 + 碰撞 + 存档 + 菜单导航）
│   ├── element/
│   │   ├── ElementObj.java       ← 元素基类（坐标/碰撞/模板方法 final model()/Rectangle缓存）
│   │   ├── Tank.java             ← 坦克基类（DIR_OFFSETS 统一方向/移动/射击/统一键盘处理）
│   │   ├── PlayerTank.java       ← 玩家1坦克（WASD+J/空格, MAX_HP=3, 不再重写 move()/add()）
│   │   ├── PlayerTank2.java      ← 玩家2坦克（↑↓←→+K/小键盘1, MAX_HP=3, 同理继承基类）
│   │   ├── BotTank.java          ← 敌方坦克（AI随机移动射击, DIR_OFFSETS 移动）
│   │   ├── Bullet.java           ← 子弹（DIR_OFFSETS 飞行, P1白/P2青/敌红, 6px/帧）
│   │   ├── Wall.java             ← 墙壁（BRICK/IRON/GRASS/RIVER/BASE, 5种类型）
│   │   └── PaoPao.java           ← 爆炸特效（boom.png 4帧动画·自销毁·支持循环模式）
│   ├── manager/
│   │   ├── ElementManager.java   ← 元素管理器（单例·饱汉模式·getSnapshot()快照线程安全）
│   │   ├── GameElement.java      ← 元素枚举（MAPS/PLAY/ENEMY/BULLET/DIE/BOSS/PLAYFILE）
│   │   ├── GameLoad.java         ← 加载器（图片/类反射缓存/地图/玩家+避墙/敌人+难度）
│   │   └── SaveManager.java      ← 存档管理器（3槽位·Properties·完整战场状态·双人·缓存）
│   ├── show/
│   │   ├── GameJFrame.java       ← 游戏窗体（pack()正确客户区尺寸·窗口失焦自动暂停）
│   │   └── GameMainJPanel.java   ← 游戏主面板（快照绘制+HUD+菜单/暂停/过关覆盖+鼠标点击）
│   └── text/
│       ├── GameData.pro          ← 图片资源路径映射
│       ├── obj.pro               ← 类名→包路径映射（反射用）
│       └── 1.map ~ 10.map        ← 10 个关卡地图数据
└── bin/                          ← 编译输出（与 src 镜像）
```

---

## 四、架构设计（MVC）

| 层级 | 包 | 职责 |
|------|----|------|
| **Model（模型）** | `element` | 游戏元素（坦克、子弹、墙壁、爆炸）、继承体系 `ElementObj→Tank→PlayerTank/PlayerTank2/BotTank` |
| **View（视图）** | `show` | Swing 窗体 + 面板绘制（快照安全渲染、HUD、菜单、暂停、存档槽、鼠标点击） |
| **Controller（控制）** | `controller` | 键盘监听 + 帧循环（状态机、碰撞检测、存档、菜单导航） |
| **Manager（管理）** | `manager` | 单例管理器、快照机制、图片/类反射缓存/地图加载/存档管理与缓存 |

### 核心流程

```
GameStart.main()
  → GameJFrame（注入 JPanel / Listener / Thread）
    → GameMainJPanel.run() 每30ms repaint()  [使用 getSnapshot() 安全绘制]
    → GameThread.run() 每10ms gameTick()
      → moveAndUpdate(all, gameTime) 对所有元素调用 model()（updateImage→move→add）
      → bulletCollision() + bulletCollisionWithEnemy() 子弹碰撞（含敌方子弹专用分离）
      → tankCollision() 坦克碰撞（互相推开+扣血+分数）
      → 胜负判定 / 过关判定
```

### Tank 重构核心

- **DIR_OFFSETS 查表**：`{UP→{0,-1}, DOWN→{0,1}, LEFT→{-1,0}, RIGHT→{1,0}}` 消除全部 switch
- **统一键盘处理**：`pressedKeys(Set) + directionKeyCodes(int[]) + fireKeyCodes(Set)`，PlayerTank/PlayerTank2 只需设置按键值，move()/add() 由基类完成
- **`tryMove()`**：使用 Rectangle intersection 检测坦克碰撞体积，含边界+墙壁检测

### 状态机

| 状态 | 值 | 说明 |
|------|----|------|
| `STATE_MENU` | 0 | 主菜单（包含多种子模式：主菜单/选槽位/覆盖确认/删除确认/选模式） |
| `STATE_PLAYING` | 1 | 游戏中（更新+碰撞+绘制） |
| `STATE_GAME_OVER` | 2 | 游戏结束（半透明覆盖层，显示分数，ENTER返回） |
| `STATE_LEVEL_CLEAR` | 3 | 过关（显示分数，"继续下一关"/"保存并退出"二选一） |
| `STATE_PAUSED` | 4 | 暂停（画面定格，叠加暂停菜单，ESC/WASD/UP/DOWN/ENTER/鼠标均可操作） |

### 菜单导航状态机

```
[主菜单] → "开始新游戏" → [选存档槽位(3个全部显示)]
                ├→ [空槽位] → [选模式(单人/双人)] → [游戏]
                └→ [有存档] → [覆盖确认?] → [选模式(单人/双人)] → [游戏]
        → "继续游戏"    → [选有存档的槽位(跳过空槽)] → [直接读档]
        [各子菜单均可 ESC 回退]
[暂停]  → "继续游戏" / "保存并返回主界面"（保存到 currentSaveSlot）
[过关]  → "继续下一关" / "保存并退出"
[游戏结束] → ENTER/鼠标点击 返回主菜单
[槽位选择] → DELETE 键 → [删除确认(确认删除/取消)] → ESC 回退
```

---

## 五、UI 渲染层级（由底到顶）

1. **主菜单背景**（`login_background.png` 拉伸至 800×655）
2. **信息栏**（55px 顶部专属区域，游戏元素不可进入）
3. **游戏元素**（通过 `g.create().translate(0, 55)` 整体下移渲染）
4. **暂停半透明遮罩** + 暂停菜单
5. **游戏结束/过关** 半透明覆盖层

### 信息栏布局（`drawInfoBar()`）

```
左区 (从x=10开始):  P1血量圆圈 + P1分数 | P2血量圆圈 + P2分数(双人) | 总得分 | 剩余敌人
中区 (水平居中):    关卡 X
右区 (右上角):      ESC菜单 (圆角边框, 可鼠标点击)
```

- 单/双人模式布局自适应，双人时 P1 文字绿色、P2 文字蓝色
- 血量使用 `drawHpCircles()` 绘制实心圆（已满红色+高光，空位深灰色始终可见）
- `isEscMenuClicked(mx, my)` 检测点击区域，`mousePressed()` 中处理暂停/继续

---

## 六、编码规范

### 6.1 包命名
- 全部小写，`com.tedu.xxx`

### 6.2 类命名
- **大驼峰**：`GameStart`, `PlayerTank`, `ElementManager`, `SaveManager`
- 抽象类加 `abstract` 关键字，基类用 `ElementObj` / `Tank`

### 6.3 方法命名
- **小驼峰**：`gameTick()`, `loadEnemy()`, `loadLevel()`, `saveToSlot()`
- 抽象方法使用 `protected` 修饰，模板方法 `model()` 使用 `final`

### 6.4 常量和枚举
- 静态常量全大写+下划线：`STATE_MENU`, `MAX_HP`, `INFO_BAR_HEIGHT`
- 枚举类型 `GameElement` 管理所有游戏元素分类

### 6.5 注释规范
- 类头部 `@说明` / `@author` Javadoc
- 方法头部 `@说明` / `@param` / `@return` Javadoc
- 关键逻辑处有 `@扩展` / `@问题` 等学习注释

### 6.6 单例模式
- ElementManager 采用 **饱汉模式**（`synchronized` 线程锁）
- 通过 `getManager()` 全局访问

### 6.7 配置文件驱动
- 图片路径通过 `GameData.pro` 配置
- 类映射通过 `obj.pro` + 反射加载（不硬编码 `new`）
- 地图通过 `.map` 文件加载（格式：`BRICK=x,y;x,y;...`）
- 存档通过 `save/slotN.pro` 存储（Properties 格式）

---

## 七、已实现功能

### ✅ 核心玩法
- [x] WASD 控制玩家1坦克移动
- [x] ↑↓←→ 控制玩家2坦克移动（双人模式）
- [x] J / 空格 射击（P1），小键盘1 / K 射击（P2）
- [x] ENTER 键确认菜单选择
- [x] 10 个关卡地图循环（`1.map` ~ `10.map`）
- [x] **过关菜单二选一**：每关通过后显示"继续下一关"/"保存并退出"两个选项（↑↓+ENTER 或鼠标点击）
- [x] 碰撞检测（子弹 vs 墙壁/敌人/玩家）
- [x] **坦克碰撞体积**：`Tank.tryMove()` 检测 `Rectangle` 重叠，防止坦克互相穿过

### ✅ Tank 重构（DIR_OFFSETS + 统一键盘）
- [x] **DIR_OFFSETS 查表**：`{UP→{0,-1}, DOWN→{0,1}, LEFT→{-1,0}, RIGHT→{1,0}}` 二维数组消除全部方向 switch
- [x] **统一键盘处理**：Tank 基类引入 `pressedKeys(Set) + directionKeyCodes(int[]) + fireKeyCodes(Set)`
- [x] **PlayerTank/PlayerTank2 简化**：不再重写 `move()` 和 `add()`，仅设置按键码和调用 `handleDirectionKey/handleFireKey`
- [x] **`handleDirectionKey()` / `handleFireKey()`**：基类辅助方法，子类 keyClick 中调用
- [x] **`fire()` 统一射击**：Tank 基类使用 DIR_OFFSETS 计算子弹出生位置，子类无需重写
- [x] **Bullet 使用 DIR_OFFSETS**：子弹飞行消除 switch
- [x] **`hitTarget()` 分数归属**：根据子弹 owner 分配分数（P1 得 P1 分，P2 得 P2 分）

### ✅ 双人模式
- [x] 主菜单"开始新游戏"→选择存档槽位→**选择模式（单人/双人）**
- [x] P1（PlayerTank）和 P2（PlayerTank2）独立控制
- [x] P2 生成位置自动偏移 P1 右侧 100px（带墙体碰撞检测 `findSafeX()`）
- [x] 双人模式 HUD 同时显示 P1 和 P2 的血量/分数/总得分
- [x] 敌方子弹对 P1 和 P2 独立造成伤害
- [x] 双人模式需要**两名玩家全部阵亡**才结束游戏
- [x] 存档支持双人模式完整状态保存/恢复（坐标/方向/血量/分数/模式标记）
- [x] 读档时 P1/P2 重叠自动偏移 P2（防卡死）
- [x] **主菜单"继续游戏"排在首位**，所有菜单文字居中对齐
- [x] P2 子弹为青色（而非白色），HUD 显示蓝色文字

### ✅ 暂停系统
- [x] **ESC 暂停/继续**：画面完全定格，弹出暂停菜单
- [x] 暂停菜单选项：**继续游戏** / **保存并返回主界面**（保存到 currentSaveSlot）
- [x] UP/DOWN 导航，ENTER 确认（W/S 同样支持）
- [x] **鼠标点击暂停菜单**：点击"ESC菜单"按钮也可暂停/恢复
- [x] **窗口失焦自动暂停**：切换窗口时自动触发暂停
- [x] 暂停时鼠标点击暂停菜单选项直接触发

### ✅ 存档系统
- [x] **3 个存档槽位**，使用 Properties 存储
- [x] 存档内容：关卡、分数、血量、时间戳 + 完整战场状态
- [x] 存档目录 `save/` 自动创建
- [x] **完整战场状态保存/恢复**：记录玩家坐标/方向，所有敌人坐标/方向/血量/速度/存活状态，以及已摧毁的墙壁位置
- [x] **双人模式存档**：额外保存 player2 坐标/方向/血量/分数/模式标记
- [x] **读档日志精简**：仅在真正读档时输出一次
- [x] **主菜单双入口**：显示"开始新游戏"和"继续游戏"两个选项（无存档时只显示"开始新游戏"）
- [x] **开始新游戏选槽位**：显示全部3个槽位（含空槽位），有存档的提示覆盖确认，空槽位直接开始
- [x] **继续游戏选槽位**：只显示有存档的槽位，空槽位不显示，选中直接读档
- [x] **暂停直接保存**：暂停菜单"保存并返回主界面"直接保存到当前会话的 `currentSaveSlot`
- [x] **存档删除**：槽位选择界面 DELETE 键触发删除确认
- [x] **鼠标点击删除按钮**：槽位中"删除"按钮可直接点击触发删除确认
- [x] **`hasAnySaveCache` 性能缓存**：`SaveManager.hasAnySave()` 使用 1 秒 TTL 缓存，避免高频 File 操作

### ✅ 敌方 AI
- [x] 随机方向变化（主要向下），间隔 500~2000ms（使用 `DIR_OFFSETS` 移动）
- [x] 随机射击（每帧 ~3% 概率，出生延迟 1s）
- [x] 撞墙换方向

### ✅ 难度递增
- [x] 敌人数量随关卡增加：`3 + level`，最多 8 个
- [x] 敌人速度：`1 + level/3`，最高 4
- [x] 敌人血量 = 当前关卡数
- [x] 击杀得分：`10 × level`（按子弹 owner 分配）

### ✅ 墙壁系统
- [x] **BRICK**（砖墙）：可被子弹摧毁
- [x] **IRON**（铁墙）：子弹无法穿透，不可摧毁
- [x] **GRASS**（草地）：坦克可穿过，子弹不阻挡
- [x] **RIVER**（河流）：坦克可穿过，子弹不阻挡
- [x] **BASE**（基地）：可被子弹摧毁（无失败判定）

### ✅ 子弹系统
- [x] 子弹移速：**6px/帧**（使用 `DIR_OFFSETS` 飞行）
- [x] 子弹贴图：**12×12 px** + 黄色光晕效果
- [x] P1 子弹：白色 + 黄色光晕
- [x] P2 子弹：**青色 + 黄色光晕**
- [x] 敌方子弹：红色 + 黄色光晕
- [x] **敌方子弹不攻击敌人**（`bulletCollisionWithEnemy()` 分离碰撞：敌方→玩家+墙壁，玩家→敌人）
- [x] 子弹超出边界自动销毁

### ✅ 伤害与血量
- [x] 子弹击中玩家：掉 1 HP（P1/P2 独立）
- [x] 子弹击中敌人：掉 1 HP（血量为 level）
- [x] 坦克碰撞伤害：玩家与敌方碰撞，以血换伤（玩家-1 HP，**敌人直接秒杀**）、互相推开
- [x] 玩家初始 3 条命，血量用实心圆圈显示（红色高亮 + 深灰空位，始终可见）
- [x] 碰撞击杀敌人可得分并触发爆炸

### ✅ HUD 显示（顶部信息栏 55px）
- [x] 左区：P1 血量圆圈 + P1 分数（双人时绿色文字）
- [x] P2 血量圆圈 + P2 分数（双人时蓝色文字）
- [x] 总得分 + 剩余敌人
- [x] 中区：关卡 X（居中）
- [x] 右区："ESC菜单" 圆角边框按钮（可鼠标点击）

### ✅ UI / 视觉效果
- [x] 主菜单使用 `login_background.png` 背景（窗口图标使用 `icon.png`）
- [x] 鼠标点击支持：主菜单/槽位/覆盖确认/删除确认/模式选择/暂停/过关/ESC菜单按钮
- [x] 暂停菜单半透明遮罩 + 蓝色面板 + 底部显示当前存档槽位信息
- [x] 存档槽显示关卡、血量、分数（两列对齐布局）+ 单人/双人标记 + 删除按钮
- [x] 游戏结束 / 过关半透明遮罩覆盖层
- [x] **爆炸特效**：敌人阵亡时 `boom.png` 4 帧播放后自销毁（支持 `loop` 循环模式参数）
- [x] **DELETE 键盘删除**：槽位选择时按 DELETE 键触发删除确认
- [x] **操作提示**：各菜单右上角显示按键操作提示（↑↓选择/ENTER确认/ESC返回/DELETE删除）
- [x] **水平居中规范**：所有菜单文字/标题以 `centerX=400` 为基准，通过 `FontMetrics.stringWidth()` 动态计算
- [x] **垂直居中规范**：选项文字在高亮区域内严格垂直居中（主菜单55px/确认40px/过关50px/存档槽65px）
- [x] **无箭头**：覆盖确认/删除确认/过关/存档槽中仅用高亮+加粗指示选中，无 `►` 箭头
- [x] **过关面板边距平衡**：上下边距 25/25 一致

### ✅ 线程安全与性能
- [x] **`getSnapshot()` 快照绘制**：`ElementManager` 逐个复制 List，避免 `ConcurrentModificationException`
- [x] **Rectangle 缓存**：`ElementObj.getRectangle()` 复用 `rectCache`，减少 GC 压力
- [x] **类反射缓存**：`GameLoad.loadObj()` 只加载一次，`objMap` 缓存 Class 对象
- [x] **`hasAnySaveCache`**：`SaveManager.hasAnySave()` 1 秒 TTL 缓存，避免高频文件 I/O

### ✅ 健壮性
- [x] 生成位置避开墙体（`findSafeX()` 自动偏移，多个位置试探；上下回退保底）
- [x] 第二关卡死 Bug 已修复（x=200 铁墙内敌人自动偏移）
- [x] 所有关卡通用避墙检测
- [x] 存档目录自动创建
- [x] 读档 P1/P2 重叠自动偏移 P2（防卡死）
- [x] 菜单 ESC 安全回退（子菜单→上层菜单→主菜单）

---

## 八、待实现 / 已知问题

### 🔴 Bug 修复记录
- [x] ~~坦克碰撞失效 + 碰撞机制修正~~ 修复于 2026-07-29
  - **问题1**：`Tank.tryMove()` 完全阻止了玩家与敌人的矩形重叠，导致 `pk()` 碰撞检测从未触发。
    - **修复**：允许玩家与敌方坦克移动时重叠，碰撞由 `tankCollision()` 统一处理。
  - **问题2**：`tankCollision()` 仅对敌人做 `decreaseHp(1)`（按关卡比例扣血），高关卡敌人血厚撞不死。
    - **修复**：改为**以血换伤**——碰撞后玩家-1 HP，敌人**直接秒杀**（无视剩余血量），玩家进入 3 秒无敌闪烁。

### 🟡 待优化
- [ ] **PaoPao 爆炸位置微调**：爆炸图在坦克正中心，但 boom.png 尺寸不同时可能偏移

### 🟢 待扩展功能
- [ ] **道具系统**：`image/tool/` 目录下有道具图标素材（01~06.png、boat.png、helmet.png），未加载使用
- [ ] **音效系统**：无任何音效
- [ ] **基地保护**：`BASE` / `break_base` 图片已加载，但未实现基地被摧毁即失败逻辑
- [ ] **PaoPao 循环模式**：`loop` 参数功能已实现，但暂无场景使用循环播放

---

## 九、数据库 / 持久化

存档系统：`save/` 目录存储 Properties 文件（`slot1.pro` / `slot2.pro` / `slot3.pro`）

存档格式：
```properties
#Tank Battle Save - Slot 1
time=2026-07-29 15:30
level=3
score=120
hp=2
player_x=360
player_y=520
player_dir=0
player_mode=1                    # 0=单人, 1=双人
player2_x=460
player2_y=520
player2_dir=0
player2_hp=3
player2_score=10
enemies=640,240,2,1,1,true;340,480,0,1,2,false
destroyed_walls=BRICK,340,40;BRICK,340,60;BASE,380,500
```

`SaveManager.SaveData` 内部类字段：
- `int slot, level, score, playerHp, playerX, playerY, playerDir`
- `String enemiesStr, destroyedWallsStr, saveTime`
- `boolean exists`
- `int playerMode`（单人0/双人1）
- `int player2X, player2Y, player2Dir, player2Hp, player2Score`

---

## 十、配置文件格式参考

### `GameData.pro`
```properties
player1_up=image/tank/play1/player1_up.png
player2_up=image/tank/play2/player2_up.png
bot_up=image/tank/bot/bot_up.png
brick=image/wall/brick.png
boom=image/boom/boom.png
menu_bg=image/login_background.png
# ... 更多图片映射
```

### `obj.pro`
```properties
wall=com.tedu.element.Wall
player1=com.tedu.element.PlayerTank
player2=com.tedu.element.PlayerTank2
bot=com.tedu.element.BotTank
bullet=com.tedu.element.Bullet
```

### 地图文件（`1.map`）
```properties
BRICK=340,40;340,60;340,80;...
IRON=360,160;380,160;...
GRASS=0,200;20,200;...
RIVER=160,80;180,80;...
```

---

## 十一、关键类速查表

| 类 | 包 | 职责 |
|----|----|------|
| `ElementObj` | element | 元素基类（坐标/碰撞/模板方法 `final model()`→`updateImage→move→add`/Rectangle缓存/生命周期 `live`） |
| `Tank` | element | 坦克基类（`DIR_OFFSETS` 统一方向移动射击/`tryMove()`碰撞体积/统一键盘 `pressedKeys+directionKeyCodes+fireKeyCodes`/子弹冷却） |
| `PlayerTank` | element | P1 坦克（WASD+J/空格, MAX_HP=3，`keyClick()` 调用基类 `handleDirectionKey/handleFireKey`，移动射击由基类完成） |
| `PlayerTank2` | element | P2 坦克（方向键+K/小键盘1, MAX_HP=3，同理继承基类 move()/add()） |
| `BotTank` | element | 敌方 AI（`DIR_OFFSETS` 随机移动/撞墙换向/随机射击~3%/出生延迟1s/关卡难度HP和速度） |
| `Bullet` | element | 子弹（`DIR_OFFSETS` 飞行/P1白+P2青+敌红/6px/帧/12x12px/owner分离碰撞） |
| `Wall` | element | 墙壁（BRICK/IRON/GRASS/RIVER/BASE 5种/根据wallType加载不同贴图） |
| `PaoPao` | element | 爆炸特效（boom.png 4帧合图切割/120ms帧间隔/自销毁/支持`loop`循环模式） |
| `GameThread` | controller | 主线程：状态机管理（5种状态）/碰撞检测（子弹/坦克/分离碰撞）/存档/菜单导航/ENTER处理/`getMaxMenuIndex()`动态菜单项数 |
| `GameListener` | controller | 键盘监听（ESC/WASD+UP/DOWN/ENTER/DELETE/方向+射击键转发给玩家对象） |
| `GameMainJPanel` | show | 主面板：快照安全绘制/信息栏HUD（血量圆圈+分数+关卡+剩余敌人+ESC菜单按钮）/菜单绘制（主菜单/槽位/覆盖确认/删除确认/模式选择/暂停/过关）/鼠标点击命中检测 |
| `GameJFrame` | show | 游戏窗体（`pack()`正确客户区尺寸/窗口图标/失焦自动暂停） |
| `GameLoad` | manager | 资源加载（`imgMap`图片缓存/`objMap`类反射缓存只加载一次/地图解析/玩家+避墙 `findSafeX()`/敌人+关卡难度/`clearAll()`重置） |
| `SaveManager` | manager | 存档管理器（3槽位/Properties持久化/完整战场状态(坐标+方向+敌人+摧毁墙壁)/双人模式/`hasAnySaveCache`性能缓存） |
| `ElementManager` | manager | 元素管理器（单例饱汉模式 `synchronized`/`getSnapshot()`快照线程安全/HashMap+ArrayList管理） |

---

## 十二、构建与运行

### 开发环境
- **IDE**: Eclipse（项目自带 `.classpath` / `.project`）
- **JDK**: Java 8+

### 运行方式
```bash
# 编译（项目根目录）
javac -encoding UTF-8 -d bin -sourcepath src src/com/tedu/game/GameStart.java

# 运行
java -cp bin com.tedu.game.GameStart
```

或在 Eclipse 中直接右键 `GameStart.java` → Run As → Java Application。

---
*最后更新: 2026-07-29 (ver 0.8)*
