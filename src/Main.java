import java.io.UncheckedIOException;
import java.util.*;

/** Runs the console menu for the timetable application. */
public class Main {
    private Scanner input;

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
        System.out.println("Team 19 | Code v2 in progress");
        System.out.println("1. Load instructor, room and course data");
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
                for (Course course : courses) {
                    Instructor teacher = course.getInstructor();
                    System.out.printf("%s - %s - %s (%s)%n", course.getCode(), course.getTitle(),
                            teacher.getName(), teacher.getId());
                    for (Session session : course.createSessions()) {
                        System.out.printf("  %s: %d h%n", session.getId(), session.getDuration());
                    }
                }
            } catch (UncheckedIOException ex) {
                System.out.println(ex.getMessage());
            }
        } else if (choice >= 2 && choice <= 8) {
            System.out.println("Option " + choice + " is still under development.");
        } else {
            System.out.println("Unknown option. Choose 0-8.");
        }
    }
}
