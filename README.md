# Department Course Timetable Management System

SENG 271 - Team 19 - Checkpoint 3 (Final Release)

A Java console application for automatically generating and managing weekly department course timetables.

## Team

| Name | GitHub |
| --- | --- |
| Eren KARAKAŞ | @ErennKarakass |
| Semih Mertcan İÇYER | @semihicyer |

## Demo Video

Watch our final demo video here: 
[SENG 271 - Department Course Timetable Management System (Final Demo)](https://youtu.be/aFjRVplvvq0)

## Requirements

- JDK 21 or JDK 25
- IntelliJ IDEA or terminal
- No external Java libraries

## How to Run

Open the project in IntelliJ IDEA.
Mark the src folder as Sources Root.
Run Main.java.

Alternatively, run these commands from the repository root:

```bash
javac -d out src/*.java
java -cp out Main
```

## Menu Options

| Option | Feature |
| --- | --- |
| 1 | Load input data |
| 2 | Generate timetable automatically |
| 3 | View timetable by year group |
| 4 | View all scheduled sessions |
| 5 | View unscheduled sessions and warnings |
| 6 | Modify or remove an assignment |
| 7 | Generate classroom request email |
| 8 | Save timetable and reports |
| 0 | Exit |

## Scheduling Algorithm

The scheduler processes fixed-time sessions before flexible sessions. It checks room capacity, room type, instructor availability, time conflicts, year-group conflicts and mandatory requests.

Sessions that cannot be assigned are reported with their failure reasons.

## Sample Results

- Total sessions: 10
- Scheduled sessions: 7
- Unscheduled sessions: 3
- Scheduling warnings: 0

Two laboratory sessions could not be scheduled because of insufficient room capacity. One theory session could not be scheduled because of instructor availability.

## Testing

The application was tested for:

- Input data loading
- Automatic timetable generation
- Weekly timetable display
- Unscheduled session reporting
- Manual timetable modification
- Conflict detection and rejection
- Session removal
- Classroom request generation
- Report export

The Checkpoint2Tests class contains seven automated scheduling checks.

## Documentation

Project reports, requirements, design diagrams and testing documents are available in the docs folder.

## Limitations

The application uses a first-fit scheduling algorithm. It does not guarantee a globally optimal timetable.

The application uses a console interface. Classroom request emails are generated as drafts rather than sent automatically.

## AI Use

ChatGPT (Codex) assisted with documentation, design, Java implementation and testing. Assistant-environment checks are separate from student testing. Team members are responsible for reviewing and validating the submitted work.
