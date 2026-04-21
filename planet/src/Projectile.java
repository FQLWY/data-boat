import java.awt.*;

public class Projectile {

    // --- 子弹常量 ---
    private static final double SPEED = 10.0;
    private static final int RADIUS = 4; // 子弹稍微增大一点以匹配新的比例
    private static final int DAMAGE = 15;

    // --- 核心属性 ---
    public double x, y;
    public double vx, vy;
    private final Ship owner; // 发射这颗子弹的飞船，用于避免自伤和计分
    private final Color color = Color.YELLOW;

    public Projectile(Ship owner) {
        this.owner = owner;

        // 子弹的初始位置应该在船头前方一点，避免立即与自己碰撞
        double shipTipOffset = 45.0; // 修改：适配新的42.0长度的船体
        this.x = owner.x + Math.cos(owner.angle) * shipTipOffset;
        this.y = owner.y + Math.sin(owner.angle) * shipTipOffset;

        // 子弹的速度 = 飞船自身速度 + 发射方向的速度
        this.vx = owner.vx + Math.cos(owner.angle) * SPEED;
        this.vy = owner.vy + Math.sin(owner.angle) * SPEED;
    }

    /**
     * 每帧更新子弹的位置
     */
    public void update() {
        this.x += this.vx;
        this.y += this.vy;
    }

    /**
     * 渲染子弹
     */
    public void draw(Graphics2D g2d) {
        g2d.setColor(this.color);
        g2d.fillOval((int) (x - RADIUS), (int) (y - RADIUS), RADIUS * 2, RADIUS * 2);
    }

    /**
     * 获取发射该子弹的飞船
     */
    public Ship getOwner() {
        return owner;
    }

    /**
     * 获取子弹的伤害值
     */
    public int getDamage() {
        return DAMAGE;
    }
}