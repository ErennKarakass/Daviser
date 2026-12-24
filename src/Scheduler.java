import java.util.*;

/** Ranks feasible placements by unmet preferences, then by additional gaps in the year timetable. */
public class Scheduler {
    private final Timetable timetable;
    private final ConstraintChecker checker;
    private final List<Room> rooms;
    private final List<SpecialRequest> requests;
    private final Map<Session, String> failures = new LinkedHashMap<>();
    private final List<String> warnings = new ArrayList<>();

    private final Set<Session> removedByCoordinator = new HashSet<>();

    private record Candidate(TimeSlot slot, Room room, int misses, int gapHours) {
        boolean betterThan(Candidate other) {
            return other == null || misses < other.misses || (misses == other.misses && gapHours < other.gapHours);
        }
    }

    private record SearchResult(Candidate candidate, String reason) {}

    public Scheduler(Timetable timetable, ConstraintChecker checker, List<Room> rooms, List<SpecialRequest> requests) {
        this.timetable = timetable;
        this.checker = checker;
        this.rooms = new ArrayList<>(rooms);
        this.rooms.sort(Comparator.comparingInt(Room::getCapacity).thenComparing(Room::getId));
        this.requests = requests;
    }

    public void generateTimetable() {
        removedByCoordinator.clear();
        for (Session session : timetable.getSessions()) {
            session.clearAssignment();
        }
        for (Session session : schedulingOrder()) {
            Candidate best = search(session).candidate();
            if (best != null) timetable.assign(session, best.slot(), best.room(), checker);
        }
        refreshReports();
    }

    public void move(Session session, TimeSlot slot, Room room) {
        timetable.modifyAssignment(session, slot, room, checker);
        removedByCoordinator.remove(session);
        refreshReports();
    }

    public void remove(Session session) {
        timetable.removeAssignment(session);
        removedByCoordinator.add(session);
        refreshReports();
    }

    private void refreshReports() {
        failures.clear();
        warnings.clear();
        for (Session session : timetable.getSessions()) {
            if (session.isAssigned()) {
                for (String warning : checker.checkSoft(session, session.getAssignedSlot(), session.getAssignedRoom())) {
                    warnings.add(session.getId() + " | " + warning);
                }
            } else if (removedByCoordinator.contains(session)) {
                failures.put(session, "MANUAL: removed by coordinator");
            } else {
                SearchResult now = search(session);
                failures.put(session, now.candidate() == null ? now.reason()
                        : "AVAILABLE: a valid placement is now free; use option 6 or regenerate");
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

    private SearchResult search(Session session) {
        Set<String> fixedTimes = requiredValues(session, "FIXED_TIME");
        Set<String> fixedRooms = requiredValues(session, "SPECIFIC_ROOM");
        if (fixedTimes.size() > 1 || fixedRooms.size() > 1) {
            String detail = fixedTimes.size() > 1 ? "HC-08 conflicting fixed times " + fixedTimes
                    : "conflicting required rooms " + fixedRooms;
            return new SearchResult(null, "CONSTRAINT: " + detail);
        }

        List<Room> permittedRooms = rooms.stream()
                .filter(room -> fixedRooms.isEmpty() || fixedRooms.contains(room.getId())).toList();
        List<Room> suitableRooms = permittedRooms.stream().filter(room -> room.isSuitableFor(session)).toList();
        Set<String> timeProblems = new LinkedHashSet<>();
        Set<String> roomProblems = new LinkedHashSet<>();
        boolean hasValidTime = false;
        Candidate best = null;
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
                    Candidate candidate = new Candidate(slot, room, checker.preferenceMisses(session, slot, room),
                            checker.changeInGapHours(session, slot));
                    if (candidate.betterThan(best)) best = candidate;
                }
                roomProblems.addAll(roomIssues);
            }
        }

        if (best != null) return new SearchResult(best, "");
        if (hasValidTime) {
            String need = session.getRequiredRoomType() + " with at least " + session.getCourse().getStudents() + " seats";
            if (!fixedRooms.isEmpty()) {
                need += " in required room " + fixedRooms.iterator().next();
            }
            String reason = suitableRooms.isEmpty() ? explainRoomInventory(session, permittedRooms)
                    : String.join("; ", roomProblems);
            return new SearchResult(null, "NO ROOM: " + need + " (" + reason + ")");
        } else {
            return new SearchResult(null, "CONSTRAINT: " + String.join("; ", timeProblems));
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
