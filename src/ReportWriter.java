import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Builds the console views and exports files from the current timetable and scheduler results. */
public class ReportWriter {
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"};

    public ReportWriter() {
    }

    public String renderYear(Timetable timetable, int year) {
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Choose a year from 1 to 4.");
        }
        List<Session> assigned = scheduled(timetable).stream()
                .filter(session -> session.getCourse().getYear() == year).toList();
        String[][] grid = new String[8][DAYS.length];
        int width = "Wednesday".length();
        for (Session session : assigned) {
            TimeSlot slot = session.getAssignedSlot();
            String label = session.getId() + " " + session.getAssignedRoom().getId();
            width = Math.max(width, label.length());
            for (int hour = slot.getStartHour(); hour < slot.getStartHour() + slot.getDuration(); hour++) {
                grid[hour - 9][slot.getDay() - 1] = label;
            }
        }
        StringBuilder out = new StringBuilder("Weekly timetable - Year " + year + "\n");
        appendRow(out, "Time", DAYS, width);
        for (int row = 0; row < grid.length; row++) {
            String hour = String.format(Locale.ROOT, "%02d:00-%02d:00", row + 9, row + 10);
            appendRow(out, hour, grid[row], width);
        }
        out.append("Session details\n");
        appendSessions(out, assigned);
        out.append("Unscheduled for Year ").append(year).append(" (see option 5)\n");
        List<Session> missing = timetable.getSessions().stream()
                .filter(s -> s.getCourse().getYear() == year && !s.isAssigned()).toList();
        if (missing.isEmpty()) {
            out.append("None.\n");
        }
        for (Session session : missing) {
            out.append(session.getId()).append(" (").append(session.getDuration()).append(" h)\n");
        }
        return out.toString();
    }

    private void appendRow(StringBuilder out, String label, String[] cells, int width) {
        out.append(String.format(Locale.ROOT, "%-11s", label));
        for (String cell : cells) {
            String value = cell == null ? "-" : cell;
            out.append(" | ").append(value).append(" ".repeat(width - value.length()));
        }
        out.append('\n');
    }

    public String renderScheduled(Timetable timetable) {
        List<Session> sessions = scheduled(timetable);
        StringBuilder out = new StringBuilder("Scheduled sessions (" + sessions.size() + ")\n");
        appendSessions(out, sessions);
        return out.toString();
    }

    private List<Session> scheduled(Timetable timetable) {
        return timetable.getSessions().stream().filter(Session::isAssigned)
                .sorted(Comparator.comparingInt((Session s) -> s.getAssignedSlot().getDay())
                        .thenComparingInt(s -> s.getAssignedSlot().getStartHour())
                        .thenComparing(Session::getId)).toList();
    }

    private void appendSessions(StringBuilder out, List<Session> sessions) {
        if (sessions.isEmpty()) {
            out.append("No scheduled sessions.\n");
            return;
        }
        for (Session session : sessions) {
            Course course = session.getCourse();
            out.append("%s | %s | Year %d | %s (%s) | %s | %s%n".formatted(
                    session.getId(), course.getTitle(), course.getYear(), course.getInstructor().getName(),
                    course.getInstructor().getId(), session.getAssignedSlot(), session.getAssignedRoom().getId()));
        }
    }

    public String renderProblems(Scheduler scheduler) {
        Map<Session, String> failures = scheduler.getFailures();
        StringBuilder out = new StringBuilder("Unscheduled sessions (" + failures.size() + ")\n");
        if (failures.isEmpty()) {
            out.append("None.\n");
        }
        failures.forEach((session, reason) -> out.append("%s | Year %d | %d h | %d students | %s%n".formatted(
                session.getId(), session.getCourse().getYear(), session.getDuration(),
                session.getCourse().getStudents(), reason)));
        List<String> warnings = scheduler.getWarnings();
        out.append("Scheduling warnings (").append(warnings.size()).append(")\n");
        if (warnings.isEmpty()) {
            out.append("None.\n");
        }
        for (String warning : warnings) {
            out.append(warning).append('\n');
        }
        return out.toString();
    }

    public void saveAll(Timetable timetable, Scheduler scheduler, String directory) {
        saveAll(timetable, scheduler, directory, List.of());
    }

    public void saveAll(Timetable timetable, Scheduler scheduler, String directory, List<String> inputWarnings) {
        Path dir = Path.of(directory);
        try {
            Files.createDirectories(dir);

            // 1. All scheduled sessions
            Files.writeString(dir.resolve("scheduled_sessions.txt"), renderScheduled(timetable));

            // 2. Unscheduled sessions and warnings
            StringBuilder problems = new StringBuilder(renderProblems(scheduler));
            for (String warning : inputWarnings) problems.append("Input warning | ").append(warning).append('\n');
            Files.writeString(dir.resolve("problems_and_warnings.txt"), problems.toString());

            // 3. Weekly timetable per year group (1-4)
            StringBuilder allYears = new StringBuilder();
            for (int year = 1; year <= 4; year++) {
                allYears.append(renderYear(timetable, year)).append("\n");
            }
            Files.writeString(dir.resolve("timetable_by_year.txt"), allYears.toString());

            // 4. CSV export for easy inspection in Excel
            StringBuilder csv = new StringBuilder("SessionID,CourseTitle,Year,InstructorID,InstructorName,TimeSlot,RoomID\n");
            for (Session session : scheduled(timetable)) {
                Course c = session.getCourse();
                Instructor inst = c.getInstructor();
                List<String> fields = List.of(session.getId(), c.getTitle(), Integer.toString(c.getYear()),
                        inst.getId(), inst.getName(), session.getAssignedSlot().toString(), session.getAssignedRoom().getId());
                csv.append(String.join(",", fields.stream().map(ReportWriter::csvField).toList())).append('\n');
            }
            Files.writeString(dir.resolve("timetable.csv"), csv.toString());

            System.out.println("Reports saved successfully to: " + dir.toAbsolutePath());
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save reports to " + directory + ": " + ex.getMessage(), ex);
        }
    }

    private static String csvField(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
