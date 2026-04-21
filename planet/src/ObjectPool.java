import java.util.Queue;
import java.util.LinkedList;
import java.util.function.Supplier;
import java.util.function.Consumer;

/**
 * 通用对象池，用于减少对象创建和垃圾回收压力
 * 特别适用于频繁创建和销毁的游戏对象，如粒子、流星等
 */
public class ObjectPool<T> {
    private final Queue<T> pool;
    private final Supplier<T> creator;
    private final Consumer<T> resetter;
    private final int maxSize;
    private int createdCount;

    /**
     * 创建对象池
     * @param creator 对象创建函数
     * @param resetter 对象重置函数（释放回池前调用）
     * @param initialSize 初始池大小
     * @param maxSize 最大池大小（0表示无限制）
     */
    public ObjectPool(Supplier<T> creator, Consumer<T> resetter, int initialSize, int maxSize) {
        this.creator = creator;
        this.resetter = resetter;
        this.maxSize = maxSize;
        this.pool = new LinkedList<>();
        this.createdCount = 0;

        // 预创建初始对象
        for (int i = 0; i < initialSize; i++) {
            pool.add(creator.get());
            createdCount++;
        }
    }

    /**
     * 简化构造函数，使用默认参数
     */
    public ObjectPool(Supplier<T> creator, Consumer<T> resetter) {
        this(creator, resetter, 10, 50);
    }

    /**
     * 从对象池获取一个对象
     * 如果池为空且未达到最大大小，则创建新对象
     * 否则等待直到有对象可用（实际上创建新对象，因为游戏不能等待）
     */
    public T acquire() {
        if (!pool.isEmpty()) {
            return pool.poll();
        }

        // 池为空，检查是否可以创建新对象
        if (maxSize == 0 || createdCount < maxSize) {
            createdCount++;
            return creator.get();
        }

        // 达到最大大小，返回null（调用者需要处理）
        return null;
    }

    /**
     * 将对象释放回对象池
     * 先调用resetter重置对象状态，然后放回池中
     */
    public void release(T obj) {
        if (obj == null) {
            return;
        }

        // 重置对象状态
        if (resetter != null) {
            resetter.accept(obj);
        }

        // 放回池中
        pool.add(obj);
    }

    /**
     * 获取池中可用对象数量
     */
    public int getAvailableCount() {
        return pool.size();
    }

    /**
     * 获取已创建对象总数
     */
    public int getCreatedCount() {
        return createdCount;
    }

    /**
     * 清空对象池
     */
    public void clear() {
        pool.clear();
        createdCount = 0;
    }

    /**
     * 扩展池大小，预创建更多对象
     */
    public void expand(int additionalSize) {
        int targetSize = Math.min(
            maxSize == 0 ? Integer.MAX_VALUE : maxSize,
            createdCount + additionalSize
        );

        while (createdCount < targetSize) {
            pool.add(creator.get());
            createdCount++;
        }
    }
}