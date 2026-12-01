import java.util.*;

/** Holds the sessions used for all timetable operations. */
public class Timetable {
    private List<Session> sessions;

    public Timetable() {
        sessions = new ArrayList<>();
    }

    public List<Session> getSessions() {
        return Collections.unmodifiableList(sessions);
    }

    public void setSessions(List<Session> sessions) {
        this.sessions = new ArrayList<>(sessions);
    }

    public void assign(Session session, TimeSlot slot, Room room, ConstraintChecker checker) {
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
    }

    public void modifyAssignment(Session session, TimeSlot slot, Room room, ConstraintChecker checker) {
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
    }

    public void removeAssignment(Session session) {
        throw new UnsupportedOperationException("Planned feature: not implemented in Code v1.");
    }
}
