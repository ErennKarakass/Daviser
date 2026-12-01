import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Reads the input files used to build the timetable. */
public class FileDataReader {

    public FileDataReader() {

    }

    public Map<String, Instructor> loadInstructors(String path) {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(path));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot read " + path, ex);
        }

        Map<String, Instructor> instructors = new LinkedHashMap<>();
        int skipped = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                Instructor instructor = parseInstructor(line);
                if (instructors.containsKey(instructor.getId())) {
                    throw new IllegalArgumentException("Duplicate instructor ID " + instructor.getId());
                }
                instructors.put(instructor.getId(), instructor);
            } catch (IllegalArgumentException ex) {
                skipped++;
                System.out.printf("%s, line %d: %s. Record skipped.%n", path, i + 1, ex.getMessage());
            }
        }
        System.out.printf("%s: %d loaded, %d skipped.%n", path, instructors.size(), skipped);
        return instructors;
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
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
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
