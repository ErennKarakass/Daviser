import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.*;

/** Runs the console menu for the timetable application. */
public class Main {
    private final Scanner input;
    private final ReportWriter reports = new ReportWriter();
    private final ClassroomRequestGen requestGen = new ClassroomRequestGen();
    private Scheduler scheduler;
    private Dataset dataset;

    private record Dataset(Map<String, Instructor> instructors, List<Room> rooms, List<Course> courses,
                           Timetable timetable, List<SpecialRequest> requests, List<String> inputWarnings) {}

    public Main() {
        input = new Scanner(System.in);
    }

    public static void main(String[] args) {
        Main app = new Main();
        while (true) {
            app.printMenu();
            if (!app.input.hasNextLine()) { System.out.println("Input closed. Goodbye."); break; }
            String line = app.input.nextLine().trim();
            try {
                int choice = Integer.parseInt(line);
                if (choice == 0) { System.out.println("Goodbye."); break; }
                app.handleChoice(choice);
            } catch (NumberFormatException ex) {
                System.out.println("Please enter a number from the menu.");
            }
        }
    }

    private void printMenu() {
        System.out.println("\nDEPARTMENT COURSE TIMETABLE MANAGEMENT SYSTEM");
        System.out.println("Team 19 | Checkpoint 3 (Final Release)");
        System.out.println("1. Load instructor, room, course and constraint data");
        System.out.println("2. Generate timetable automatically");
        System.out.println("3. View timetable by year group");
        System.out.println("4. View all scheduled sessions");
        System.out.println("5. View unscheduled sessions and warnings");
        System.out.println("6. Modify / remove an assignment");
        System.out.println("7. Generate classroom request email");
        System.out.println("8. Save timetable and reports");
        System.out.println("0. Exit");
        System.out.print("Select an option: ");
    }

    private void handleChoice(int choice) {
        if (choice == 1) {
            try {
                dataset = loadData();
                scheduler = null;
                System.out.printf("Dataset ready. Teaching blocks: %d. Scheduling requests: %d.%n",
                        dataset.timetable().getSessions().size(), dataset.requests().size());
            } catch (UncheckedIOException ex) {
                System.out.println(ex.getMessage());
                System.out.println(dataset == null ? "No dataset loaded." : "Keeping the previous dataset.");
            }
        } else if (choice == 2) {
            if (dataset == null) {
                System.out.println("Load data with option 1 first.");
                return;
            }
            Timetable timetable = dataset.timetable();
            ConstraintChecker checker = new ConstraintChecker(timetable, dataset.requests());
            scheduler = new Scheduler(timetable, checker, dataset.rooms(), dataset.requests());
            scheduler.generateTimetable();
            for (Session session : timetable.getSessions()) {
                if (session.isAssigned()) {
                    System.out.printf("%s | %s | %s%n", session.getId(), session.getAssignedSlot(),
                            session.getAssignedRoom().getId());
                }
            }
            scheduler.getFailures().forEach((session, reason) ->
                    System.out.printf("%s | %s%n", session.getId(), reason));
            int unscheduled = scheduler.getFailures().size();
            System.out.printf("Scheduled: %d. Unscheduled: %d.%n", timetable.getSessions().size() - unscheduled,
                    unscheduled);
        } else if (choice >= 3 && choice <= 8) {
            if (scheduler == null) {
                System.out.println("Load data with option 1 and generate a timetable with option 2 first.");
                return;
            }
            switch (choice) {
                case 3 -> showYear();
                case 4 -> System.out.print(reports.renderScheduled(dataset.timetable()));
                case 5 -> {
                    System.out.print(reports.renderProblems(scheduler));
                    for (String warning : dataset.inputWarnings()) {
                        System.out.println("Input warning | " + warning);
                    }
                }
                case 6 -> modifyAssignment();
                case 7 -> generateRoomRequestEmails();
                case 8 -> saveReports();
            }
        } else {
            System.out.println("Unknown option. Choose 0-8.");
        }
    }

    private void showYear() {
        System.out.print("Select year group (1-4): ");
        if (!input.hasNextLine()) {
            return;
        }
        String year = input.nextLine().strip();
        if (!year.matches("[1-4]")) {
            System.out.println("Choose a year from 1 to 4.");
            return;
        }
        System.out.print(reports.renderYear(dataset.timetable(), Integer.parseInt(year)));
    }

    private void modifyAssignment() {
        Timetable timetable = dataset.timetable();
        System.out.println("Available sessions:");
        for (Session s : timetable.getSessions()) {
            String status = s.isAssigned()
                    ? s.getAssignedSlot() + " | " + s.getAssignedRoom().getId()
                    : "UNSCHEDULED";
            System.out.printf("  %s (%d h, %s) -> %s%n",
                    s.getId(), s.getDuration(), s.getRequiredRoomType(), status);
        }

        System.out.print("Enter session ID to modify/remove: ");
        if (!input.hasNextLine()) return;
        String sessionId = input.nextLine().strip();
        Session target = timetable.getSessions().stream()
                .filter(s -> s.getId().equalsIgnoreCase(sessionId))
                .findFirst().orElse(null);

        if (target == null) {
            System.out.println("Session not found: " + sessionId);
            return;
        }

        System.out.print("Choose action (M = Move/Assign, R = Remove): ");
        if (!input.hasNextLine()) return;
        String action = input.nextLine().strip().toUpperCase(Locale.ROOT);

        if (action.equals("R")) {
            if (!target.isAssigned()) {
                System.out.println(target.getId() + " is already unscheduled.");
            } else {
                scheduler.remove(target);
                System.out.println(target.getId() + " removed from the timetable.");
            }
            return;
        }

        if (!action.equals("M")) {
            System.out.println("Invalid action. Use M or R.");
            return;
        }

        System.out.print("Enter new time slot (format day@start-end, e.g. 2@09-12): ");
        if (!input.hasNextLine()) return;
        String slotInput = input.nextLine().strip();
        TimeSlot newSlot;
        try {
            newSlot = TimeSlot.parse(slotInput);
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid time slot: " + ex.getMessage());
            return;
        }

        System.out.print("Enter new room ID (e.g. A101): ");
        if (!input.hasNextLine()) return;
        String roomId = input.nextLine().strip();
        Room newRoom = dataset.rooms().stream()
                .filter(r -> r.getId().equalsIgnoreCase(roomId))
                .findFirst().orElse(null);

        if (newRoom == null) {
            System.out.println("Room not found: " + roomId);
            return;
        }

        ConstraintChecker checker = new ConstraintChecker(timetable, dataset.requests());
        List<String> hardProblems = checker.checkHard(target, newSlot, newRoom);
        if (!hardProblems.isEmpty()) {
            System.out.println("Move rejected due to hard constraint violations:");
            for (String p : hardProblems) {
                System.out.println("  - " + p);
            }
            return;
        }

        List<String> softWarnings = checker.previewMove(target, newSlot, newRoom);
        if (!softWarnings.isEmpty()) {
            softWarnings.forEach(w -> System.out.println("Preference warning: " + w));
            System.out.print("Accept this move? (y/n): ");
            if (!input.hasNextLine() || !input.nextLine().strip().equalsIgnoreCase("y")) {
                System.out.println("Move cancelled.");
                return;
            }
        }
        scheduler.move(target, newSlot, newRoom);
        System.out.printf("Updated: %s -> %s | %s%n", target.getId(), newSlot, newRoom.getId());
    }

    private void generateRoomRequestEmails() {
        List<Session> shortages = scheduler.getFailures().entrySet().stream()
                .filter(entry -> entry.getValue().startsWith("NO ROOM:"))
                .map(Map.Entry::getKey).toList();
        if (shortages.isEmpty()) {
            System.out.println("No current room shortage.");
            return;
        }
        System.out.println("Sessions needing a room:");
        for (Session session : shortages) System.out.println("  " + session.getId());
        System.out.print("Session ID for the draft (Enter = first): ");
        if (!input.hasNextLine()) return;
        String id = input.nextLine().strip();
        Session selected = id.isEmpty() ? shortages.get(0) : shortages.stream()
                .filter(s -> s.getId().equalsIgnoreCase(id)).findFirst().orElse(null);
        if (selected == null) {
            System.out.println("Choose a session from the room-shortage list.");
            return;
        }
        String draft = requestGen.generateDraft(selected, findFirstAvailableTime(selected));
        System.out.println(draft);
        String defaultName = "request_" + selected.getId().replaceAll("[^A-Za-z0-9_-]", "_") + ".txt";
        System.out.print("Save under output/ (Enter = " + defaultName + ", 0 = cancel): ");
        if (!input.hasNextLine()) return;
        String name = input.nextLine().strip();
        if (name.equals("0")) return;
        if (name.isEmpty()) name = defaultName;
        if (!name.matches("[A-Za-z0-9_-][A-Za-z0-9._-]*[.]txt")) {
            System.out.println("Enter a .txt filename using letters, digits, hyphens or underscores.");
            return;
        }
        String path = Path.of("output", name).toString();
        try {
            requestGen.saveToFile(draft, path);
            System.out.println("Draft saved to " + path);
        } catch (IllegalStateException ex) {
            System.out.println(ex.getMessage());
        }
    }

    private TimeSlot findFirstAvailableTime(Session session) {
        ConstraintChecker checker = new ConstraintChecker(dataset.timetable(), dataset.requests());
        int duration = session.getDuration();
        for (int day = 1; day <= 5; day++) {
            for (int start = 9; start <= 17 - duration; start++) {
                TimeSlot candidate = new TimeSlot(day, start, duration);
                if (checker.checkTime(session, candidate).isEmpty()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private void saveReports() {
        try {
            reports.saveAll(dataset.timetable(), scheduler, "output", dataset.inputWarnings());
        } catch (IllegalStateException ex) {
            System.out.println(ex.getMessage());
        }
    }

    private Dataset loadData() {
        FileDataReader reader = new FileDataReader();
        Map<String, Instructor> instructors = reader.loadInstructors("data/instructors.txt");
        for (Instructor instructor : instructors.values()) {
            System.out.println(instructor.getId() + " - " + instructor.getName());
        }

        List<Room> rooms = reader.loadRooms("data/rooms.csv");
        for (Room room : rooms) {
            System.out.printf("%s - %s, %d seats%n", room.getId(), room.getType(), room.getCapacity());
        }

        List<Course> courses = reader.loadCourses("data/courses.csv", instructors);
        List<Session> sessions = new ArrayList<>();
        for (Course course : courses) {
            Instructor teacher = course.getInstructor();
            System.out.printf("%s - %s - %s (%s)%n", course.getCode(), course.getTitle(),
                    teacher.getName(), teacher.getId());
            for (Session session : course.createSessions()) {
                sessions.add(session);
                System.out.printf("  %s: %d h%n", session.getId(), session.getDuration());
            }
        }

        List<SpecialRequest> requests = reader.loadRequests("data/constraints.txt", sessions);
        for (SpecialRequest request : requests) {
            System.out.printf("%s - %s %s (%s)%n", request.getSessionId(), request.getRequestType(),
                    request.getValue(), request.isMandatory() ? "mandatory" : "preferred");
        }

        Timetable timetable = new Timetable();
        timetable.setSessions(sessions);
        return new Dataset(instructors, rooms, courses, timetable, requests, reader.getWarnings());
    }
}