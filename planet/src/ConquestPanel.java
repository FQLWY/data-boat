import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.List;

public class ConquestPanel extends JPanel implements ActionListener, KeyListener {

    // --- 常量 ---
    private static final int SCREEN_WIDTH = 800;
    private static final int SCREEN_HEIGHT = 600;
    private static final int TIMER_DELAY_MS = 20;
    private static final double SHIP_HIT_RADIUS = 22.0;

    // --- 游戏状态管理 ---
    private enum GameState { PLAYING, GAME_OVER }
    private GameState gameState;
    private boolean isPvE = false; // 标记当前是否为 PVE 模式
    private String winnerMessage = "";
    private final GameFrame gameFrame;
    private final Timer timer;

    // --- 游戏对象 ---
    private Ship player1;
    private Ship player2; // 在 PVE 模式下，这个是 AI
    private final List<Projectile> projectiles = new ArrayList<>();

    // --- 输入处理 ---
    private final Set<Integer> pressedKeys = new HashSet<>();

    public ConquestPanel(GameFrame frame) {
        this.gameFrame = frame;
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        // 默认初始化，防止空指针，实际游戏会调用 initializeGame(mode)
        player1 = new Ship(100, 100, 0, 1, Color.RED);
        player2 = new Ship(700, 500, 0, 2, Color.BLUE);

        timer = new Timer(TIMER_DELAY_MS, this);
        timer.start();
    }

    public void initializeGame(String mode) {
        this.gameState = GameState.PLAYING;
        this.isPvE = "PVE".equals(mode); // 设置模式标志
        this.winnerMessage = "";
        this.pressedKeys.clear();
        this.projectiles.clear();

        // 创建飞船
        player1 = new Ship(100, 100, Math.PI / 4, 1, new Color(200, 30, 30));

        // 如果是 PVE，AI 的颜色稍微不同（紫色），否则是 PVP 的蓝色
        Color p2Color = isPvE ? new Color(150, 50, 255) : new Color(30, 100, 200);
        player2 = new Ship(SCREEN_WIDTH - 100, SCREEN_HEIGHT - 100, -3 * Math.PI / 4, 2, p2Color);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameState == GameState.PLAYING) {
            handleInput(); // 处理玩家输入
            if (isPvE) {
                updateAI(); // 处理 AI 逻辑
            }
            updateGameObjects();
            checkCollisions();
            checkWinConditions();
        }
        repaint();
    }

    private void updateAI() {
        if (!player2.isAlive() || !player1.isAlive()) return;

        // 1. 计算与玩家的角度和距离
        double dx = player1.x - player2.x;
        double dy = player1.y - player2.y;
        double distance = Math.hypot(dx, dy);
        double targetAngle = Math.atan2(dy, dx);

        // 2. 角度差计算 (处理 -PI 到 PI 的循环)
        double angleDiff = targetAngle - player2.angle;
        while (angleDiff <= -Math.PI) angleDiff += 2 * Math.PI;
        while (angleDiff > Math.PI) angleDiff -= 2 * Math.PI;

        // 3. 转向逻辑
        if (angleDiff > 0.05) {
            player2.rotateRight();
        } else if (angleDiff < -0.05) {
            player2.rotateLeft();
        }

        // 4. 移动逻辑
        // 如果距离太远就加速追，太近就减速（利用阻力自然减速）
        if (distance > 250) {
            player2.applyThrust();
        }

        // 5. 攻击逻辑
        // 如果瞄准了且在射程内(屏幕范围内)，则开火
        if (Math.abs(angleDiff) < 0.15 && distance < 600) {
            player2.fire(projectiles);
        }

        // 6. 防御逻辑 (护盾)
        // 检测是否有玩家的子弹正在靠近
        for (Projectile p : projectiles) {
            if (p.getOwner() == player1) { // 只有玩家的子弹才需要防
                double distToBullet = Math.hypot(p.x - player2.x, p.y - player2.y);
                // 如果子弹很近 (150像素内) 且 护盾可以使用
                if (distToBullet < 150) {
                    player2.activateShield();
                    break; // 只需要检测到一个威胁就开盾
                }
            }
        }
    }

    private void handleInput() {
        // --- 玩家 1 控制 (始终有效) ---
        if (pressedKeys.contains(KeyEvent.VK_LEFT)) player1.rotateLeft();
        if (pressedKeys.contains(KeyEvent.VK_RIGHT)) player1.rotateRight();
        if (pressedKeys.contains(KeyEvent.VK_UP)) player1.applyThrust();
        if (pressedKeys.contains(KeyEvent.VK_N)) player1.activateShield();
        if (pressedKeys.contains(KeyEvent.VK_M)) player1.fire(projectiles);

        // --- 玩家 2 控制 (仅在 PVP 模式有效) ---
        if (!isPvE) {
            if (pressedKeys.contains(KeyEvent.VK_A)) player2.rotateLeft();
            if (pressedKeys.contains(KeyEvent.VK_D)) player2.rotateRight();
            if (pressedKeys.contains(KeyEvent.VK_W)) player2.applyThrust();
            if (pressedKeys.contains(KeyEvent.VK_Q)) player2.activateShield();
            if (pressedKeys.contains(KeyEvent.VK_F)) player2.fire(projectiles);
        }
    }

    private void updateGameObjects() {
        player1.update(SCREEN_WIDTH, SCREEN_HEIGHT);
        player2.update(SCREEN_WIDTH, SCREEN_HEIGHT);

        projectiles.removeIf(p -> p.x < 0 || p.x > SCREEN_WIDTH || p.y < 0 || p.y > SCREEN_HEIGHT);
        for (Projectile p : projectiles) {
            p.update();
        }
    }

    private void checkCollisions() {
        for (Iterator<Projectile> it = projectiles.iterator(); it.hasNext();) {
            Projectile p = it.next();
            boolean hit = false;

            if (p.getOwner() != player1 && checkHit(p, player1)) {
                double knockbackFactor = 0.1;
                player1.takeDamage(p.getDamage(), p.vx * knockbackFactor, p.vy * knockbackFactor);
                hit = true;
            }

            if (p.getOwner() != player2 && checkHit(p, player2)) {
                double knockbackFactor = 0.1;
                player2.takeDamage(p.getDamage(), p.vx * knockbackFactor, p.vy * knockbackFactor);
                hit = true;
            }

            if (hit) {
                it.remove();
            }
        }
    }

    private boolean checkHit(Projectile p, Ship s) {
        if (!s.isAlive()) return false;
        return Math.hypot(p.x - s.x, p.y - s.y) < SHIP_HIT_RADIUS;
    }

    private void checkWinConditions() {
        if (!player1.isAlive() || !player2.isAlive()) {
            gameState = GameState.GAME_OVER;
            timer.stop();

            if (isPvE) {
                winnerMessage = player1.isAlive() ? "胜利！AI 已被击败" : "失败！你被 AI 击毁了";
            } else {
                winnerMessage = !player1.isAlive() ? "玩家 2 获胜!" : "玩家 1 获胜!";
            }

            String[] options = {"再玩一局", "返回菜单"};
            int choice = JOptionPane.showOptionDialog(
                    this.gameFrame,
                    winnerMessage,
                    isPvE ? "战斗结束" : "游戏结束",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[0]
            );

            if (choice == 0) {
                initializeGame(isPvE ? "PVE" : "PVP"); // 重启时保持当前模式
                timer.start();
                this.requestFocusInWindow();
            } else {
                gameFrame.showMenu();
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (Projectile p : projectiles) p.draw(g2d);

        if (player1.isAlive()) player1.draw(g2d);
        if (player2.isAlive()) player2.draw(g2d);

        drawHUD(g2d);

        if (gameState == GameState.GAME_OVER) {
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Microsoft YaHei", Font.BOLD, 40)); // 字体稍微调小以适应较长的文字
            FontMetrics fm = g2d.getFontMetrics();
            int msgWidth = fm.stringWidth(winnerMessage);
            g2d.drawString(winnerMessage, (SCREEN_WIDTH - msgWidth) / 2, SCREEN_HEIGHT / 2);
        }
    }

    private void drawHUD(Graphics2D g2d) {
        // P1 HUD
        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
        g2d.drawString("玩家 1", 20, 30);
        g2d.setColor(Color.DARK_GRAY);
        g2d.fillRect(20, 40, 150, 10);
        g2d.setColor(Color.RED);
        double p1HealthRatio = (double) player1.health / player1.maxHealth;
        g2d.fillRect(20, 40, (int) (150 * p1HealthRatio), 10);

        // P2/AI HUD
        g2d.setColor(Color.WHITE);
        String p2Name = isPvE ? "AI 敌机" : "玩家 2";
        g2d.drawString(p2Name, SCREEN_WIDTH - 70 - (isPvE ? 10 : 0), 30);
        g2d.setColor(Color.DARK_GRAY);
        g2d.fillRect(SCREEN_WIDTH - 170, 40, 150, 10);

        // PVE模式下 AI 血条用紫色，PVP用蓝色
        g2d.setColor(isPvE ? new Color(150, 50, 255) : Color.BLUE);
        double p2HealthRatio = (double) player2.health / player2.maxHealth;
        g2d.fillRect(SCREEN_WIDTH - 170, 40, (int) (150 * p2HealthRatio), 10);
    }

    @Override
    public void keyPressed(KeyEvent e) { pressedKeys.add(e.getKeyCode()); }
    @Override
    public void keyReleased(KeyEvent e) { pressedKeys.remove(e.getKeyCode()); }
    @Override
    public void keyTyped(KeyEvent e) {}
}