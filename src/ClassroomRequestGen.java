import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Creates and saves text-only room requests for confirmed room-shortage cases. */
public class ClassroomRequestGen {

    public ClassroomRequestGen() {
    }

    public String generateDraft(Session session, TimeSlot suggestedSlot) {
        Course course = session.getCourse();
        Instructor instructor = course.getInstructor();
        String slotText = (suggestedSlot != null)
                ? suggestedSlot.toString()
                : "To be arranged (Monday-Friday, 09:00-17:00, " + session.getDuration() + " consecutive hours)";

        StringBuilder sb = new StringBuilder();
        sb.append("Subject: Additional ").append(session.getRequiredRoomType())
                .append(" Request for ").append(session.getId()).append("\n");
        sb.append("To: Student Affairs / Classroom Allocation Office\n");
        sb.append("From: Software Engineering Department (Team 19 Timetable System)\n\n");
        sb.append("Dear Office Staff,\n\n");
        sb.append("Due to room capacity or type constraints, the following session could not be ")
                .append("scheduled in the available departmental rooms:\n\n");
        sb.append("- Session ID       : ").append(session.getId()).append("\n");
        sb.append("- Course           : ").append(course.getCode()).append(" - ").append(course.getTitle()).append("\n");
        sb.append("- Year Group       : Year ").append(course.getYear()).append("\n");
        sb.append("- Instructor       : ").append(instructor.getName()).append(" (").append(instructor.getId()).append(")\n");
        sb.append("- Required Room    : ").append(session.getRequiredRoomType()).append("\n");
        sb.append("- Minimum Capacity : ").append(course.getStudents()).append(" students\n");
        sb.append("- Duration         : ").append(session.getDuration()).append(" consecutive hour(s)\n");
        sb.append("- Suggested Slot   : ").append(slotText).append("\n\n");
        sb.append("We kindly request the allocation of a suitable room meeting the requirements above.\n\n");
        sb.append("Best regards,\n");
        sb.append("Department Course Timetable Management System\n");
        return sb.toString();
    }

    public void saveToFile(String draft, String path) {
        Path filePath = Path.of(path);
        try {
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            Files.writeString(filePath, draft);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save classroom request to " + path + ": " + ex.getMessage(), ex);
        }
    }
}