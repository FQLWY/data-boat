import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    // === CONSTANTS (NO CHANGE) ===
    private static final int SCREEN_WIDTH = 800; // Adjusted size
    private static final int SCREEN_HEIGHT = 600; // Adjusted size
    // ... (rest of the constants are unchanged)
    private static final int TIMER_DELAY_MS = 20;
    private static final double PLAYER_INITIAL_X = 100;
    private static final double PLAYER_INITIAL_Y = 100;
    private static final int PLAYER_RADIUS = 5;
    private static final int INITIAL_FUEL = 700;
    private static final double PLAYER_THRUST = 0.6;
    private static final double MAX_SPEED = 5.0;
    private static final double DAMPING = 0.992;
    private static final double MIN_GRAVITY_DIST = 30.0;
    private static final double MIN_GRAVITY_DIST_SQ = MIN_GRAVITY_DIST * MIN_GRAVITY_DIST;
    private static final double ASTEROID_G = 0.6;
    private static final double BLACKHOLE_G = 0.8;
    private static final double WHITEHOLE_G = 0.8;
    private static final double MAX_GRAVITY_FORCE = 1.0;
    private static final int FUEL_BAR_X = 20;
    private static final int FUEL_BAR_Y = 20;
    private static final int FUEL_BAR_MAX_WIDTH = 600;
    private static final int FUEL_BAR_HEIGHT = 10;
    private static final int INFO_TEXT_X = 20;
    private static final int LEVEL_TEXT_Y = 80;
    private static final int FUEL_TEXT_Y = 100;
    private static final int HINT_TEXT_Y = 120;
    private static final int STAR_COUNT = 150;
    private static final int EXPLOSION_PARTICLE_COUNT = 50;
    private static final int MAX_LEVEL = 4;
    private static final int METEOR_TRAIL_LEN = 10;
    private static final int METEOR_SAFE_ZONE_RADIUS = 100;
    private static final double ANGULAR_SPEED = 0.08;
    private static final int EXIT_SIZE = 90;
    private static final long SHIELD_COOLDOWN_MS = 6000L;
    private static final long SHIELD_DURATION_MS = 3000L;
    private static final int SHIELD_RADIUS_PIX = 36;
    private static final long AG_COOLDOWN_MS = 6000L;
    private static final long AG_DURATION_MS = 3000L;
    private static final int SPATIAL_GRID_CELL_SIZE = 80; // 空间分区网格单元大小


    // === MEMBER VARIABLES ===
    private GameFrame gameFrame;
    private javax.swing.Timer timer = new javax.swing.Timer(TIMER_DELAY_MS, this);
    private LeaderboardManager leaderboardManager; // Added
    private long levelStartTime; // Added

    // ... (rest of member variables are unchanged)
    private Color shipColor = new Color(200, 30, 30);
    private Color flameColor1 = new Color(255, 200, 50, 210);
    private Color flameColor2 = new Color(255, 120, 0, 160);
    double px = PLAYER_INITIAL_X, py = PLAYER_INITIAL_Y;
    double vx = 0, vy = 0;
    int fuel = INITIAL_FUEL;
    boolean left, right, thrustKey = false;
    double shipAngle = Math.PI / 4.0;
    Random rand = new Random();
    int level = 1;
    final double thrust = PLAYER_THRUST;
    boolean shieldActive = false;
    long shieldActivatedAt = 0L, shieldLastUsed = 0L;
    boolean antiGravityActive = false;
    long antiGravityActivatedAt = 0L, antiGravityLastUsed = 0L;
    static class Particle { double x, y, vx, vy; int life; Particle(double x, double y) { this.x = x; this.y = y; vx = (Math.random()-0.5)*4; vy = (Math.random()-0.5)*4; life = 30 + (int)(Math.random()*20); } void reset(double x, double y) { this.x = x; this.y = y; vx = (Math.random()-0.5)*4; vy = (Math.random()-0.5)*4; life = 30 + (int)(Math.random()*20); } }
    java.util.List<Particle> particles = new ArrayList<>();
    private ObjectPool<Particle> particlePool;
    static class Asteroid { double x, y, vx, vy; int mass, r; boolean blackHole, whiteHole; Asteroid(double x, double y, int m, int r, boolean black, boolean white) { this.x = x; this.y = y; this.mass = m; this.r = r; this.blackHole = black; this.whiteHole = white; if (black || white) { vx = 0; vy = 0; } else { vx = (Math.random()-0.5)*2; vy = (Math.random()-0.5)*2; } } }
    java.util.List<Asteroid> asteroids = new ArrayList<>();
    static class Star { int x, y, size, alpha; boolean fade; Star(int w, int h) { x = (int)(Math.random()*w); y = (int)(Math.random()*h); size = 1 + (int)(Math.random()*2); alpha = 100 + (int)(Math.random()*155); fade = Math.random() < 0.5; } }
    java.util.List<Star> stars = new ArrayList<>();
    static class Meteor { double x, y, vx, vy; int r = 3; Deque<Point2D.Double> trail = new ArrayDeque<>(); Meteor(double startX, double startY, double speedX, double speedY) { x = startX; y = startY; vx = speedX; vy = speedY; } void reset(double startX, double startY, double speedX, double speedY) { this.x = startX; this.y = startY; this.vx = speedX; this.vy = speedY; trail.clear(); } void pushTrail() { trail.addFirst(new Point2D.Double(x, y)); if (trail.size() > METEOR_TRAIL_LEN) trail.removeLast(); } void clearTrail() { trail.clear(); } }
    java.util.List<Meteor> meteors = new ArrayList<>();
    private ObjectPool<Meteor> meteorPool;
    private SpatialGrid spatialGrid;
    private Polygon exitTriangle;


    public GamePanel(GameFrame frame, LeaderboardManager lm) { // Modified constructor
        this.gameFrame = frame;
        this.leaderboardManager = lm; // Added
        setLayout(null);
        setBackground(Color.black);
        setFocusable(true);
        addKeyListener(this);

        JButton backButton = new JButton("返回菜单");
        backButton.setBounds(SCREEN_WIDTH - 145, 30, 120, 25);
        backButton.setFocusable(false);
        backButton.addActionListener(e -> {
            timer.stop();
            gameFrame.showMenu();
        });
        this.add(backButton);

        for(int i=0; i<STAR_COUNT; i++) stars.add(new Star(SCREEN_WIDTH, SCREEN_HEIGHT));

        // 初始化对象池
        particlePool = new ObjectPool<>(
            () -> new Particle(0, 0),  // 创建函数
            p -> p.reset(0, 0),         // 重置函数
            50,                         // 初始大小
            200                         // 最大大小
        );

        meteorPool = new ObjectPool<>(
            () -> new Meteor(0, 0, 0, 0),  // 创建函数
            m -> m.reset(0, 0, 0, 0),      // 重置函数
            20,                            // 初始大小
            100                            // 最大大小
        );

        spatialGrid = new SpatialGrid(SCREEN_WIDTH, SCREEN_HEIGHT, SPATIAL_GRID_CELL_SIZE);
    }

    public void startGame() {
        level = 1;
        shieldLastUsed = System.currentTimeMillis() - SHIELD_COOLDOWN_MS - 1000;
        antiGravityLastUsed = System.currentTimeMillis() - AG_COOLDOWN_MS - 1000;
        loadLevel(level);
        timer.start();
    }

    // ... (setShipAndFlameColors method is unchanged)
    public void setShipAndFlameColors(Color shipColor, Color baseFlameColor) {
        this.shipColor = shipColor;
        this.flameColor1 = new Color(baseFlameColor.getRed(), baseFlameColor.getGreen(), baseFlameColor.getBlue(), 210);
        float[] hsb = Color.RGBtoHSB(baseFlameColor.getRed(), baseFlameColor.getGreen(), baseFlameColor.getBlue(), null);
        hsb[2] = Math.max(0, hsb[2] - 0.3f);
        int darkerRgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
        Color darkerColor = new Color(darkerRgb);
        this.flameColor2 = new Color(darkerColor.getRed(), darkerColor.getGreen(), darkerColor.getBlue(), 160);
    }


    void loadLevel(int lv){
        asteroids.clear();
        if (spatialGrid != null) spatialGrid.clear();
        meteors.clear();
        reset();
        levelStartTime = System.currentTimeMillis(); // Added: Record level start time

        if(lv==1){
            placeRandomAsteroids(5, 100, 100, 400, 300, 500, 700, 15, 15, false);
        } else if(lv==2){
            placeRandomAsteroids(6, 150, 100, 300, 200, 800, 800, 18, 22, false);
            spawnMeteors(6);
        } else if(lv==3){
            Asteroid blackHole = new Asteroid(SCREEN_WIDTH/2.0, SCREEN_HEIGHT/2.0, 8000, 40, true, false);
            asteroids.add(blackHole);
            if (spatialGrid != null) spatialGrid.add(blackHole);
            placeRandomAsteroids(6, 100, 80, 400, 300, 800, 1200, 15, 25, false);
            spawnMeteors(10);
            Point2D.Double safe = findSafeSpawn();
            px = safe.x; py = safe.y; vx=0; vy=0; fuel=INITIAL_FUEL; shipAngle = Math.PI/4.0;
        } else if(lv==4){
            double centerX = getWidth() > 0 ? getWidth() / 2.0 : SCREEN_WIDTH / 2.0;
            double centerY = getHeight() > 0 ? getHeight() / 2.0 : SCREEN_HEIGHT / 2.0;
            asteroids.add(new Asteroid(centerX, centerY, 10000, 42, true, false));
            double whiteX = getWidth() > 0 ? getWidth() - EXIT_SIZE - 50 : SCREEN_WIDTH - EXIT_SIZE - 50;
            double whiteY = getHeight() > 0 ? getHeight() - EXIT_SIZE - 50 : SCREEN_HEIGHT - EXIT_SIZE - 50;
            asteroids.add(new Asteroid(whiteX, whiteY, 8000, 40, false, true));

            placeRandomAsteroids(6, 80, 60, 480, 360, 800, 1400, 16, 26, false);
            spawnMeteors(16);

            Point2D.Double safe = findSafeSpawn();
            px = safe.x; py = safe.y; vx = 0; vy = 0; fuel = INITIAL_FUEL; shipAngle = Math.PI / 4.0;
        }
    }

    // ... (findSafeSpawn, isSafePosition, placeRandomAsteroids, spawnMeteors are unchanged)
    Point2D.Double findSafeSpawn(){
        double margin = 80;
        Point2D.Double[] candidates = new Point2D.Double[] {
                new Point2D.Double(50, 50),
                new Point2D.Double(50, getHeight() > 0 ? getHeight() - 50 : SCREEN_HEIGHT - 50),
                new Point2D.Double(getWidth() > 0 ? getWidth() - 50 : SCREEN_WIDTH - 50, 50),
                new Point2D.Double(getWidth() > 0 ? getWidth() - 50 : SCREEN_WIDTH - 50, getHeight() > 0 ? getHeight() - 50 : SCREEN_HEIGHT - 50),
        };

        for(Point2D.Double c : candidates){
            if(isSafePosition(c.x, c.y, margin)) return c;
        }

        int attempts = 0;
        int maxAttempts = 500;
        while(attempts < maxAttempts){
            double x = 40 + rand.nextDouble() * Math.max(1, getWidth() - 80);
            double y = 40 + rand.nextDouble() * Math.max(1, getHeight() - 80);
            if(isSafePosition(x, y, margin)) return new Point2D.Double(x, y);
            attempts++;
        }
        return new Point2D.Double(PLAYER_INITIAL_X, PLAYER_INITIAL_Y);
    }
    boolean isSafePosition(double x, double y, double margin){
        for(Asteroid a : asteroids){
            double dx = a.x - x;
            double dy = a.y - y;
            double d = Math.sqrt(dx*dx + dy*dy);
            if(d < a.r + PLAYER_RADIUS + margin) return false;
        }
        return true;
    }
    void placeRandomAsteroids(int count, int areaX, int areaY, int areaW, int areaH,
                              int startMassMin, int startMassMax, int rMin, int rMax, boolean allowBlackHole) {
        int placed = 0;
        int attemptsMax = 300;
        int minGap = 50;
        while(placed < count){
            int attempts = 0;
            boolean ok = false;
            double ax=0, ay=0; int ar=0; int am=0;
            while(!ok && attempts < attemptsMax){
                ax = areaX + rand.nextInt(Math.max(1, areaW));
                ay = areaY + rand.nextInt(Math.max(1, areaH));
                ar = rMin + rand.nextInt(Math.max(1, rMax - rMin + 1));
                am = startMassMin + rand.nextInt(Math.max(1, startMassMax - startMassMin + 1));
                ok = true;
                double dx0 = ax - PLAYER_INITIAL_X;
                double dy0 = ay - PLAYER_INITIAL_Y;
                if (Math.sqrt(dx0*dx0 + dy0*dy0) < PLAYER_RADIUS + ar + METEOR_SAFE_ZONE_RADIUS) {
                    ok = false;
                }
                if(ok){
                    for(Asteroid other : asteroids){
                        double dx = ax - other.x;
                        double dy = ay - other.y;
                        double dist = Math.sqrt(dx*dx + dy*dy);
                        if(dist < ar + other.r + minGap){ ok = false; break; }
                    }
                }
                attempts++;
            }
            if(ok){
                Asteroid asteroid = new Asteroid(ax, ay, am, ar, false, false);
                asteroids.add(asteroid);
                if (spatialGrid != null) spatialGrid.add(asteroid);
                placed++;
            } else {
                break;
            }
        }
    }
    void spawnMeteors(int count){
        // 将现有流星释放回对象池
        for (Meteor m : meteors) {
            meteorPool.release(m);
        }
        meteors.clear();
        int attemptsMax = 300;
        for(int i=0;i<count;i++){
            int attempts = 0;
            boolean ok = false;
            Meteor m = null;
            while(!ok && attempts < attemptsMax){
                double startX = rand.nextInt(Math.max(1, getWidth() > 0 ? getWidth() : SCREEN_WIDTH));
                double startY = -20 - rand.nextInt(200);
                double speedX = (rand.nextDouble()-0.5)*2.0;
                double speedY = 3.0 + rand.nextDouble()*2.0;
                double dx0 = startX - PLAYER_INITIAL_X;
                double dy0 = startY - PLAYER_INITIAL_Y;
                if (Math.sqrt(dx0*dx0 + dy0*dy0) < METEOR_SAFE_ZONE_RADIUS) { attempts++; continue; }
                boolean coll = false;
                for(Asteroid a : asteroids){
                    double dx = startX - a.x;
                    double dy = startY - a.y;
                    if(Math.sqrt(dx*dx + dy*dy) < a.r + 10){ coll = true; break; }
                }
                if(coll){ attempts++; continue; }
                m = meteorPool.acquire();
                if (m != null) {
                    m.reset(startX, startY, speedX, speedY);
                } else {
                    m = new Meteor(startX, startY, speedX, speedY);
                }
                for(int k=0;k<METEOR_TRAIL_LEN/3;k++){
                    m.trail.addLast(new Point2D.Double(startX, startY + k*2));
                }
                ok = true;
                attempts++;
            }
            if(m != null) meteors.add(m);
        }
    }


    @Override
    public void paintComponent(Graphics g){
        // This entire method is unchanged...
        super.paintComponent(g);
        Graphics2D g2d=(Graphics2D)g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.setColor(Color.black);
        g2d.fillRect(0,0,getWidth(),getHeight());
        for(Star s: stars){ g2d.setColor(new Color(255,255,255,s.alpha)); g2d.fillOval(s.x,s.y,s.size,s.size); }
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        if (thrustKey && fuel > 0) {
            int backLen = PLAYER_RADIUS * 3;
            double bx = px - Math.cos(shipAngle) * backLen;
            double by = py - Math.sin(shipAngle) * backLen;
            g2d.setColor(flameColor1);
            g2d.fillOval((int)bx-5, (int)by-5, 10, 10);
            g2d.setColor(flameColor2);
            g2d.fillOval((int)bx-9, (int)by-9, 18, 18);
        }

        if ((level == 3 || level == 4) && shieldActive) {
            float alpha = 0.28f;
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2d.setColor(new Color(120, 170, 255));
            int shieldR = SHIELD_RADIUS_PIX;
            g2d.fillOval((int)(px - shieldR), (int)(py - shieldR), shieldR * 2, shieldR * 2);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.9f));
            g2d.setColor(new Color(180, 210, 255));
            g2d.setStroke(new BasicStroke(2f));
            g2d.drawOval((int)(px - shieldR), (int)(py - shieldR), shieldR * 2, shieldR * 2);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }

        if (level == 4 && antiGravityActive) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
            g2d.setColor(new Color(200, 240, 200));
            int ar = SHIELD_RADIUS_PIX - 12;
            g2d.fillOval((int)(px - ar), (int)(py - ar), ar * 2, ar * 2);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }

        double triLen = 14.0, triWidth = 12.0;
        double tipX = px + Math.cos(shipAngle) * triLen, tipY = py + Math.sin(shipAngle) * triLen;
        double rearCenterX = px - Math.cos(shipAngle) * (triLen * 0.6), rearCenterY = py - Math.sin(shipAngle) * (triLen * 0.6);
        double perpX = -Math.sin(shipAngle), perpY = Math.cos(shipAngle);
        double leftX = rearCenterX + perpX * (triWidth * 0.5), leftY = rearCenterY + perpY * (triWidth * 0.5);
        double rightX = rearCenterX - perpX * (triWidth * 0.5), rightY = rearCenterY - perpY * (triWidth * 0.5);
        int[] xs = {(int)Math.round(tipX), (int)Math.round(leftX), (int)Math.round(rightX)};
        int[] ys = {(int)Math.round(tipY), (int)Math.round(leftY), (int)Math.round(rightY)};
        g2d.setColor(shipColor);
        g2d.fillPolygon(xs, ys, 3);
        g2d.setColor(Color.black); g2d.setStroke(new BasicStroke(1f)); g2d.drawPolygon(xs, ys, 3);
        double headLen = triLen * 0.45;
        double headRearX = px + Math.cos(shipAngle) * (triLen * 0.2), headRearY = py + Math.sin(shipAngle) * (triLen * 0.2);
        double headLeftX = headRearX + perpX * (triWidth * 0.25), headLeftY = headRearY + perpY * (triWidth * 0.25);
        double headRightX = headRearX - perpX * (triWidth * 0.25), headRightY = headRearY - perpY * (triWidth * 0.25);
        int[] hx = {(int)Math.round(tipX), (int)Math.round(headLeftX), (int)Math.round(headRightX)};
        int[] hy = {(int)Math.round(tipY), (int)Math.round(headLeftY), (int)Math.round(headRightY)};
        g2d.setColor(new Color(255, 220, 60)); g2d.fillPolygon(hx, hy, 3);
        g2d.setColor(Color.darkGray); g2d.drawPolygon(hx, hy, 3);

        for (Asteroid a : asteroids) {
            int ax = (int)a.x, ay = (int)a.y, ar = a.r;
            if (a.blackHole || a.whiteHole) {
                Color halo = a.blackHole ? new Color(0.6f,0f,0.8f) : new Color(0.2f,0.6f,0.9f);
                for (int i = 3; i >= 1; i--) {
                    float alpha = 0.15f + 0.12f * i;
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                    g2d.setColor(halo);
                    int rr = ar + i * 6;
                    g2d.fillOval(ax - rr, ay - rr, rr * 2, rr * 2);
                }
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
                g2d.setColor(Color.black);
                g2d.fillOval(ax - ar, ay - ar, ar * 2, ar * 2);
                if (a.blackHole) {
                    g2d.setColor(new Color(170, 50, 200));
                } else {
                    g2d.setColor(new Color(120, 200, 240));
                }
                g2d.setStroke(new BasicStroke(2));
                g2d.drawOval(ax - ar, ay - ar, ar * 2, ar * 2);
            } else {
                float[] dist = {0.0f, 1.0f};
                Color[] colors = {Color.WHITE, Color.RED.darker()};
                RadialGradientPaint gradient = new RadialGradientPaint(
                        new Point2D.Double(ax, ay), ar, dist, colors, MultipleGradientPaint.CycleMethod.NO_CYCLE);
                g2d.setPaint(gradient);
                g2d.fillOval(ax - ar, ay - ar, ar * 2, ar * 2);

                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f));
                g2d.setColor(Color.RED);
                g2d.fillOval(ax - ar - 6, ay - ar - 6, (ar + 6) * 2, (ar + 6) * 2);
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            }
        }

        for(Meteor m : meteors){
            int len = m.trail.size();
            int idx = 0;
            for(Point2D.Double pt : m.trail){
                float a = 0.05f + 0.85f * ((float)(len - idx) / Math.max(1, len));
                float t = (float)idx / Math.max(1, len-1);
                float rr = 1.0f;
                float gg = 0.95f - 0.45f * t;
                float bb = 0.2f * (1.0f - t);
                g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, a))));
                g2d.setColor(new Color(rr, gg, bb, Math.max(0f, Math.min(1f, a))));
                int size = 1 + (int)(2.0 * ((float)(len - idx) / Math.max(1,len)));
                g2d.fillOval((int)pt.x - size, (int)pt.y - size, size*2, size*2);
                idx++;
            }
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            g2d.setColor(Color.white);
            g2d.fillOval((int)m.x - m.r, (int)m.y - m.r, m.r*2, m.r*2);
        }

        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,1.0f));
        g2d.setColor(Color.orange);
        for(Particle p:particles) g2d.fillOval((int)p.x,(int)p.y,3,3);

        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,1.0f));
        g2d.setColor(Color.green);
        int fuelBarWidth=Math.max(0,(int)((double)fuel/INITIAL_FUEL*FUEL_BAR_MAX_WIDTH));
        g2d.fillRect(FUEL_BAR_X,FUEL_BAR_Y,fuelBarWidth,FUEL_BAR_HEIGHT);
        g2d.setColor(Color.white);
        g2d.drawRect(FUEL_BAR_X,FUEL_BAR_Y,FUEL_BAR_MAX_WIDTH,FUEL_BAR_HEIGHT);

        if (level == 3 || level == 4) {
            long nowTime = System.currentTimeMillis();
            long readyAt = shieldLastUsed + SHIELD_COOLDOWN_MS;
            long timeLeft = Math.max(0L, readyAt - nowTime);
            double progress = 1.0 - ((double)timeLeft / (double)SHIELD_COOLDOWN_MS);
            progress = Math.max(0.0, Math.min(1.0, progress));
            int hudX = FUEL_BAR_X;
            int hudY = FUEL_BAR_Y + FUEL_BAR_HEIGHT + 8;
            int hudW = 200;
            int hudH = 8;
            g2d.setColor(new Color(40,40,40));
            g2d.fillRect(hudX, hudY, hudW, hudH);
            g2d.setColor(shieldActive ? new Color(120, 215, 255) : new Color(70, 160, 240));
            g2d.fillRect(hudX, hudY, (int)(hudW * progress), hudH);
            g2d.setColor(Color.white);
            g2d.drawRect(hudX, hudY, hudW, hudH);
            String shieldText;
            if (shieldActive) {
                long remain = Math.max(0L, (shieldActivatedAt + SHIELD_DURATION_MS) - nowTime);
                shieldText = String.format("盾：ACTIVE %.1fs", remain / 1000.0);
            } else {
                if (timeLeft == 0) shieldText = "盾：READY (按 X)";
                else shieldText = String.format("盾冷却：%.1fs", timeLeft / 1000.0);
            }
            g2d.setColor(Color.white);
            g2d.drawString(shieldText, hudX + hudW + 8, hudY + hudH);
        }

        if (level == 4) {
            long nowTime = System.currentTimeMillis();
            long readyAt = antiGravityLastUsed + AG_COOLDOWN_MS;
            long timeLeft = Math.max(0L, readyAt - nowTime);
            double progress = 1.0 - ((double)timeLeft / (double)AG_COOLDOWN_MS);
            progress = Math.max(0.0, Math.min(1.0, progress));
            int hudX = FUEL_BAR_X;
            int hudY = FUEL_BAR_Y + FUEL_BAR_HEIGHT + 8 + 8 + 8;
            int hudW = 200;
            int hudH = 8;
            g2d.setColor(new Color(40,40,40));
            g2d.fillRect(hudX, hudY, hudW, hudH);
            g2d.setColor(antiGravityActive ? new Color(180,220,180) : new Color(100,180,120));
            g2d.fillRect(hudX, hudY, (int)(hudW * progress), hudH);
            g2d.setColor(Color.white);
            g2d.drawRect(hudX, hudY, hudW, hudH);
            String agText;
            if (antiGravityActive) {
                long remain = Math.max(0L, (antiGravityActivatedAt + AG_DURATION_MS) - nowTime);
                agText = String.format("反引力：ON %.1fs", remain / 1000.0);
            } else {
                if (timeLeft == 0) agText = "反引力：READY (按 Z)";
                else agText = String.format("反引力冷却：%.1fs", timeLeft / 1000.0);
            }
            g2d.setColor(Color.white);
            g2d.drawString(agText, hudX + hudW + 8, hudY + hudH);
        }

        exitTriangle = new Polygon(new int[]{getWidth(), getWidth(), getWidth() - EXIT_SIZE}, new int[]{getHeight(), getHeight() - EXIT_SIZE, getHeight()}, 3);
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,1.0f));
        g2d.setColor(new Color(0, 200, 0));
        g2d.fillPolygon(exitTriangle);
        g2d.setColor(Color.white);
        g2d.drawPolygon(exitTriangle);
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,1.0f));
        g2d.setColor(Color.white);
        g2d.drawString("关卡: "+level,INFO_TEXT_X,LEVEL_TEXT_Y);
        g2d.setColor(Color.yellow);
        g2d.drawString("燃料: "+fuel,INFO_TEXT_X,FUEL_TEXT_Y);
        g2d.drawString("左右键旋转，空格推进，X 护盾（第3、4关），Z 反引力（第4关）",INFO_TEXT_X,HINT_TEXT_Y);

    }


    @Override
    public void actionPerformed(ActionEvent e){
        // ... (first part of actionPerformed is unchanged)
        long now = System.currentTimeMillis();

        if (left) shipAngle -= ANGULAR_SPEED;
        if (right) shipAngle += ANGULAR_SPEED;
        while (shipAngle <= -Math.PI) shipAngle += 2*Math.PI;
        while (shipAngle > Math.PI) shipAngle -= 2*Math.PI;

        if (shieldActive) {
            if (now - shieldActivatedAt >= SHIELD_DURATION_MS) shieldActive = false;
        }

        if (antiGravityActive) {
            if (now - antiGravityActivatedAt >= AG_DURATION_MS) antiGravityActive = false;
        }

        if (thrustKey && fuel > 0) {
            vx += Math.cos(shipAngle) * thrust;
            vy += Math.sin(shipAngle) * thrust;
            fuel--;
        }

        for(Asteroid a:asteroids){
            double dx=a.x-px, dy=a.y-py;
            double rawDistSq=dx*dx+dy*dy;
            double dist=Math.sqrt(rawDistSq);

            if(dist<a.r+PLAYER_RADIUS){ explode(); reset(); return; }

            if (!antiGravityActive) {
                double distSq=Math.max(rawDistSq,MIN_GRAVITY_DIST_SQ);
                double G = a.blackHole ? BLACKHOLE_G : (a.whiteHole ? WHITEHOLE_G : ASTEROID_G);
                double force = Math.min(a.mass/distSq * G, MAX_GRAVITY_FORCE);
                if (dist > 0) {
                    double sign = a.whiteHole ? -1.0 : 1.0;
                    vx += sign * force * dx / dist;
                    vy += sign * force * dy / dist;
                }
            }

            if(!a.blackHole && !a.whiteHole){
                double oldX = a.x, oldY = a.y;
                a.x+=a.vx; a.y+=a.vy;
                if(a.x<a.r||a.x>getWidth()-a.r) a.vx*=-1;
                if(a.y<a.r||a.y>getHeight()-a.r) a.vy*=-1;
                if (spatialGrid != null) spatialGrid.update(a, oldX, oldY);
            }
        }

        if (spatialGrid != null) {
            for (int i = 0; i < asteroids.size(); i++) {
                Asteroid a1 = asteroids.get(i);
                java.util.List<Asteroid> nearby = spatialGrid.getNearby(a1);
                for (Asteroid a2 : nearby) {
                    // Ensure each pair is processed only once (a2 index > i)
                    if (asteroids.indexOf(a2) <= i) continue;

                    double dx = a2.x - a1.x, dy = a2.y - a1.y;
                    double distSq = dx * dx + dy * dy;
                    double minDist = a1.r + a2.r;
                    if (distSq < minDist * minDist) {
                        double dist = Math.sqrt(distSq);
                        if (dist == 0) dist = 0.1;
                        double nx = dx / dist, ny = dy / dist;
                        double vxRel = a1.vx - a2.vx, vyRel = a1.vy - a2.vy;
                        double dot = vxRel * nx + vyRel * ny;
                        if (dot < 0) {
                            double k = -dot;
                            a1.vx += -k * nx;
                            a1.vy += -k * ny;
                            a2.vx += k * nx;
                            a2.vy += k * ny;
                        }
                        double overlap = 0.5 * (minDist - dist + 1);
                        if (!a1.blackHole && !a1.whiteHole) {
                            double oldX1 = a1.x, oldY1 = a1.y;
                            a1.x -= overlap * nx;
                            a1.y -= overlap * ny;
                            if (spatialGrid != null) spatialGrid.update(a1, oldX1, oldY1);
                        }
                        if (!a2.blackHole && !a2.whiteHole) {
                            double oldX2 = a2.x, oldY2 = a2.y;
                            a2.x += overlap * nx;
                            a2.y += overlap * ny;
                            if (spatialGrid != null) spatialGrid.update(a2, oldX2, oldY2);
                        }
                    }
                }
            }
        } else {
            // Fallback to original O(n²) algorithm if spatialGrid is not available
            for (int i = 0; i < asteroids.size(); i++) {
                Asteroid a1 = asteroids.get(i);
                for (int j = i + 1; j < asteroids.size(); j++) {
                    Asteroid a2 = asteroids.get(j);
                    double dx = a2.x - a1.x, dy = a2.y - a1.y;
                    double distSq = dx * dx + dy * dy;
                    double minDist = a1.r + a2.r;
                    if (distSq < minDist * minDist) {
                        double dist = Math.sqrt(distSq);
                        if (dist == 0) dist = 0.1;
                        double nx = dx / dist, ny = dy / dist;
                        double vxRel = a1.vx - a2.vx, vyRel = a1.vy - a2.vy;
                        double dot = vxRel * nx + vyRel * ny;
                        if (dot < 0) {
                            double k = -dot;
                            a1.vx += -k * nx;
                            a1.vy += -k * ny;
                            a2.vx += k * nx;
                            a2.vy += k * ny;
                        }
                        double overlap = 0.5 * (minDist - dist + 1);
                        if (!a1.blackHole && !a1.whiteHole) {
                            double oldX1 = a1.x, oldY1 = a1.y;
                            a1.x -= overlap * nx;
                            a1.y -= overlap * ny;
                            if (spatialGrid != null) spatialGrid.update(a1, oldX1, oldY1);
                        }
                        if (!a2.blackHole && !a2.whiteHole) {
                            double oldX2 = a2.x, oldY2 = a2.y;
                            a2.x += overlap * nx;
                            a2.y += overlap * ny;
                            if (spatialGrid != null) spatialGrid.update(a2, oldX2, oldY2);
                        }
                    }
                }
            }
        }

        if(level==2 || level==3 || level==4){
            Iterator<Meteor> mit = meteors.iterator();
            while(mit.hasNext()){
                Meteor m = mit.next();
                m.x += m.vx; m.y += m.vy;
                m.pushTrail();

                double dx = m.x - px, dy = m.y - py;
                double dist = Math.sqrt(dx*dx+dy*dy);

                if ((level == 3 || level == 4) && shieldActive) {
                    double shieldDist = SHIELD_RADIUS_PIX + m.r;
                    if (dist < shieldDist) {
                        explodeAt(m.x, m.y);
                        respawnMeteor(m);
                        continue;
                    }
                }

                if(dist < m.r + PLAYER_RADIUS){
                    explode();
                    reset();
                    respawnMeteor(m);
                    continue;
                }

                if(m.y > getHeight() + 50 || m.x < -50 || m.x > getWidth() + 50){
                    respawnMeteor(m);
                }
            }
        }

        px+=vx; py+=vy;

        double speed=Math.sqrt(vx*vx+vy*vy);
        if(speed>MAX_SPEED){ vx=vx/speed*MAX_SPEED; vy=vy/speed*MAX_SPEED; }
        vx*=DAMPING; vy*=DAMPING;

        if(px<0||px>getWidth()||py<0||py>getHeight()){ explode(); reset(); }

        Iterator<Particle> it=particles.iterator();
        while(it.hasNext()){
            Particle p=it.next();
            p.x+=p.vx; p.y+=p.vy; p.life--;
            if(p.life<=0) {
                particlePool.release(p);
                it.remove();
            }
        }


        // MODIFIED SECTION: Level completion logic
        if (exitTriangle != null && exitTriangle.contains(px, py)) {
            long timeTaken = System.currentTimeMillis() - levelStartTime;
            String levelCategory = "Level " + level;

            if (leaderboardManager.isHighScore(levelCategory, timeTaken)) {
                String name = JOptionPane.showInputDialog(
                        this.gameFrame,
                        "新高分" + levelCategory + "! 时间: " + Score.formatTime(timeTaken) + "\n输入您的姓名 (3-8 字符):",
                        "高分！",
                        JOptionPane.PLAIN_MESSAGE
                );
                if (name != null && !name.trim().isEmpty()) {
                    // Trim name to 8 characters
                    name = name.trim();
                    if (name.length() > 8) {
                        name = name.substring(0, 8);
                    }
                    leaderboardManager.addScore(levelCategory, name, timeTaken);
                }
            }

            if(level < MAX_LEVEL) {
                level++;
                loadLevel(level);
            } else {
                timer.stop();

                long totalTime = System.currentTimeMillis() - gameFrame.getGameStartTime();
                if (leaderboardManager.isHighScore("Total", totalTime)) {
                    String name = JOptionPane.showInputDialog(
                            this.gameFrame,
                            "新的总时间最高分！ 时间: " + Score.formatTime(totalTime) + "\n输入您的姓名 (3-8 字符):",
                            "总榜高分！",
                            JOptionPane.PLAIN_MESSAGE
                    );
                    if (name != null && !name.trim().isEmpty()) {
                        name = name.trim();
                        if (name.length() > 8) {
                            name = name.substring(0, 8);
                        }
                        leaderboardManager.addScore("Total", name, totalTime);
                    }
                }

                String[] options = {"再次游玩", "返回菜单"};
                int choice = JOptionPane.showOptionDialog(
                        this.gameFrame,
                        "恭喜你，完成了所有关卡！",
                        "游戏胜利",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.INFORMATION_MESSAGE,
                        null,
                        options,
                        options[0]
                );

                if (choice == 0) {
                    startGame();
                } else {
                    gameFrame.showMenu();
                }
            }
            return;
        }

        repaint();
    }

    // ... (rest of the file is unchanged)
    void explodeAt(double x, double y){
        for(int i=0;i<EXPLOSION_PARTICLE_COUNT;i++){
            Particle p = particlePool.acquire();
            if (p != null) {
                p.reset(x, y);
                particles.add(p);
            } else {
                // 对象池耗尽，创建新粒子（应该很少发生）
                particles.add(new Particle(x, y));
            }
        }
    }
    void respawnMeteor(Meteor m){
        int attempts = 0;
        int attemptsMax = 300;
        boolean ok = false;
        while(!ok && attempts < attemptsMax){
            double sx = rand.nextInt(Math.max(1, getWidth() > 0 ? getWidth() : SCREEN_WIDTH));
            double sy = -10 - rand.nextInt(120);
            double dx0 = sx - PLAYER_INITIAL_X;
            double dy0 = sy - PLAYER_INITIAL_Y;
            if (Math.sqrt(dx0*dx0 + dy0*dy0) < METEOR_SAFE_ZONE_RADIUS) { attempts++; continue; }
            boolean coll = false;
            for(Asteroid a : asteroids){
                double dx = sx - a.x;
                double dy = sy - a.y;
                if(Math.sqrt(dx*dx + dy*dy) < a.r + 10){ coll = true; break; }
            }
            if(coll){ attempts++; continue; }
            m.x = sx; m.y = sy;
            m.vx = (rand.nextDouble()-0.5)*2.0;
            m.vy = 3.0 + rand.nextDouble()*2.0;
            m.clearTrail();
            for(int k=0;k<Math.max(1, METEOR_TRAIL_LEN/4);k++) m.trail.addLast(new Point2D.Double(m.x, m.y + k*2));
            ok = true;
        }
        if(!ok){
            m.x = (getWidth()>0?getWidth():SCREEN_WIDTH)/2.0;
            m.y = -30;
            m.vx = 0;
            m.vy = 3.5;
            m.clearTrail();
        }
    }
    void explode(){
        for(int i=0;i<EXPLOSION_PARTICLE_COUNT;i++) {
            Particle p = particlePool.acquire();
            if (p != null) {
                p.reset(px, py);
                particles.add(p);
            } else {
                particles.add(new Particle(px, py));
            }
        }
    }
    void reset(){
        boolean safe=false; int attempts=0;
        while(!safe && attempts<100){
            double testX = PLAYER_INITIAL_X + (rand.nextDouble() - 0.5) * 100;
            double testY = PLAYER_INITIAL_Y + (rand.nextDouble() - 0.5) * 100;

            safe=true;
            for(Asteroid a:asteroids){
                double dx=a.x-testX, dy=a.y-testY;
                double dist=Math.sqrt(dx*dx+dy*dy);
                if(dist<a.r+PLAYER_RADIUS+20){ safe=false; break; }
            }
            if(safe) {
                px = testX;
                py = testY;
            }
            attempts++;
        }
        vx=0; vy=0; fuel=INITIAL_FUEL;
        shipAngle = Math.PI / 4.0;
    }
    @Override public void keyPressed(KeyEvent e){
        int code = e.getKeyCode();
        if(code==KeyEvent.VK_LEFT) left=true;
        if(code==KeyEvent.VK_RIGHT) right=true;
        if(code==KeyEvent.VK_SPACE) thrustKey=true;
        if(code==KeyEvent.VK_X) {
            if (level == 3 || level == 4) {
                long now = System.currentTimeMillis();
                if (!shieldActive && now - shieldLastUsed >= SHIELD_COOLDOWN_MS) {
                    shieldActive = true;
                    shieldActivatedAt = now;
                    shieldLastUsed = now;
                    for (int k = 0; k < 8; k++) {
                        Particle p = particlePool.acquire();
                        if (p != null) {
                            p.reset(px, py);
                            particles.add(p);
                        } else {
                            particles.add(new Particle(px, py));
                        }
                    }
                }
            }
        }
        if(code==KeyEvent.VK_Z) {
            if (level == 4) {
                long now = System.currentTimeMillis();
                if (!antiGravityActive && now - antiGravityLastUsed >= AG_COOLDOWN_MS) {
                    antiGravityActive = true;
                    antiGravityActivatedAt = now;
                    antiGravityLastUsed = now;
                    for (int k = 0; k < 8; k++) {
                        Particle p = particlePool.acquire();
                        if (p != null) {
                            p.reset(px, py);
                            particles.add(p);
                        } else {
                            particles.add(new Particle(px, py));
                        }
                    }
                }
            }
        }
    }
    @Override public void keyReleased(KeyEvent e){
        int code = e.getKeyCode();
        if(code==KeyEvent.VK_LEFT) left=false;
        if(code==KeyEvent.VK_RIGHT) right=false;
        if(code==KeyEvent.VK_SPACE) thrustKey=false;
    }
    @Override public void keyTyped(KeyEvent e) {}

}