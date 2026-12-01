import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

/** Reads the input files used to build the timetable. */
public class FileDataReader {
    private Set<String> knownRoomIds = Set.of();

    public FileDataReader() {

    }

    public Map<String, Instructor> loadInstructors(String path) {
        Map<String, Instructor> instructors = new LinkedHashMap<>();
        readRecords(path, line -> {
            Instructor instructor = parseInstructor(line);
            if (instructors.containsKey(instructor.getId())) {
                throw new IllegalArgumentException("Duplicate instructor ID " + instructor.getId());
            }
            instructors.put(instructor.getId(), instructor);
        });
        return instructors;
    }

    private void readRecords(String path, Consumer<String> addRecord) {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(path));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read " + path, ex);
        }

        int loaded = 0;
        int skipped = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                addRecord.accept(line);
                loaded++;
            } catch (IllegalArgumentException ex) {
                skipped++;
                System.out.printf("%s, line %d: %s. Record skipped.%n", path, i + 1, ex.getMessage());
            }
        }
        System.out.printf("%s: %d loaded, %d skipped.%n", path, loaded, skipped);
    }

    private Instructor parseInstructor(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected four instructor fields");
        }
        String id = fields[0].strip();
        String name = fields[1].strip();
        if (id.isEmpty() || name.isEmpty()) {
            throw new IllegalArgumentException("Missing instructor ID or name");
        }
        if (name.contains("\"") || name.contains(",")) {
            throw new IllegalArgumentException("Unexpected delimiter or quote in instructor name");
        }
        return new Instructor(id, name, parseSlots(fields[2]), parseSlots(fields[3]));
    }

    private List<TimeSlot> parseSlots(String field) {
        List<TimeSlot> slots = new ArrayList<>();
        if (field.strip().equals("-")) {
            return slots;
        }
        for (String value : field.split("\\|", -1)) {
            slots.add(parseTimeSlot(value.strip()));
        }
        return slots;
    }

    public List<Course> loadCourses(String path, Map<String, Instructor> instructors) {
        Map<String, Course> courses = new LinkedHashMap<>();
        readRecords(path, line -> {
            Course course = parseCourse(line, instructors);
            if (courses.containsKey(course.getCode())) {
                throw new IllegalArgumentException("Duplicate course code " + course.getCode());
            }
            courses.put(course.getCode(), course);
        });
        return new ArrayList<>(courses.values());
    }

    private Course parseCourse(String line, Map<String, Instructor> instructors) {
        String[] fields = line.split(",", -1);
        if (fields.length != 7) {
            throw new IllegalArgumentException("Expected seven course fields");
        }
        String code = fields[0].strip();
        String title = fields[1].strip();
        if (code.isEmpty() || title.isEmpty()) {
            throw new IllegalArgumentException("Missing course code or title");
        }
        if (title.contains("\"") || title.contains(";")) {
            throw new IllegalArgumentException("Unexpected delimiter or quote in course title");
        }

        String instructorId = fields[3].strip();
        Instructor instructor = instructors.get(instructorId);
        if (instructor == null) {
            throw new IllegalArgumentException("Unknown instructor ID: " + instructorId);
        }

        int year = readInteger(fields[2], "year");
        int theoryHours = readInteger(fields[4], "theory hours");
        int labHours = readInteger(fields[5], "lab hours");
        int students = readInteger(fields[6], "student count");
        if (year < 1 || year > 4) {
            throw new IllegalArgumentException("Course year must be between 1 and 4");
        }
        if (theoryHours < 0 || theoryHours > 8 || labHours < 0 || labHours > 8) {
            throw new IllegalArgumentException("Theory and lab hours must each be between 0 and 8");
        }
        if (theoryHours == 0 && labHours == 0) {
            throw new IllegalArgumentException("A course needs a theory or lab session");
        }
        if (students < 1) {
            throw new IllegalArgumentException("Student count must be positive");
        }
        return new Course(code, title, year, instructor, theoryHours, labHours, students);
    }

    private int readInteger(String field, String label) {
        String value = field.strip();
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid " + label + ": " + value, ex);
        }
    }

    public List<Room> loadRooms(String path) {
        Map<String, Room> rooms = new LinkedHashMap<>();
        readRecords(path, line -> {
            Room room = parseRoom(line);
            if (rooms.containsKey(room.getId())) {
                throw new IllegalArgumentException("Duplicate room ID " + room.getId());
            }
            rooms.put(room.getId(), room);
        });
        knownRoomIds = Set.copyOf(rooms.keySet());
        return new ArrayList<>(rooms.values());
    }

    private Room parseRoom(String line) {
        String[] fields = line.split(",", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected four room fields");
        }
        String id = fields[0].strip();
        String type = fields[1].strip();
        if (id.isEmpty()) {
            throw new IllegalArgumentException("Missing room ID");
        }
        if (!type.equals("Classroom") && !type.equals("Laboratory")) {
            throw new IllegalArgumentException("Unknown room type: " + type);
        }
        int capacity = readInteger(fields[2], "room capacity");
        if (capacity < 1) {
            throw new IllegalArgumentException("Room capacity must be positive");
        }
        return new Room(id, type, capacity, parseSlots(fields[3]));
    }

    /** Room requests use the IDs from the most recent successful loadRooms call. */
    public List<SpecialRequest> loadRequests(String path, List<Session> sessions) {
        Map<String, Session> sessionsById = new HashMap<>();
        for (Session session : sessions) {
            sessionsById.put(session.getId(), session);
        }
        List<SpecialRequest> requests = new ArrayList<>();
        readRecords(path, line -> requests.add(parseRequest(line, sessionsById)));
        return requests;
    }

    private SpecialRequest parseRequest(String line, Map<String, Session> sessionsById) {
        String[] fields = line.split(";", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected four request fields");
        }
        String sessionId = fields[0].strip();
        String type = fields[1].strip();
        String value = fields[2].strip();
        String flag = fields[3].strip();
        Session session = sessionsById.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Unknown session ID: " + sessionId);
        }
        if (!flag.equals("true") && !flag.equals("false")) {
            throw new IllegalArgumentException("Mandatory flag must be true or false");
        }
        boolean mandatory = Boolean.parseBoolean(flag);
        switch (type) {
            case "FIXED_TIME" -> {
                if (parseTimeSlot(value).getDuration() != session.getDuration()) {
                    throw new IllegalArgumentException("Fixed interval must match the session duration");
                }
            }
            case "SPECIFIC_ROOM" -> {
                if (!knownRoomIds.contains(value)) {
                    throw new IllegalArgumentException("Unknown room ID: " + value);
                }
            }
            case "LAB_BEFORE_THEORY" -> {
                if (!sessionId.endsWith("-L") || !value.equals("ALLOW") || mandatory) {
                    throw new IllegalArgumentException("Lab-before-theory requires a lab session, ALLOW and false");
                }
            }
            default -> throw new IllegalArgumentException("Unknown request type: " + type);
        }
        return new SpecialRequest(sessionId, type, value, mandatory);
    }

    private TimeSlot parseTimeSlot(String text) {
        if (!text.matches("[1-5]@[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException("Invalid time slot: " + text);
        }

        String[] parts = text.split("[@-]");
        int day = Integer.parseInt(parts[0]);
        int start = Integer.parseInt(parts[1]);
        int end = Integer.parseInt(parts[2]);

        return new TimeSlot(day, start, end - start);
    }
}
