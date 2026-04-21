import javax.swing.*;
import java.awt.*;

public class GameFrame extends JFrame {
    private CardLayout cardLayout;
    private JPanel mainPanel;
    private MainMenuPanel mainMenuPanel;
    private GamePanel gamePanel;
    private AppearancePanel appearancePanel;
    private ConquestPanel conquestPanel; // 新增：征战模式的面板

    // 存储飞船和尾焰的颜色，提供默认值
    private Color shipColor = new Color(200, 30, 30);
    private Color flameColor = new Color(255, 200, 50);

    // 新增：排行榜管理器
    private LeaderboardManager leaderboardManager;
    private long gameStartTime;

    public GameFrame() {
        super("Gravity Game");

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        leaderboardManager = new LeaderboardManager();

        // 创建各个面板的实例
        gamePanel = new GamePanel(this, leaderboardManager);
        mainMenuPanel = new MainMenuPanel(this, leaderboardManager);
        appearancePanel = new AppearancePanel(this);
        conquestPanel = new ConquestPanel(this); // 新增：初始化征战面板

        // 将面板添加到CardLayout中
        mainPanel.add(mainMenuPanel, "MENU");
        mainPanel.add(gamePanel, "GAME");
        mainPanel.add(appearancePanel, "APPEARANCE");
        mainPanel.add(conquestPanel, "CONQUEST"); // 新增：将征战面板添加到布局中

        this.add(mainPanel);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.pack(); // 使用pack()来根据内容自动调整大小
        this.setLocationRelativeTo(null);
        this.setResizable(false);
        this.setVisible(true);

        showMenu(); // 初始显示主菜单
    }

    // 公共方法，用于切换面板
    public void showMenu() {
        cardLayout.show(mainPanel, "MENU");
        mainMenuPanel.updateLeaderboardDisplay();
        mainMenuPanel.requestFocusInWindow();
    }

    public void showAppearance() {
        cardLayout.show(mainPanel, "APPEARANCE");
        appearancePanel.updateCurrentColors();
        appearancePanel.requestFocusInWindow();
    }

    // 启动“逃生模式”的方法 (原startGame)
    public void startEscapeGame() {
        gameStartTime = System.currentTimeMillis();
        gamePanel.setShipAndFlameColors(shipColor, flameColor);
        gamePanel.startGame();
        cardLayout.show(mainPanel, "GAME");
        gamePanel.requestFocusInWindow();
    }


    public void startConquestGame(String mode) {
        // 每次开始都重新初始化游戏，传入模式参数
        conquestPanel.initializeGame(mode);
        cardLayout.show(mainPanel, "CONQUEST");
        conquestPanel.requestFocusInWindow();
    }

    // Getter 和 Setter 用于颜色
    public Color getShipColor() { return shipColor; }
    public void setShipColor(Color shipColor) { this.shipColor = shipColor; }
    public Color getFlameColor() { return flameColor; }
    public void setFlameColor(Color flameColor) { this.flameColor = flameColor; }

    public long getGameStartTime() {
        return gameStartTime;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameFrame::new);
    }
}