# Urban Wildlife Rescue Coordination System

CM2601 Object Oriented Development coursework application. It is a Java 17 console program for recording wildlife incidents, scoring urgency, choosing a rescue team, and storing the data in CSV files.

This repository is the application. The module also asks for a separate written report (about 1500–2000 words) with UML diagrams, testing, and version-control screenshots. This README does not replace that report, and nothing here promises a grade.

## Run it in IntelliJ IDEA

IntelliJ IDEA is already installed, and this folder is already an IntelliJ project. The project SDK is JDK 26. The source code is compiled as Java 17, so JDK 17 or newer is enough.

1. Open this folder in IntelliJ: `OOD 003 AI`.
2. The JUnit 5 jars are already in `lib/junit` and attached to the module as a test library. The running menu does not use them.
3. Check that the run configuration **Urban Wildlife Rescue** uses working directory `$PROJECT_DIR$`. That folder contains `data/`.
4. Run `cm2601.UrbanWildlifeRescueApp`. The menu appears in the Run tool window.
5. Run the configuration **All tests** to execute the JUnit tests inside IntelliJ. You can also right-click a test class and choose Run.

If you run from a different working directory, the program will not see `data/incidents.csv` and `data/teams.csv`. It will treat that as a first run and create new files in the directory you started from.

The Mac command `java` in `/usr/bin` does not currently find a runtime. IntelliJ does not use that stub. It uses the JDK selected in **File → Project Structure → Project SDK**.

## Run and test from the terminal

Use a real JDK. This machine has Microsoft OpenJDK 21 here:

```bash
cd "/Users/thisaththewnaka/Desktop/OOD 003 AI"
./test.sh
./run.sh
```

`./test.sh` compiles the program and the tests, then asks JUnit to run every test. `./run.sh` compiles the program and starts the menu. Both scripts look for a JDK themselves because the Mac `java` command in `/usr/bin` does not find a runtime. JDK 26 at `/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home` is used when it is the first one that works. You can force a JDK with `export JAVA_HOME=...` before the script.

There is no Maven project. The only library is JUnit 5, stored in `lib/junit`, and it is used only while compiling and running tests.

## What was checked on 15 December 2026

- `./test.sh`: **29 tests, 0 failures**. JUnit 5 was loaded from `lib/junit`, not from Maven.
- The sample files in `data/` load: 5 teams (T01–T05) and 10 incidents (INC-0001–INC-0010). `SampleDataTest` checks the pending order, the quoted Beira Lake location, the Sri Lankan phone number, the incident with no matching team, and the next id `INC-0011`.
- `./run.sh` starts the menu and prints `Loaded 5 teams and 10 incidents`.

The files in `testing-evidence/` are from an earlier menu. They still mention `TEAM-GENERAL` and a typed animal name. Do not treat that transcript as the current program.

The two WARNING lines that can appear during `./test.sh` are the file-failure tests. They are supposed to fail the save and say the incident was not saved.

## Menu

The program starts on a role menu. Each role only shows the actions that role is allowed to use. `0` on a role menu goes back. `0` on the main menu saves and exits.

```
===== MAIN MENU =====
1. Reporter
2. Rescue Coordinator
3. Rescue Team
0. Save and exit
```

Reporter:

```
1. Report an incident
2. View incident details
0. Back
```

Rescue team:

```
1. Update an incident status
2. View incident details
0. Back
```

Rescue coordinator keeps every action. The report action is labelled as a phone call:

```
1. Report an incident (phone call)
2. View all incidents (Critical first)
3. Register a rescue team
4. View all teams
5. View pending incidents
6. Assign a team to an incident
7. Update an incident status
8. Generate the report file
9. Process a batch of reports
10. Change team availability
0. Back
```

View incident details asks for an incident id, such as `INC-0001`, and prints that one incident. Type `back` during a form to cancel it. An empty required answer asks again instead of crashing. End of input leaves the menu and tries to save.

Coordinator option 5 lists incidents that are still waiting for a team, highest priority first. Option 6 shows the teams that can take the incident and assigns the one you choose. It checks the rules again at that moment. Option 7 asks for Assigned, In Progress, or Completed. Skills and equipment are chosen from numbered lists. A phone number can be skipped, or it must contain 10 to 15 digits.

## Requirement map

| Requirement | Where it lives | Test |
| --- | --- | --- |
| Report an incident and give it a unique id | `RescueCoordinator.reportIncident`, `IncidentIdGenerator` | `CoordinationTest.idsStayUniqueAfterLoadAndInvalidInputDoesNotCreateAnIncident`, `ConcurrencyTest.concurrentReportsReceiveDistinctIds` |
| Bird, reptile, and mammal behaviour | `Animal`, `Bird`, `Reptile`, `Mammal` | `CoordinationTest.reportUsesTheAnimalSubclassAndKeepsActiveWorkSeparate` |
| Condition, danger, count, location, contact | `RescueIncident.create`, `Reporter` | `SpecialRequirementsTest`, `CoordinationTest` |
| Priority score and Critical / High / Medium / Low | `PriorityCalculator` | `PriorityCalculatorTest` |
| Pending list order | `IncidentManager.PRIORITY_ORDER` | `CoordinationTest.pendingIncidentsUseScoreThenTimeThenId`, `SampleDataTest.equalScoreAndTimeBreaksTheTieByIncidentId` |
| Team profile | `RescueTeam.create` | `CoordinationTest.invalidTeamDataIsRejected` |
| Hard matching and workload ranking | `Eligibility`, `TeamMatcher` | `CoordinationTest.searchExcludesIneligibleTeamsAndRanksSpareCapacityBeforeArea` |
| Coordinator chooses the team; no automatic assignment | `ConsoleApp.assignTeam`, `RescueCoordinator.assignTeam` | Search tests still show `PENDING_ASSIGNMENT`. The demo assigns only from option 6. |
| Re-check eligibility at assignment time | `RescueCoordinator.assignTeam` | `CoordinationTest.assignmentRevalidatesAndDoesNotTrustAnEarlierSearch` |
| Unavailable team and missing equipment | `UnavailableTeamException`, `MissingEquipmentException` | `CoordinationTest.directAssignmentRejectsTheWrongCategoryMissingEquipmentAndASecondJob` |
| Status changes and capacity released once | `RescueIncident.complete` | `CoordinationTest.lifecycleReleasesCapacityOnceAndAllowsASecondJobWhileAssigned` |
| Manual unavailable is not the same as being busy | `RescueTeam.derivedStatus` | `CoordinationTest.manualBlockSurvivesCompletion` |
| Two threads, one spare place | the lock inside `RescueCoordinator.assignTeam` | `ConcurrencyTest.onlyOneAssignmentSucceedsWhenTheTeamHasCapacityOne` |
| Two threads, one incident | same lock | `ConcurrencyTest.onlyOneAssignmentSucceedsWhenTwoThreadsTargetTheSameIncident` |
| Concurrent team search, then priority order | `RescueCoordinator.processPendingConcurrently` | `ConcurrencyTest.batchProcessingReturnsPriorityOrderAndNamesTheWorkerThreads` |
| CSV load, save, quotes, commas, newlines | `CsvParser`, `CsvWriter`, `RescueFiles` | `CsvPersistenceTest` |
| Invalid CSV does not overwrite the file | `RescueFiles.load` | `CsvPersistenceTest.invalidRowsFailTheLoadAndDoNotChangeTheFile` |
| Failed save is not reported as success | `RescueCoordinator.reportIncident` rollback | `CsvPersistenceTest.failedReplaceLeavesTheOriginalFilesUntouched` |
| Report of completed and pending work | `RescueReport` | `CoordinationTest.reportUsesTheAnimalSubclassAndKeepsActiveWorkSeparate` and the demo report |

## Classes, in plain English

`ConsoleApp` only asks questions and prints answers. It does not decide whether a team is allowed.

`RescueCoordinator` is the lock and the use-case object. Reporting, assigning, completing, changing availability, and saving all happen through it. The check and the assignment are inside one synchronized block, so two users cannot both take the last spare place.

`IncidentManager` stores incidents, issues ids, and sorts the pending list.

`PriorityCalculator` turns four facts into a score. It does not read files and it does not assign teams.

`TeamMatcher` asks `Eligibility` who is allowed, then sorts the allowed teams. Area is only used after a team has already passed the hard rules.

`RescueFiles` reads and writes the two CSV files. `CsvParser` reads the characters itself. It does not use `String.split(",")`.

`Animal` is abstract. `Bird`, `Reptile`, and `Mammal` each return different handling guidance. The incident screen and the exported report call `handlingGuidance()`, so the subclass that runs depends on the reported animal. That is the runtime polymorphism in this program.

## Assumptions

These are design choices. They are not a formula supplied by the brief.

**One category per report.** The number of animals is a count. The program does not create one object per animal.

**Environmental risk is chosen, not guessed.** The reporter enters low, medium, or high. The location text is not converted into a risk score.

**Priority weights.**

| Input | Points |
| --- | --- |
| Injured / trapped / displaced / abandoned | 30 / 25 / 15 / 10 |
| Immediate danger yes / no | 40 / 0 |
| Each animal, capped at 5 animals | 5 each, maximum 25 |
| Environmental risk low / medium / high | 5 / 15 / 30 |

Critical is 80 and above. High is 55 to 79. Medium is 30 to 54. Low is 29 and below. Every part is a multiple of 5, so real scores land on multiples of 5. Useful examples:

- injured + danger + 1 animal + low risk = 80, Critical
- trapped + danger + 1 animal + low risk = 75, High
- injured + no danger + 2 animals + medium risk = 55, High
- injured + no danger + 1 animal + medium risk = 50, Medium
- abandoned + no danger + 1 animal + medium risk = 30, Medium
- abandoned + no danger + 2 animals + low risk = 25, Low

**Pending order.** Critical, then High, then Medium, then Low. Inside one band, the higher score comes first. If the scores are equal, the earlier report time comes first. If the times are equal, the smaller incident id comes first.

**Special requirements.** This text is where skills and equipment come from.

- `skill: climbing` and `equipment: animal carrier` are explicit.
- `note: ...` is stored and is not used for matching. Commas inside the note are kept.
- A comma-separated piece with no label is matched against the menu lists: bird, mammal, and reptile handling, venom safety, climbing, rope rescue, fire safety, animal transport, net capture, first aid, water rescue, tranquilizer use, capture and restraint, ladder, ropes, fire extinguisher, animal carrier, net, protective gloves, first aid box, boat, snake hook, tranquilizer darts, transport crate, torch, and climbing equipment.
- Any other unlabelled text becomes a note. It does not silently block every team.
- Capitalisation and extra spaces are ignored, so `Bird Handling` matches `bird handling`.

**Team status.** The CSV stores `availability` as `available` or `unavailable`. The program does not trust a stored status name. An older file that still says `manuallyUnavailable` with `true` or `false` can be loaded, and the next save rewrites it.

- Available means the team is not manually blocked and has no active incident.
- Assigned means it has one or more active incidents and is not manually blocked. It can take another incident while it still has spare capacity.
- Unavailable means a person set the manual block. Completing its work does not clear that block.

**Area.** A team may have a short label such as `North`. If that word appears in the location, the team wins a tie on spare capacity. This is not a distance. A team in the wrong area can still be eligible.

**Ranking.** Among eligible teams, more spare capacity comes first. Area is the next tie-break, then fewer active incidents, then team id. Ranking never overrides a failed hard rule.

**Lifecycle.** Pending Assignment → Assigned → In Progress → Completed. Assigned → Completed is allowed, so In Progress can be skipped. Any other change is rejected. Completing an incident releases one place of capacity. Completing it again does not release a second place. There is no separate "undo assignment" action.

**Ids.** Generated ids look like `INC-0001`. After a file is loaded, the next id is the smallest free number, so existing ids are not reused. A failed save releases the id it had reserved.

## CSV files

Both files are UTF-8, without a byte-order mark. The separator is a comma. Records end with `\n`. A quoted field may contain commas, quotes, and newlines. A quote inside a field is written twice (`""`). A newline inside a field is kept as `\n`.

`data/teams.csv`

```
teamId,members,animalCategories,skills,equipment,maxSimultaneousIncidents,availability,area
```

Lists inside one column use `|`. That is why a member can be `Silva, Amara`. `availability` is `available` or `unavailable`.

`data/incidents.csv`

```
incidentId,reportedAt,animalCategory,condition,location,animalCount,immediateDanger,environmentalRisk,skills,specialRequirements,reporterName,reporterContact,status,assignedTeamId
```

`skills` is the incident's skill list, separated by `|`, in the same way as `teams.csv`. A save fills this column from the `skill:` labels inside `specialRequirements`. An older file without the column still loads.

`reportedAt` is `yyyy-MM-dd'T'HH:mm:ss`, for example `2026-12-01T09:00:00`. Booleans are `true` or `false`. Categories, conditions, risks, roles, and statuses are the enum names, such as `BIRD` and `PENDING_ASSIGNMENT`. The priority score is not stored. It is calculated again when the file is loaded.

**Load policy.** If both files are missing, that is a first run and the program starts empty. If only one file is missing, or a file cannot be read, the program stops and does not replace the file that is still there. If a header, a value, a duplicate id, an unknown team, an impossible assignment, or a team over its maximum is wrong, the whole load fails. The message names the file and the line. The source file is not rewritten. Blank lines are ignored. A quoted field that is never closed fails immediately because the rest of the file can no longer be trusted.

**Save policy.** The new text is written to a temporary file and forced to disk, then moved into place. The team file is moved first and the incident file second. If the second move fails, the team file is restored from the copy taken just before the move. The coordinator then undoes the in-memory change. The menu says the change was not saved.

There is no third-party CSV library and no database. The JUnit 5 jars in `lib/junit` are used only to compile and run the tests. The menu does not load them.

## Exceptions you can be asked about

| Situation | Exception |
| --- | --- |
| Animal type is not bird, reptile, or mammal | `InvalidAnimalTypeException` |
| Condition, count, danger, or environmental risk cannot be scored | `InvalidPriorityDataException` |
| Location is missing or unusable | `MissingLocationException` |
| Team id, members, categories, or capacity is wrong | `InvalidTeamException` |
| An incident id is repeated | `DuplicateIncidentIdException` |
| The CSV text or a row is invalid | `InvalidCsvException` |
| A file cannot be read or written | `FilePersistenceException` |
| The team is manually unavailable | `UnavailableTeamException` |
| The team lacks required equipment | `MissingEquipmentException` |
| Wrong category, missing skill, no spare capacity, or an illegal status change | `AssignmentRejectedException` |

The menu catches those types separately and prints a short message. A failed save is not described as saved.

## Concurrency

Option 9 copies the pending incidents and the teams, then uses `ExecutorService` with a fixed pool of three threads named `rescue-batch-1` and so on. Each task searches that snapshot. The priority score is already stored on the incident, so the task does not calculate it again. The main thread waits for every task, shuts the pool down, and prints the results in the stored priority order. The tasks do not assign a team.

The coordinator's private lock is the protection for shared changes. Assignment, completion, availability, id allocation, and saving all take that same lock. The batch snapshot is taken under the lock and the search happens after the lock is released, so the pool is doing real parallel work rather than queueing behind the lock.

The capacity test starts two threads at a `CyclicBarrier`, then both call `assignTeam` for different incidents on a team whose maximum is 1. Exactly one assignment succeeds. A second test does the same for one incident and two eligible teams. The tests do not use `Thread.sleep`.

## Object-oriented ideas in this code

- **Classes and objects:** every incident and team is an object with its own state.
- **Constructors and encapsulation:** fields are private. Other classes use getters and the methods that change status.
- **Access:** `restoreAfterFailedSave` is public because the coordinator is in another package, but the menu never calls it. The parser helpers that tests need are package-private.
- **Inheritance and abstraction:** `Animal` is abstract. `Bird`, `Reptile`, and `Mammal` extend it.
- **Polymorphism:** `handlingGuidance()` is abstract and the report calls it on an `Animal` reference.
- **Return types:** the calculator returns a `PriorityAssessment`. The matcher returns a `MatchResult`. Searches do not return a bare string.
- **Java does not support operator overloading.** The module descriptor names it, but this language cannot define `+` or `==` for a class. The code does not pretend otherwise. Equality for `Skill` and `Equipment` is `equals`, based on the normalised name.

## UML

There were no diagrams in the project when this code was written, so none were replaced. A class diagram that matches this program should show:

- `Animal` as abstract, with `Bird`, `Reptile`, and `Mammal` inheriting from it.
- `RescueIncident` composed of one `Animal`, one `Reporter`, and one `SpecialRequirements`.
- `RescueTeam` composed of many `Skill` and `Equipment` objects, and supporting many `AnimalCategory` values.
- `RescueCoordinator` using `IncidentManager`, `PriorityCalculator`, `TeamMatcher`, and `RescueFiles`.
- `ConsoleApp` talking only to `RescueCoordinator`.

Add the fields that the brief does not name but this program needs: `environmentalRisk`, `availability`, and optional `area`. Team status should be shown as derived. If a diagram stores status as the only source of truth, change it so the availability choice and the active incidents are both visible.

Suggested use cases for the report: Report Incident, View Incident, Assess Priority, Register Rescue Team, Search Available Teams, Assign Rescue Team, Update Incident Status, Generate Rescue Report. Actors: Reporter, Rescue Coordinator, Rescue Team.

## Limitations

- Console only. There is no GUI, map, login, web service, or database.
- A wrong assignment cannot be undone. It can be started or completed.
- Area is a word inside the location, not kilometres.
- The batch view can be slightly old if data changed after the snapshot. Assignment checks the live data again.
- A second window is refused while the first one has the data folder open, so it cannot overwrite `teams.csv`. Close the first window before starting another.

## Version control

Do not invent commit dates. Sensible checkpoints, if you want a real history, are:

1. Domain classes and exceptions.
2. Priority, matching, and assignment.
3. CSV load and save.
4. Console menu and sample data.
5. Automated tests.

Make those commits yourself, with the current time, and screenshot `git log` for the report appendix. Nothing has been pushed to a remote.

## Layout

```
run.sh                        compile and start the menu
test.sh                       compile and run the JUnit tests
lib/junit                     JUnit 5 jars, tests only
src/main/java/cm2601          application and menu
src/test/java/cm2601          JUnit 5 tests
data/incidents.csv            starting incidents
data/teams.csv                starting teams
testing-evidence              one real demo transcript and report
```

Logs go to `logs/rescue.log` when the menu starts. That folder is created locally and is not part of the sample data.
