import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class LeaderboardManager {
    private static final String APP_DIR_NAME = ".gravitygame";
    private static final String FILE_NAME = "leaderboard.dat";
    private static final int MAX_SCORES_PER_CATEGORY = 3; // 恢复常量定义，避免魔法数
    private static final Path DATA_FILE_PATH;

    static {
        String homeDir = System.getProperty("user.home");
        DATA_FILE_PATH = Paths.get(homeDir, APP_DIR_NAME, FILE_NAME);
        try {
            Files.createDirectories(DATA_FILE_PATH.getParent());
        } catch (IOException e) {
            System.err.println("无法创建排行榜数据目录！");
            e.printStackTrace();
        }
    }

    private Map<String, List<Score>> scores;

    public LeaderboardManager() {
        loadScores();
    }

    @SuppressWarnings("unchecked")
    private void loadScores() {
        if (!Files.exists(DATA_FILE_PATH)) {
            System.out.println("排行榜文件不存在，将创建新的。");
            initializeEmptyScores();
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(Files.newInputStream(DATA_FILE_PATH))) {
            scores = (Map<String, List<Score>>) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("加载排行榜数据时出错，将重置分数。可能是文件已损坏。");
            e.printStackTrace();
            initializeEmptyScores();
        }
    }

    private void saveScores() {
        try (ObjectOutputStream oos = new ObjectOutputStream(Files.newOutputStream(DATA_FILE_PATH))) {
            oos.writeObject(scores);
        } catch (IOException e) {
            System.err.println("保存排行榜数据时出错。");
            e.printStackTrace();
        }
    }

    private void initializeEmptyScores() {
        scores = new HashMap<>();
        scores.put("Level 1", new ArrayList<>());
        scores.put("Level 2", new ArrayList<>());
        scores.put("Level 3", new ArrayList<>());
        scores.put("Level 4", new ArrayList<>());
        scores.put("Total", new ArrayList<>());
    }

    public void resetLeaderboard() {
        initializeEmptyScores();
        saveScores();
    }

    public List<Score> getScores(String category) {
        return new ArrayList<>(scores.getOrDefault(category, new ArrayList<>()));
    }

    public boolean isHighScore(String category, long time) {
        List<Score> categoryScores = scores.getOrDefault(category, new ArrayList<>());
        if (categoryScores.size() < MAX_SCORES_PER_CATEGORY) {
            return true;
        }
        return time < categoryScores.get(categoryScores.size() - 1).getTime();
    }

    public void addScore(String category, String name, long time) {
        List<Score> categoryScores = scores.getOrDefault(category, new ArrayList<>());
        categoryScores.add(new Score(name, time));
        Collections.sort(categoryScores);

        if (categoryScores.size() > MAX_SCORES_PER_CATEGORY) {
            // ▼▼▼▼▼ 这是关键的修复点 ▼▼▼▼▼
            // 将不支持序列化的 subList 视图，转换为一个全新的、支持序列化的 ArrayList
            List<Score> topScores = new ArrayList<>(categoryScores.subList(0, MAX_SCORES_PER_CATEGORY));
            scores.put(category, topScores);
            // ▲▲▲▲▲ 修复结束 ▲▲▲▲▲
        } else {
            scores.put(category, categoryScores);
        }

        saveScores();
    }
}