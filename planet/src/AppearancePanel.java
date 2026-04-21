import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

public class AppearancePanel extends JPanel {
    private GameFrame gameFrame;

    // 用于显示当前颜色的面板
    private JPanel currentShipColorPanel;
    private JPanel currentFlameColorPanel;

    // 预设颜色
    private final Color[] shipColors = {new Color(200, 30, 30), Color.BLUE, Color.GREEN, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.WHITE};
    private final String[] shipColorNames = {"默认红", "蓝色", "绿色", "黄色", "青色", "品红", "白色"};

    private final Color[] flameColors = {new Color(255, 200, 50), new Color(80, 150, 255), new Color(255, 80, 80), new Color(120, 255, 120)};
    private final String[] flameColorNames = {"默认橙", "蓝色", "红色", "绿色"};


    public AppearancePanel(GameFrame frame) {
        this.gameFrame = frame;
        setLayout(new BorderLayout(20, 20));
        setBackground(Color.BLACK);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // 标题
        JLabel title = new JLabel("外观设置", SwingConstants.CENTER);
        title.setFont(new Font("Microsoft YaHei", Font.BOLD, 36));
        title.setForeground(Color.WHITE);
        add(title, BorderLayout.NORTH);

        // 颜色选择区域
        JPanel selectionPanel = new JPanel(new GridLayout(0, 1, 20, 20)); // 垂直布局
        selectionPanel.setOpaque(false);

        // -- 飞船颜色 --
        selectionPanel.add(createColorSelectionRow("飞船机身颜色:", shipColors, shipColorNames, this::onShipColorSelect));
        currentShipColorPanel = new JPanel();
        selectionPanel.add(createCurrentColorPanel("当前机身颜色:", currentShipColorPanel));


        // -- 尾焰颜色 --
        selectionPanel.add(createColorSelectionRow("飞船尾焰颜色:", flameColors, flameColorNames, this::onFlameColorSelect));
        currentFlameColorPanel = new JPanel();
        selectionPanel.add(createCurrentColorPanel("当前尾焰颜色:", currentFlameColorPanel));

        add(selectionPanel, BorderLayout.CENTER);


        // 返回按钮
        JButton backButton = new JButton("返回菜单");
        backButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 18));
        backButton.addActionListener(e -> gameFrame.showMenu());
        add(backButton, BorderLayout.SOUTH);
    }

    // 创建一行颜色选择按钮
    private JPanel createColorSelectionRow(String labelText, Color[] colors, String[] names, java.util.function.Consumer<Color> colorConsumer) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        label.setForeground(Color.WHITE);
        panel.add(label);

        for (int i = 0; i < colors.length; i++) {
            Color color = colors[i];
            JButton button = new JButton(names[i]);
            button.setBackground(color);
            if (isColorDark(color)) {
                button.setForeground(Color.WHITE);
            }
            button.addActionListener(e -> colorConsumer.accept(color));
            panel.add(button);
        }
        return panel;
    }

    // 创建显示当前颜色的面板
    private JPanel createCurrentColorPanel(String labelText, JPanel colorDisplayPanel) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Microsoft YaHei", Font.PLAIN, 16));
        label.setForeground(Color.WHITE);
        panel.add(label);
        colorDisplayPanel.setPreferredSize(new Dimension(50, 25));
        colorDisplayPanel.setBorder(BorderFactory.createLineBorder(Color.WHITE));
        panel.add(colorDisplayPanel);
        return panel;
    }

    // 更新显示面板的颜色
    public void updateCurrentColors() {
        currentShipColorPanel.setBackground(gameFrame.getShipColor());
        currentFlameColorPanel.setBackground(gameFrame.getFlameColor());
    }

    private void onShipColorSelect(Color color) {
        gameFrame.setShipColor(color);
        updateCurrentColors();
    }

    private void onFlameColorSelect(Color color) {
        gameFrame.setFlameColor(color);
        updateCurrentColors();
    }

    // 判断颜色深浅，以便设置合适的文字颜色
    private boolean isColorDark(Color color) {
        double darkness = 1 - (0.299 * color.getRed() + 0.587 * color.getGreen() + 0.114 * color.getBlue()) / 255;
        return darkness >= 0.5;
    }
}