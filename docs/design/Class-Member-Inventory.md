# Checkpoint 3 Class Member Inventory
Production classes; nested helper records listed separately.

## TimeSlot
```java
private int day;
private int startHour;
private int duration;
public TimeSlot(int day, int startHour, int duration);
public static TimeSlot parse(String text);
public boolean sameInterval(TimeSlot other);
public String toString();
public int getDay();
public int getStartHour();
public int getDuration();
public boolean overlapsWith(TimeSlot other);
```

## Instructor
```java
private String id;
private String name;
private List<TimeSlot> unavailableSlots;
private List<TimeSlot> preferredSlots;
public Instructor(String id, String name);
public Instructor(String id, String name, List<TimeSlot> unavailableSlots, List<TimeSlot> preferredSlots);
public String getId();
public String getName();
public boolean isAvailable(TimeSlot slot);
public boolean prefers(TimeSlot slot);
```

## Room
```java
private String id;
private String type;
private int capacity;
private List<TimeSlot> unavailableSlots;
public Room(String id, String type, int capacity);
public Room(String id, String type, int capacity, List<TimeSlot> unavailableSlots);
public String getId();
public String getType();
public int getCapacity();
public boolean isSuitableFor(Session session);
public boolean isAvailable(TimeSlot slot);
```

## Course
```java
private String code;
private String title;
private int year;
private Instructor instructor;
private int theoryHours;
private int labHours;
private int students;
public Course(String code, String title, int year, Instructor instructor, int theoryHours, int labHours, int students);
public String getCode();
public String getTitle();
public int getYear();
public Instructor getInstructor();
public int getStudents();
public List<Session> createSessions();
```

## Session
```java
private Course course;
private String type;
private int duration;
private TimeSlot assignedSlot;
private Room assignedRoom;
public Session(Course course, String type, int duration);
public String getId();
public Course getCourse();
public int getDuration();
public String getRequiredRoomType();
public boolean isAssigned();
public TimeSlot getAssignedSlot();
public Room getAssignedRoom();
public void setAssignment(TimeSlot slot, Room room);
public void clearAssignment();
```

## SpecialRequest
```java
private String sessionId;
private String requestType;
private String value;
private boolean mandatory;
public SpecialRequest(String sessionId, String requestType, String value, boolean mandatory);
public String getSessionId();
public String getRequestType();
public String getValue();
public boolean isMandatoryFor(Session session, String type);
public boolean isMandatory();
```

## FileDataReader
```java
private Set<String> knownRoomIds;
private final List<String> warnings;
public FileDataReader();
public Map<String, Instructor> loadInstructors(String path);
public List<String> getWarnings();
private void readRecords(String path, Consumer<String> addRecord);
private Instructor parseInstructor(String line);
private List<TimeSlot> parseSlots(String field);
public List<Course> loadCourses(String path, Map<String, Instructor> instructors);
private Course parseCourse(String line, Map<String, Instructor> instructors);
private int readInteger(String field, String label);
public List<Room> loadRooms(String path);
private Room parseRoom(String line);
public List<SpecialRequest> loadRequests(String path, List<Session> sessions);
private SpecialRequest parseRequest(String line, Map<String, Session> sessionsById);
```

## Timetable
```java
private List<Session> sessions;
public List<Session> getSessions();
public void setSessions(List<Session> sessions);
public void assign(Session session, TimeSlot slot, Room room, ConstraintChecker checker);
public void modifyAssignment(Session session, TimeSlot slot, Room room, ConstraintChecker checker);
public void removeAssignment(Session session);
private void requireSession(Session session);
```

## ConstraintChecker
```java
private final Timetable timetable;
private final List<SpecialRequest> requests;
public ConstraintChecker(Timetable timetable, List<SpecialRequest> requests);
public List<String> checkHard(Session session, TimeSlot slot, Room room);
List<String> checkTime(Session session, TimeSlot slot);
List<String> checkRoom(Session session, TimeSlot slot, Room room);
private List<String> preferenceWarnings(Session session, TimeSlot slot, Room room);
int preferenceMisses(Session session, TimeSlot slot, Room room);
int changeInGapHours(Session session, TimeSlot slot);
public List<String> previewMove(Session target, TimeSlot slot, Room room);
public List<String> checkSoft(Session session, TimeSlot slot, Room room);
```

## Scheduler
```java
private final Timetable timetable;
private final ConstraintChecker checker;
private final List<Room> rooms;
private final List<SpecialRequest> requests;
private final Map<Session, String> failures;
private final List<String> warnings;
private final Set<Session> removedByCoordinator;
public Scheduler(Timetable timetable, ConstraintChecker checker, List<Room> rooms, List<SpecialRequest> requests);
public void generateTimetable();
public void move(Session session, TimeSlot slot, Room room);
public void remove(Session session);
private void refreshReports();
private List<Session> schedulingOrder();
private Set<String> requiredValues(Session session, String type);
private List<TimeSlot> candidates(Session session, Set<String> fixedTimes);
private SearchResult search(Session session);
private String explainRoomInventory(Session session, List<Room> permittedRooms);
public Map<Session, String> getFailures();
public List<String> getWarnings();
private record Candidate(TimeSlot slot, Room room, int misses, int gapHours) {
private record SearchResult(Candidate candidate, String reason) {}
```

## ClassroomRequestGen
```java
public ClassroomRequestGen();
public String generateDraft(Session session, TimeSlot suggestedSlot);
public void saveToFile(String draft, String path);
```

## ReportWriter
```java
private static final String[] DAYS;
public ReportWriter();
public String renderYear(Timetable timetable, int year);
private void appendRow(StringBuilder out, String label, String[] cells, int width);
public String renderScheduled(Timetable timetable);
private List<Session> scheduled(Timetable timetable);
private void appendSessions(StringBuilder out, List<Session> sessions);
public String renderProblems(Scheduler scheduler);
public void saveAll(Timetable timetable, Scheduler scheduler, String directory);
public void saveAll(Timetable timetable, Scheduler scheduler, String directory, List<String> inputWarnings);
private static String csvField(String value);
```

## Main
```java
private final Scanner input;
private final ReportWriter reports;
private final ClassroomRequestGen requestGen;
private Scheduler scheduler;
private Dataset dataset;
public Main();
public static void main(String[] args);
private void printMenu();
private void handleChoice(int choice);
private void showYear();
private void modifyAssignment();
private void generateRoomRequestEmails();
private TimeSlot findFirstAvailableTime(Session session);
private void saveReports();
private Dataset loadData();
private record Dataset(Map<String, Instructor> instructors, List<Room> rooms, List<Course> courses,
```