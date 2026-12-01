import java.util.ArrayList;
import java.util.List;

/** Run this class from IntelliJ to reproduce the seven Checkpoint 2 scheduling cases. */
public class Checkpoint2Tests {
    private final Instructor demir = new Instructor("I02", "Dr. Demir");
    private final Instructor kaya = new Instructor("I01", "Dr. Kaya");
    private final Room a101 = new Room("A101", "Classroom", 80);
    private final Room a102 = new Room("A102", "Classroom", 40);
    private int passed;
    private int total;

    public static void main(String[] args) {
        new Checkpoint2Tests().run();
    }

    private void run() {
        Session theory = theory("SENG201", 2, demir, 3, 55);
        Scheduler valid = generate(List.of(theory), List.of(a101, a102), List.of(fixed(theory, "2@09-12")));
        boolean correct = theory.isAssigned() && theory.getAssignedRoom() == a101
                && theory.getAssignedSlot().sameInterval(new TimeSlot(2, 9, 3)) && valid.getFailures().isEmpty();
        record("Valid assignment", correct, theory.isAssigned()
                ? theory.getId() + " | " + theory.getAssignedSlot() + " | " + theory.getAssignedRoom().getId()
                : "unassigned");

        clash("HC-01 Instructor overlap", demir, 3, List.of(a101, a102), "CONSTRAINT", "HC-01");
        clash("HC-02 Room overlap", kaya, 3, List.of(a101), "NO ROOM", "HC-02");
        clash("HC-03 Year-group overlap", kaya, 2, List.of(a101, a102), "CONSTRAINT", "HC-03");

        Session large = theory("CAP", 2, demir, 2, 55);
        unassigned("HC-05 Room capacity", large, List.of(a102), "NO ROOM", "HC-05");
        Session lab = new Course("LAB", "Lab only", 2, demir, 0, 2, 20).createSessions().get(0);
        unassigned("HC-06 Room type", lab, List.of(a101), "NO ROOM", "HC-06");

        List<TimeSlot> closed = new ArrayList<>();
        for (int day = 1; day <= 5; day++) {
            closed.add(new TimeSlot(day, 9, 8));
        }
        Room closedRoom = new Room("R1", "Classroom", 80, closed);
        unassigned("All candidates exhausted", theory("FULL", 2, demir, 1, 20),
                List.of(closedRoom), "NO ROOM", "HC-09");

        System.out.printf("Passed %d/%d checks.%n", passed, total);
        if (passed != total) {
            throw new AssertionError("One or more checkpoint checks failed.");
        }
    }

    private Session theory(String code, int year, Instructor teacher, int hours, int students) {
        return new Course(code, code, year, teacher, hours, 0, students).createSessions().get(0);
    }

    private SpecialRequest fixed(Session session, String interval) {
        return new SpecialRequest(session.getId(), "FIXED_TIME", interval, true);
    }

    private Scheduler generate(List<Session> sessions, List<Room> rooms, List<SpecialRequest> requests) {
        Timetable table = new Timetable();
        table.setSessions(sessions);
        Scheduler scheduler = new Scheduler(table, new ConstraintChecker(table, requests), rooms, requests);
        scheduler.generateTimetable();
        return scheduler;
    }

    // Two different courses must both start on Tuesday. Each case changes the shared resource.
    private void clash(String name, Instructor secondTeacher, int secondYear, List<Room> rooms,
                       String classification, String rule) {
        Session first = theory("A", 2, demir, 2, 20);
        Session second = theory("B", secondYear, secondTeacher, 2, 20);
        Scheduler result = generate(List.of(first, second), rooms,
                List.of(fixed(first, "2@09-11"), fixed(second, "2@09-11")));
        String reason = result.getFailures().getOrDefault(second, "no failure reported");
        boolean correct = first.isAssigned() && first.getAssignedSlot().sameInterval(new TimeSlot(2, 9, 2))
                && !second.isAssigned() && result.getFailures().size() == 1
                && reason.startsWith(classification + ":") && reason.contains(rule);
        record(name, correct, second.getId() + " | " + reason);
    }

    private void unassigned(String name, Session session, List<Room> rooms, String classification, String rule) {
        Scheduler result = generate(List.of(session), rooms, List.of());
        String reason = result.getFailures().getOrDefault(session, "no failure reported");
        boolean correct = !session.isAssigned() && result.getFailures().size() == 1
                && reason.startsWith(classification + ":") && reason.contains(rule);
        record(name, correct, session.getId() + " | " + reason);
    }

    private void record(String name, boolean correct, String actual) {
        total++;
        if (correct) {
            passed++;
        }
        System.out.printf("%s | %s | %s%n", correct ? "PASS" : "FAIL", name, actual);
    }
}
