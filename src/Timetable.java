import java.util.*;

/** Owns the teaching blocks and validates changes before updating an assignment. */
public class Timetable {
    private List<Session> sessions = new ArrayList<>();

    public List<Session> getSessions() {
        return Collections.unmodifiableList(sessions);
    }

    public void setSessions(List<Session> sessions) {
        this.sessions = new ArrayList<>(sessions);
    }

    public void assign(Session session, TimeSlot slot, Room room, ConstraintChecker checker) {
        if (session.isAssigned()) {
            throw new IllegalArgumentException("The session already has an assignment.");
        }
        modifyAssignment(session, slot, room, checker);
    }

    public void modifyAssignment(Session session, TimeSlot slot, Room room, ConstraintChecker checker) {
        requireSession(session);
        List<String> problems = checker.checkHard(session, slot, room);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", problems));
        }
        session.setAssignment(slot, room);
    }

    public void removeAssignment(Session session) {
        requireSession(session);
        session.clearAssignment();
    }

    private void requireSession(Session session) {
        if (!sessions.contains(session)) {
            throw new IllegalArgumentException("Select a session from this timetable.");
        }
    }
}
