import java.io.UncheckedIOException;
import java.util.*;

/** Runs the console menu for the timetable application. */
public class Main {
    private final Scanner input;
    private final ReportWriter reports = new ReportWriter();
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
        System.out.println("Team 19 | Code v4");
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
        } else if (choice >= 3 && choice <= 5) {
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
            }
        } else if (choice >= 6 && choice <= 8) {
            System.out.println("Option " + choice + " is still under development.");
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
