# Checkpoint 3 Test Results

**Project:** Department Course Timetable Management System  
**Team:** 19  
**Test Date:** 24 December 2026  
**Tester:** Semih Mertcan İçyer  
**Environment:** IntelliJ IDEA, macOS

## Manual Tests

| ID | Test Scenario | Actual Result | Status |
|---|---|---|---|
| TC01 | Load input files | Data loaded successfully. | PASS |
| TC02 | Generate timetable | 7 sessions scheduled and 3 unscheduled. | PASS |
| TC03 | View timetable by year | Year 2 timetable displayed correctly. | PASS |
| TC04 | View scheduled sessions | All 7 scheduled sessions displayed. | PASS |
| TC05 | Check room capacity | Sessions requiring 70 and 55 laboratory seats were not assigned. | PASS |
| TC06 | Check instructor availability | SENG305-T was not assigned because the instructor was unavailable. | PASS |
| TC07 | Modify a session | SENG101-T moved to Tuesday 13:00-16:00 in A101. | PASS |
| TC08 | Check room conflict | Conflicting assignment rejected with HC-02. | PASS |
| TC09 | Remove a session | SENG101-T removed successfully. | PASS |
| TC10 | Generate classroom request | Laboratory request generated for SENG101-L. | PASS |
| TC11 | Save reports | Timetable and report files saved successfully. | PASS |

## Test Summary

- Total tests: 11
- Passed: 11
- Failed: 0

The tested functions worked as expected during the manual execution. Sessions that could not satisfy mandatory constraints were reported as unscheduled.

The generated sample outputs are available in the output folder.

These results cover the manual scenarios executed during Checkpoint 3.
