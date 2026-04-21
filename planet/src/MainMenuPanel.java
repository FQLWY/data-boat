import javax.swing.*;
import java.awt.*;
import java.util.List;

public class MainMenuPanel extends JPanel {
    private GameFrame gameFrame;
    private LeaderboardManager leaderboardManager;
    private JPanel leaderboardDisplayPanel;

    public MainMenuPanel(GameFrame frame, LeaderboardManager lm) {
        this.gameFrame = frame;
        this.leaderboardManager = lm;
        setLayout(new GridBagLayout());
        setBackground(Color.BLACK);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridwidth = GridBagConstraints.REMAINDER;
        gbc.insets = new Insets(5, 0, 5, 0);
        gbc.anchor = GridBagConstraints.CENTER;

        // 标题
        JLabel title = new JLabel("飞船逃生", SwingConstants.CENTER);
        title.setFont(new Font("幼圆", Font.BOLD, 48));
        title.setForeground(Color.WHITE);
        gbc.insets = new Insets(10, 0, 20, 0);
        add(title, gbc);

        // 上方空白占位
        gbc.weighty = 0.5;
        add(Box.createGlue(), gbc);
        gbc.weighty = 0;

        // 创建按钮
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(10, 0, 10, 0);
        JButton startButton = createMenuButton("开始游戏");
        JButton appearanceButton = createMenuButton("外观设置");
        JButton exitButton = createMenuButton("退出游戏");
        JButton resetButton = createMenuButton("重置排行榜");

        add(startButton, gbc);
        add(appearanceButton, gbc);
        add(exitButton, gbc);
        add(resetButton, gbc);

        // --- 修改点：开始游戏按钮的事件监听 ---
        startButton.addActionListener(e -> {
            // 第一个对话框：选择主模式
            String[] modeOptions = {"逃生模式", "征战模式"};
            int modeChoice = JOptionPane.showOptionDialog(
                    gameFrame,
                    "请选择游戏模式",
                    "模式选择",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    modeOptions,
                    modeOptions[0]
            );

            if (modeChoice == 0) { // 玩家选择 "逃生模式"
                gameFrame.startEscapeGame();
            } else if (modeChoice == 1) { // 玩家选择 "征战模式"
                // 第二个对话框：选择征战子模式
                String[] conquestOptions = {"人机对战 (PVE)", "双人对战 (PVP)"};
                int conquestChoice = JOptionPane.showOptionDialog(
                        gameFrame,
                        "请选择征战模式",
                        "征战模式",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.INFORMATION_MESSAGE,
                        null,
                        conquestOptions,
                        conquestOptions[1]
                );

                if (conquestChoice == 0) { // PVE
                    // 修改处：不再显示弹窗，而是直接启动 PVE 模式
                    gameFrame.startConquestGame("PVE");
                } else if (conquestChoice == 1) { // PVP
                    gameFrame.startConquestGame("PVP");
                }
            }
            // 如果用户关闭对话框 (modeChoice == JOptionPane.CLOSED_OPTION)，则不执行任何操作
        });

        appearanceButton.addActionListener(e -> gameFrame.showAppearance());
        exitButton.addActionListener(e -> System.exit(0));
        resetButton.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(
                    gameFrame,
                    "您确定要重置所有排行榜数据吗？此操作无法撤销。",
                    "确认重置",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (choice == JOptionPane.YES_OPTION) {
                leaderboardManager.resetLeaderboard();
                updateLeaderboardDisplay();
            }
        });

        // --- 其余部分与之前相同 ---

        // 分隔符
        gbc.insets = new Insets(20, 0, 10, 0);
        add(new JSeparator(SwingConstants.HORIZONTAL), gbc);

        // 排行榜显示面板
        leaderboardDisplayPanel = new JPanel();
        leaderboardDisplayPanel.setOpaque(false);
        leaderboardDisplayPanel.setLayout(new GridLayout(1, 0, 15, 15));
        gbc.insets = new Insets(10, 0, 10, 0);
        add(leaderboardDisplayPanel, gbc);

        // 下方空白占位
        gbc.weighty = 0.5;
        add(Box.createGlue(), gbc);
        gbc.weighty = 0;

        updateLeaderboardDisplay();
    }

    public void updateLeaderboardDisplay() {
        leaderboardDisplayPanel.removeAll();
        String[] categories = {"Level 1", "Level 2", "Level 3", "Level 4", "Total"};
        for (String category : categories) {
            leaderboardDisplayPanel.add(createLeaderboardCategoryPanel(category));
        }
        leaderboardDisplayPanel.revalidate();
        leaderboardDisplayPanel.repaint();
    }

    private JPanel createLeaderboardCategoryPanel(String category) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel titleLabel = new JLabel(category);
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        titleLabel.setForeground(Color.CYAN);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(titleLabel);
        panel.add(Box.createVerticalStrut(10));

        List<Score> scores = leaderboardManager.getScores(category);

        for (int i = 0; i < 3; i++) {
            JPanel scorePanel = new JPanel(new BorderLayout());
            scorePanel.setOpaque(false);
            scorePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

            JLabel nameLabel;
            JLabel timeLabel;

            if (i < scores.size()) {
                Score score = scores.get(i);
                nameLabel = new JLabel(String.format("%d. %s", i + 1, score.getName()));
                timeLabel = new JLabel(Score.formatTime(score.getTime()));
            } else {
                nameLabel = new JLabel((i + 1) + ". ---");
                timeLabel = new JLabel("");
            }

            nameLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
            nameLabel.setForeground(Color.WHITE);
            timeLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
            timeLabel.setForeground(Color.WHITE);

            scorePanel.add(nameLabel, BorderLayout.WEST);
            scorePanel.add(timeLabel, BorderLayout.EAST);
            panel.add(scorePanel);
        }
        return panel;
    }

    private JButton createMenuButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(30, 30, 30));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 30, 10, 30));
        return button;
    }
}