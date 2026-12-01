# Department Course Timetable Management System

SENG 271 Team 19: a Java console project for automatically creating department weekly timetables. **Code v4** loads the four input files, generates a timetable, displays weekly results by year and explains unassigned sessions.

## Team
| Name | GitHub |
| --- | --- |
| Eren KARAKAŞ | @ErennKarakass |
| Semih Mertcan İÇYER | @semihicyer |

## Requirements
JDK 21 (proposed common baseline) or JDK 25. Both members must use the same major version. No external Java libraries.

## Run in IntelliJ
Open the repository folder in IntelliJ IDEA and set the Project SDK to JDK 21 or 25. Mark `src` as Sources Root. Run `Main.main` with the repository root as the working directory. Enter `1` to load data and `2` to generate the timetable. Enter `3` and then `2` to see Year 2. Enter `4` for all scheduled sessions, `5` for unassigned sessions and warnings, and `0` to exit.

## Compile and run from the repository root
```bash
javac -d out src/*.java
java -cp out Main
```
The instructor also requests a terminal run by each member. No IDE files are needed in Git.

## Current behavior
For the included files, option 2 places SENG201-T in A101 on Tuesday from 09:00 to 12:00. SENG201-L needs a laboratory for 55 students. The largest available laboratory seats 50, so the program lists the lab as unscheduled with the reason `NO ROOM`. Running option 2 again recomputes the assignments.

The scheduler handles mandatory fixed times before flexible sessions. It tries each permitted time and room, checking instructor, room and year-group clashes, working hours, capacity, room type, availability and mandatory requests. It reports a reason for each unassigned session.

## Checkpoint 2 tests

Run `Checkpoint2Tests.main` in IntelliJ, or run `java -cp out Checkpoint2Tests` after compiling. The test driver constructs seven small cases in memory and prints their actual decisions. The last line of a successful run is `Passed 7/7 checks.` The main application reads the four files under `data/`.

## Menu
| Option | Feature |
| --- | --- |
| 1 | Load data |
| 2 | Generate timetable |
| 3 | View year timetable |
| 4 | View all scheduled sessions |
| 5 | View unassigned sessions / warnings |
| 6 | Modify or remove assignment |
| 7 | Generate and save room-request draft |
| 8 | Save timetables/reports |
| 0 | Exit |

## Input / output

Option 1 reads these UTF-8 files from the repository root.
- data/courses.csv
- data/instructors.txt
- data/rooms.csv
- data/constraints.txt

SRS Section 5 describes the file formats. Invalid rows are skipped with their line number and reason. A missing file preserves the last complete dataset.
Future output files will be stored under output/.
Room-request messages will be saved as text drafts.

## Documents

- [SRS v2](docs/requirements/SRS-v2.pdf)
- [SDD v2](docs/design/SDD-v2.pdf)
- [Class diagram](docs/design/class-diagram.png)
- [Scheduling flowchart](docs/design/scheduling-flowchart.png)
- [Class member inventory](docs/design/Class-Member-Inventory.md)
- [Team agreement](docs/team-agreement.md)
- [Checkpoint 1 report](docs/checkpoints/Checkpoint-1-Report.pdf)

## Checkpoint 1 history

The Code v1 Java skeleton, SRS v2, SDD v2 and README
have been uploaded to the repository.
Both team members have commits in the repository.

Semih ran Main in IntelliJ IDEA using JDK 21 on macOS.
The menu appeared, option 1 displayed the expected
not-implemented message, invalid input was rejected,
and option 0 exited with "Goodbye."

Eren's local run and terminal runs by both members
remain to be verified.
Code v1 is published: [Release notes](https://github.com/ErennKarakass/Daviser/releases/tag/code-v1).

## Limitations

Options 1–5 work. The year view covers Monday to Friday in one-hour rows. Option 5 shows the reasons sessions were left out, warnings about the final placements, and any skipped input records. Preference-based candidate ranking, manual changes, classroom-request drafts and file export are planned for later versions. First-fit placement can leave a session unscheduled even when a different arrangement could fit it.

## AI use

ChatGPT (Codex) assisted with document revision, design,
Java skeleton generation, input readers, scheduling and report code, and test cases run in the assistant
environment. These checks are separate from student
testing. Both team members are responsible for reviewing,
understanding and validating the submitted work.
