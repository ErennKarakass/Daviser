import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

/** Reads the input files used to build the timetable. */
public class FileDataReader {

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
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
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
        int capacity;
        try {
            capacity = Integer.parseInt(fields[2].strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid room capacity: " + fields[2].strip(), ex);
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Room capacity must be positive");
        }
        return new Room(id, type, capacity, parseSlots(fields[3]));
    }

    public List<SpecialRequest> loadRequests(String path, List<Session> sessions) {
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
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
