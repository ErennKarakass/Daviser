import java.util.*;

/** Assigns each session to the first time and room that meet every mandatory rule. */
public class Scheduler {
    private final Timetable timetable;
    private final ConstraintChecker checker;
    private final List<Room> rooms;
    private final List<SpecialRequest> requests;
    private final Map<Session, String> failures = new LinkedHashMap<>();
    private final List<String> warnings = new ArrayList<>();

    public Scheduler(Timetable timetable, ConstraintChecker checker, List<Room> rooms, List<SpecialRequest> requests) {
        this.timetable = timetable;
        this.checker = checker;
        this.rooms = new ArrayList<>(rooms);
        this.rooms.sort(Comparator.comparingInt(Room::getCapacity).thenComparing(Room::getId));
        this.requests = requests;
    }

    public void generateTimetable() {
        failures.clear();
        warnings.clear();
        for (Session session : timetable.getSessions()) {
            session.clearAssignment();
        }
        for (Session session : schedulingOrder()) {
            schedule(session);
        }
        for (Session session : timetable.getSessions()) {
            if (session.isAssigned()) {
                for (String warning : checker.checkSoft(session, session.getAssignedSlot(), session.getAssignedRoom())) {
                    warnings.add(session.getId() + " | " + warning);
                }
            }
        }
    }

    private List<Session> schedulingOrder() {
        List<Session> ordered = new ArrayList<>();
        List<Session> flexible = new ArrayList<>();
        for (Session session : timetable.getSessions()) {
            if (requiredValues(session, "FIXED_TIME").isEmpty()) {
                flexible.add(session);
            } else {
                ordered.add(session);
            }
        }
        ordered.sort(Comparator.comparing(Session::getId));
        flexible.sort(Comparator.comparing((Session s) -> s.getRequiredRoomType().equals("Laboratory"))
                .thenComparingInt(s -> s.getCourse().getYear())
                .thenComparing(Comparator.comparingInt(Session::getDuration).reversed())
                .thenComparing(Comparator.comparingInt((Session s) -> s.getCourse().getStudents()).reversed())
                .thenComparing(Session::getId));
        ordered.addAll(flexible);
        return ordered;
    }

    private Set<String> requiredValues(Session session, String type) {
        Set<String> values = new LinkedHashSet<>();
        for (SpecialRequest request : requests) {
            if (request.isMandatoryFor(session, type)) {
                values.add(request.getValue());
            }
        }
        return values;
    }

    private List<TimeSlot> candidates(Session session, Set<String> fixedTimes) {
        if (!fixedTimes.isEmpty()) {
            return List.of(TimeSlot.parse(fixedTimes.iterator().next()));
        }
        List<TimeSlot> slots = new ArrayList<>();
        int duration = session.getDuration();
        for (int day = 1; day <= 5; day++) {
            for (int start = 9; start <= 17 - duration; start++) {
                slots.add(new TimeSlot(day, start, duration));
            }
        }
        return slots;
    }

    private void schedule(Session session) {
        Set<String> fixedTimes = requiredValues(session, "FIXED_TIME");
        Set<String> fixedRooms = requiredValues(session, "SPECIFIC_ROOM");
        if (fixedTimes.size() > 1 || fixedRooms.size() > 1) {
            String detail = fixedTimes.size() > 1 ? "HC-08 conflicting fixed times " + fixedTimes
                    : "conflicting required rooms " + fixedRooms;
            failures.put(session, "CONSTRAINT: " + detail);
            return;
        }

        List<Room> permittedRooms = rooms.stream()
                .filter(room -> fixedRooms.isEmpty() || fixedRooms.contains(room.getId())).toList();
        List<Room> suitableRooms = permittedRooms.stream().filter(room -> room.isSuitableFor(session)).toList();
        Set<String> timeProblems = new LinkedHashSet<>();
        Set<String> roomProblems = new LinkedHashSet<>();
        boolean hasValidTime = false;
        for (TimeSlot slot : candidates(session, fixedTimes)) {
            List<String> timeIssues = checker.checkTime(session, slot);
            if (!timeIssues.isEmpty()) {
                timeProblems.addAll(timeIssues);
                continue;
            }
            hasValidTime = true;
            if (suitableRooms.isEmpty()) {
                break;
            }
            for (Room room : suitableRooms) {
                List<String> roomIssues = checker.checkRoom(session, slot, room);
                if (roomIssues.isEmpty()) {
                    timetable.assign(session, slot, room, checker);
                    return;
                }
                roomProblems.addAll(roomIssues);
            }
        }

        if (hasValidTime) {
            String need = session.getRequiredRoomType() + " with at least " + session.getCourse().getStudents() + " seats";
            if (!fixedRooms.isEmpty()) {
                need += " in required room " + fixedRooms.iterator().next();
            }
            String reason = suitableRooms.isEmpty() ? explainRoomInventory(session, permittedRooms)
                    : String.join("; ", roomProblems);
            failures.put(session, "NO ROOM: " + need + " (" + reason + ")");
        } else {
            failures.put(session, "CONSTRAINT: " + String.join("; ", timeProblems));
        }
    }

    private String explainRoomInventory(Session session, List<Room> permittedRooms) {
        if (permittedRooms.isEmpty()) {
            return "no eligible room listed";
        }
        String type = session.getRequiredRoomType();
        OptionalInt largest = permittedRooms.stream().filter(room -> room.getType().equals(type))
                .mapToInt(Room::getCapacity).max();
        if (largest.isEmpty()) {
            return "HC-06 no " + type + " among the permitted rooms";
        }
        return "HC-05 largest permitted " + type + " has " + largest.getAsInt() + " seats";
    }

    public Map<Session, String> getFailures() {
        return Collections.unmodifiableMap(failures);
    }

    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }
}
