import java.awt.*;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * 代表一个飞船对象，包含了所有状态和行为，如移动、护盾、开火和受创。
 * 可用于玩家或AI。
 */
public class Ship {

    // --- 物理常量 (与原版游戏手感保持一致) ---
    private static final double THRUST_POWER = 0.6;
    private static final double ANGULAR_SPEED = 0.08;
    private static final double DAMPING = 0.992;
    private static final double MAX_SPEED = 5.0;

    // --- 武器与技能常量 ---
    private static final long FIRE_COOLDOWN_MS = 200; // 电磁炮冷却
    private static final long SHIELD_COOLDOWN_MS = 6000; // 护盾冷却
    private static final long SHIELD_DURATION_MS = 3000; // 护盾持续时间

    // --- 飞船几何常量 (尺寸已扩大) ---
    private static final double SHIP_LENGTH = 14.0 * 3.0; // 长度扩大3倍 (42.0)
    private static final double SHIP_WIDTH = 12.0 * 3.0;  // 宽度扩大3倍 (36.0)
    private static final int SHIELD_RADIUS_PIX = 60;    // 护盾半径适配新尺寸

    // --- 核心属性 ---
    public double x, y;         // 坐标
    public double vx, vy;       // 速度
    public double angle;        // 角度 (弧度)
    public int health;          // 当前生命值
    public final int maxHealth = 100; // 最大生命值

    // --- 状态变量 ---
    public boolean shieldActive = false;
    private long shieldActivatedAt = 0L;
    private long lastShieldUsed = 0L;
    private long lastFired = 0L;

    // --- 标识与外观 ---
    private final int playerID; // 1 for P1, 2 for P2, 0 for AI
    private final Color shipColor;
    private final Color cockpitColor = new Color(255, 220, 60);

    /**
     * Ship 类的构造函数
     * @param startX 初始X坐标
     * @param startY 初始Y坐标
     * @param startAngle 初始角度 (弧度)
     * @param playerID 玩家ID (1, 2, 或 0 代表 AI)
     * @param color 飞船颜色
     */
    public Ship(double startX, double startY, double startAngle, int playerID, Color color) {
        this.x = startX;
        this.y = startY;
        this.angle = startAngle;
        this.playerID = playerID;
        this.shipColor = color;
        this.health = maxHealth;
        // 确保护盾初始可用
        this.lastShieldUsed = System.currentTimeMillis() - SHIELD_COOLDOWN_MS;
    }

    /**
     * 每帧更新飞船的状态 (在主游戏循环中调用)
     * @param screenWidth 屏幕宽度，用于边界检测
     * @param screenHeight 屏幕高度，用于边界检测
     */
    public void update(int screenWidth, int screenHeight) {
        // 更新护盾状态
        if (shieldActive && System.currentTimeMillis() - shieldActivatedAt > SHIELD_DURATION_MS) {
            shieldActive = false;
        }

        // 更新位置
        this.x += this.vx;
        this.y += this.vy;

        // 限制最大速度
        double speed = Math.hypot(vx, vy);
        if (speed > MAX_SPEED) {
            vx = (vx / speed) * MAX_SPEED;
            vy = (vy / speed) * MAX_SPEED;
        }

        // 速度衰减 (模拟太空阻力)
        this.vx *= DAMPING;
        this.vy *= DAMPING;

        // 边界检测 (防止飞出屏幕)
        if (this.x < 0) { this.x = 0; this.vx = 0; }
        if (this.x > screenWidth) { this.x = screenWidth; this.vx = 0; }
        if (this.y < 0) { this.y = 0; this.vy = 0; }
        if (this.y > screenHeight) { this.y = screenHeight; this.vy = 0; }
    }

    /**
     * 渲染飞船和护盾
     * @param g2d 图形上下文
     */
    public void draw(Graphics2D g2d) {
        // 绘制护盾 (如果激活)
        if (shieldActive) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
            g2d.setColor(new Color(120, 170, 255));
            g2d.fillOval((int)(x - SHIELD_RADIUS_PIX), (int)(y - SHIELD_RADIUS_PIX), SHIELD_RADIUS_PIX * 2, SHIELD_RADIUS_PIX * 2);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }

        // 计算飞船的三个顶点坐标
        double tipX = x + Math.cos(angle) * SHIP_LENGTH;
        double tipY = y + Math.sin(angle) * SHIP_LENGTH;
        double rearCenterX = x - Math.cos(angle) * (SHIP_LENGTH * 0.6);
        double rearCenterY = y - Math.sin(angle) * (SHIP_LENGTH * 0.6);
        double perpX = -Math.sin(angle);
        double perpY = Math.cos(angle);
        double leftX = rearCenterX + perpX * (SHIP_WIDTH * 0.5);
        double leftY = rearCenterY + perpY * (SHIP_WIDTH * 0.5);
        double rightX = rearCenterX - perpX * (SHIP_WIDTH * 0.5);
        double rightY = rearCenterY - perpY * (SHIP_WIDTH * 0.5);

        // 使用 Path2D 绘制多边形
        Path2D.Double shipBody = new Path2D.Double();
        shipBody.moveTo(tipX, tipY);
        shipBody.lineTo(leftX, leftY);
        shipBody.lineTo(rightX, rightY);
        shipBody.closePath();

        g2d.setColor(this.shipColor);
        g2d.fill(shipBody);
        g2d.setColor(Color.BLACK);
        g2d.draw(shipBody);

        // 绘制驾驶舱
        double headRearX = x + Math.cos(angle) * (SHIP_LENGTH * 0.2);
        double headRearY = y + Math.sin(angle) * (SHIP_LENGTH * 0.2);
        double headLeftX = headRearX + perpX * (SHIP_WIDTH * 0.25);
        double headLeftY = headRearY + perpY * (SHIP_WIDTH * 0.25);
        double headRightX = headRearX - perpX * (SHIP_WIDTH * 0.25);
        double headRightY = headRearY - perpY * (SHIP_WIDTH * 0.25);

        Path2D.Double cockpit = new Path2D.Double();
        cockpit.moveTo(tipX, tipY);
        cockpit.lineTo(headLeftX, headLeftY);
        cockpit.lineTo(headRightX, headRightY);
        cockpit.closePath();

        g2d.setColor(this.cockpitColor);
        g2d.fill(cockpit);
    }

    // --- 行为方法 ---
    public void applyThrust() {
        this.vx += Math.cos(this.angle) * THRUST_POWER;
        this.vy += Math.sin(this.angle) * THRUST_POWER;
    }

    public void rotateLeft() {
        this.angle -= ANGULAR_SPEED;
    }

    public void rotateRight() {
        this.angle += ANGULAR_SPEED;
    }

    public void activateShield() {
        long now = System.currentTimeMillis();
        if (!shieldActive && now - lastShieldUsed > SHIELD_COOLDOWN_MS) {
            shieldActive = true;
            shieldActivatedAt = now;
            lastShieldUsed = now;
        }
    }

    public void fire(List<Projectile> projectiles) {
        long now = System.currentTimeMillis();
        if (now - lastFired > FIRE_COOLDOWN_MS) {
            projectiles.add(new Projectile(this));
            lastFired = now;
        }
    }

    public void takeDamage(int damage, double knockbackVx, double knockbackVy) {
        if (shieldActive) {
            return; // 护盾激活时免疫伤害
        }
        this.health -= damage;
        if (this.health < 0) {
            this.health = 0;
        }
        // 应用击退效果
        this.vx += knockbackVx;
        this.vy += knockbackVy;
    }

    // --- Getter 方法 ---
    public boolean isAlive() {
        return this.health > 0;
    }

    public int getPlayerID() {
        return playerID;
    }
}