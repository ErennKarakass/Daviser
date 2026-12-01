import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;

/** Stores one consecutive teaching interval; validates bounds and checks overlap. */
public class TimeSlot {
    private int day;
    private int startHour;
    private int duration;

    public TimeSlot(int day, int startHour, int duration) {
        if (day < 1 || day > 5 || startHour < 9 || startHour >= 17 || duration < 1 || duration > 17 - startHour) {
            throw new IllegalArgumentException("Invalid working-time block.");
        }
        this.day = day; this.startHour = startHour; this.duration = duration;
    }

    public static TimeSlot parse(String text) {
        if (!text.matches("[1-5]@[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException("Invalid time slot: " + text);
        }

        String[] parts = text.split("[@-]");
        int day = Integer.parseInt(parts[0]);
        int start = Integer.parseInt(parts[1]);
        int end = Integer.parseInt(parts[2]);

        return new TimeSlot(day, start, end - start);
    }

    public boolean sameInterval(TimeSlot other) {
        return day == other.day && startHour == other.startHour && duration == other.duration;
    }

    @Override
    public String toString() {
        String weekday = DayOfWeek.of(day).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        return String.format(Locale.ROOT, "%s %02d:00-%02d:00", weekday, startHour, startHour + duration);
    }

    public int getDay() {
        return day;
    }

    public int getStartHour() {
        return startHour;
    }

    public int getDuration() {
        return duration;
    }

    public boolean overlapsWith(TimeSlot other) {
        return day == other.day && startHour < other.startHour + other.duration && other.startHour < startHour + duration;
    }
}
