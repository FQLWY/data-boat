import java.io.Serializable;

public class Score implements Serializable, Comparable<Score> {
    private static final long serialVersionUID = 1L; // For serialization
    private final String name;
    private final long time;

    public Score(String name, long time) {
        this.name = name;
        this.time = time;
    }

    public String getName() {
        return name;
    }

    public long getTime() {
        return time;
    }

    // Scores are compared by time, with lower times being better.
    @Override
    public int compareTo(Score other) {
        return Long.compare(this.time, other.time);
    }

    /**
     * Formats milliseconds into a MM:SS.sss string for display.
     * @param millis The time in milliseconds.
     * @return A formatted string.
     */
    public static String formatTime(long millis) {
        if (millis == Long.MAX_VALUE) {
            return "--:--.---";
        }
        long minutes = (millis / 1000) / 60;
        long seconds = (millis / 1000) % 60;
        long milliseconds = millis % 1000;
        return String.format(" %02d:%02d.%03d", minutes, seconds, milliseconds);
    }
}