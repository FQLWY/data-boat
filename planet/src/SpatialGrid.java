import java.awt.geom.Point2D;
import java.util.*;

/**
 * 空间分区网格系统，用于优化碰撞检测
 * 将屏幕划分为固定大小的网格单元，只检查相邻单元中的对象
 * 专用于GamePanel.Asteroid对象
 */
public class SpatialGrid {
    private final int cellSize;
    private final int gridWidth, gridHeight;
    private final List<GamePanel.Asteroid>[][] grid;
    private final int screenWidth, screenHeight;

    /**
     * 创建空间网格
     * @param screenWidth 屏幕宽度
     * @param screenHeight 屏幕高度
     * @param cellSize 网格单元大小（像素）
     */
    @SuppressWarnings("unchecked")
    public SpatialGrid(int screenWidth, int screenHeight, int cellSize) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        this.cellSize = cellSize;

        // 计算网格维度
        this.gridWidth = (screenWidth + cellSize - 1) / cellSize;
        this.gridHeight = (screenHeight + cellSize - 1) / cellSize;

        // 初始化网格
        this.grid = new List[gridWidth][gridHeight];
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                grid[x][y] = new ArrayList<>();
            }
        }
    }

    /**
     * 获取对象所在的网格坐标
     */
    private Point2D getGridCoords(double worldX, double worldY) {
        int gridX = (int)(worldX / cellSize);
        int gridY = (int)(worldY / cellSize);
        // 确保在网格范围内
        gridX = Math.max(0, Math.min(gridWidth - 1, gridX));
        gridY = Math.max(0, Math.min(gridHeight - 1, gridY));
        return new Point2D.Double(gridX, gridY);
    }

    /**
     * 添加对象到空间网格
     */
    public void add(GamePanel.Asteroid asteroid) {
        Point2D coords = getGridCoords(asteroid.x, asteroid.y);
        int gridX = (int)coords.getX();
        int gridY = (int)coords.getY();
        grid[gridX][gridY].add(asteroid);
    }

    /**
     * 从空间网格移除对象
     */
    public void remove(GamePanel.Asteroid asteroid) {
        Point2D coords = getGridCoords(asteroid.x, asteroid.y);
        int gridX = (int)coords.getX();
        int gridY = (int)coords.getY();
        grid[gridX][gridY].remove(asteroid);
    }

    /**
     * 更新对象位置（先移除后添加）
     */
    public void update(GamePanel.Asteroid asteroid, double oldX, double oldY) {
        Point2D oldCoords = getGridCoords(oldX, oldY);
        Point2D newCoords = getGridCoords(asteroid.x, asteroid.y);

        int oldGridX = (int)oldCoords.getX();
        int oldGridY = (int)oldCoords.getY();
        int newGridX = (int)newCoords.getX();
        int newGridY = (int)newCoords.getY();

        if (oldGridX != newGridX || oldGridY != newGridY) {
            grid[oldGridX][oldGridY].remove(asteroid);
            grid[newGridX][newGridY].add(asteroid);
        }
    }

    /**
     * 获取可能与给定对象碰撞的附近对象列表
     * 检查对象所在单元格及相邻的8个单元格（3x3区域）
     */
    public List<GamePanel.Asteroid> getNearby(GamePanel.Asteroid asteroid) {
        List<GamePanel.Asteroid> nearby = new ArrayList<>();
        Point2D coords = getGridCoords(asteroid.x, asteroid.y);
        int centerX = (int)coords.getX();
        int centerY = (int)coords.getY();

        // 检查3x3区域
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                int checkX = centerX + dx;
                int checkY = centerY + dy;

                if (checkX >= 0 && checkX < gridWidth && checkY >= 0 && checkY < gridHeight) {
                    nearby.addAll(grid[checkX][checkY]);
                }
            }
        }

        // 移除自身（如果存在）
        nearby.remove(asteroid);

        return nearby;
    }

    /**
     * 获取所有对象（用于调试或渲染）
     */
    public List<GamePanel.Asteroid> getAllObjects() {
        List<GamePanel.Asteroid> all = new ArrayList<>();
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                all.addAll(grid[x][y]);
            }
        }
        return all;
    }

    /**
     * 清空网格
     */
    public void clear() {
        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                grid[x][y].clear();
            }
        }
    }

    /**
     * 获取网格统计信息（用于调试）
     */
    public String getStats() {
        int totalObjects = 0;
        int maxPerCell = 0;
        int nonEmptyCells = 0;

        for (int x = 0; x < gridWidth; x++) {
            for (int y = 0; y < gridHeight; y++) {
                int count = grid[x][y].size();
                totalObjects += count;
                if (count > 0) {
                    nonEmptyCells++;
                    if (count > maxPerCell) {
                        maxPerCell = count;
                    }
                }
            }
        }

        return String.format("网格: %dx%d, 对象: %d, 非空单元: %d, 最大密度: %d",
                gridWidth, gridHeight, totalObjects, nonEmptyCells, maxPerCell);
    }
}