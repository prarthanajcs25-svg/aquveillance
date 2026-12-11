# Aquveillance: Urban Lake Water Quality Monitoring and Restoration Management System
Java AAT mini-project (26CS3PCOOP) | SDG 6 Clean Water, SDG 11 Sustainable Cities, SDG 13 Climate Action

A desktop app built with **Java, JavaFX, JDBC and MySQL**, with sign-in, four user roles and a clean light interface.
Record water-quality readings, get an automatic Water Quality Index (WQI) and grade, catch pollution early, and
coordinate cleanup work.

![Dashboard](docs/img/dashboard.png)

## Who uses it (role-based access)
| Role | Can do |
|---|---|
| **Administrator** | Everything: lakes, stations, readings, incidents, tasks, volunteers, users, activity log, simulator, reports |
| **Inspector** | Add readings, manage stations, incidents and cleanup tasks, view analytics and restoration advice, export reports |
| **Volunteer** | See and update only their own cleanup tasks, report incidents, view lake health |
| **Citizen** | View lake health and report pollution incidents (can self-register) |

Security: salted PBKDF2 password hashes, lockout after 5 wrong attempts, 15-minute inactivity sign-out, every sensitive action
re-checked in code (not just hidden buttons), audit log of sign-ins and changes, the last administrator can never be removed.

## Screens
Login / sign-up / first-run setup | Dashboard | Analytics (grade pie, monthly trend, zone and compliance charts) |
Lakes & Stations (search, edit) | Water Readings (instant WQI, alerts, advice, trend, CSV import) | Restoration (recommendations) |
Reports | Incidents | Cleanup Tasks (priority, deadline, notes, filters) | My Tasks (volunteers) | Report Incident (citizens) |
Sensor Simulator | Users | Activity Log | Settings (profile, change password)

A Critical reading automatically opens a "Poor Water Quality" incident (one per lake, thread-safe).

## Run it
Full step-by-step guide (installs, MySQL, GitHub, GitHub Pages hosting): **[docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md)**

Quick version:
1. Install JDK 17+, MySQL 8, IntelliJ IDEA (includes Maven).
2. Run `sql/schema.sql` in MySQL (re-running it recreates the database).
3. Put your MySQL password in `db.properties`.
4. Open the folder in IntelliJ, run `com.aquveillance.tools.SeedData` once (demo readings + demo accounts), then `mvn javafx:run`
   (or run `com.aquveillance.ui.Launcher`).
5. Sign in with a demo account (change or delete them before real use):

| Username | Password | Role |
|---|---|---|
| admin | Admin@123 | Administrator |
| inspector | Inspect@123 | Inspector |
| volunteer | Volunteer@123 | Volunteer (linked to Ananya Rao) |
| citizen | Citizen@123 | Citizen |

If you skip SeedData's accounts, the first launch asks you to create the administrator.

Tests: `com.aquveillance.tools.SelfTest` (31 checks, no database) and `com.aquveillance.tools.AuthCheck` (20 sign-in and role checks, needs the database after SeedData).

Sample lake areas are approximate and the seeded/simulated readings are illustrative, not real measurements.

## Documentation
| File | Purpose |
|---|---|
| [docs/SETUP_GUIDE.md](docs/SETUP_GUIDE.md) | install, run, GitHub, hosting, demo checklist, troubleshooting |
| [docs/DIAGRAMS.md](docs/DIAGRAMS.md) | ER, class, security, exception and architecture diagrams |
| [docs/TEST_CASES.md](docs/TEST_CASES.md) | automated and manual test cases |
| [docs/REPORT_OUTLINE.md](docs/REPORT_OUTLINE.md) | report chapters mapped to the rubric, viva questions |
| [docs/index.html](docs/index.html) | project website (GitHub Pages) |

## Packages
| Package | Contents |
|---|---|
| `model` | WaterBody (abstract) > Lake, Pond; Parameter (abstract) > PHParameter, DissolvedOxygen, BOD, Turbidity, TDS; Reading, Station, Incident, CleanupTask, Volunteer, User, Role, Permission, Recommendation, enums; Alertable interface |
| `dao` | Generic `Repository<T,ID>` + JDBC DAOs (Lake, Station, Reading, Incident, Task, Volunteer, User, Activity) |
| `service` | QualityCalculator + WqiCalculator, ReadingService, IncidentService, RecommendationEngine, LakeAnalytics, SensorSimulator, ReportService, AuthService, PasswordHasher, Session, AuditService |
| `exceptions` | AquveillanceException > InvalidReadingException, InvalidIncidentException, AuthenticationException, AccessDeniedException, DataAccessException > DuplicateEntryException, LakeNotFoundException |
| `ui` | JavaFX screens (each extends `BaseView` and declares the permission it needs) |
| `util` | DBConnection, Thresholds (static final limits), TextUtil (String handling) |
| `tools` | SeedData, ConsoleDemo, SelfTest, AuthCheck |

## WQI method
Weighted-arithmetic index: `qi = (Vi - V0) / (Si - V0) * 100` per parameter, weight `wi = 1/Si`,
`WQI = sum(wi*qi) / sum(wi)`. Each qi is capped at 200. Grades: 0-25 Excellent, 26-50 Good, 51-75 Poor,
76-100 Very Poor, above 100 Critical. The limits (pH 6.5-8.5, DO >= 5, BOD <= 3, turbidity <= 10, TDS <= 500)
are indicative and live in `Thresholds.java`: confirm them with your guide and cite the standard you choose.

## Syllabus coverage
| Unit | Where it is used |
|---|---|
| 1 Classes, constructors, `this`, overloading, static, final, access control, arrays | model classes; overloaded constructors and `ReadingService.addReading(...)` (3 overloads); `WaterBody.objectsCreated` (static); `Thresholds` (static final) |
| 2 Inheritance, super, overriding, dynamic dispatch, abstract classes, packages, interfaces | `WaterBody`, `Parameter` and `BaseView` hierarchies; `WqiCalculator` loops over `List<Parameter>`; `QualityCalculator` and `Alertable` (default + static methods); 7 packages |
| 3 Exception handling, strings | custom checked exceptions (7), multi-catch, try-with-resources; `TextUtil` (split, substring, charAt, matches, trim) |
| 4 Threads, I/O, enums, wrappers, autoboxing | `SensorSimulator` (threads, priorities, join, isAlive, synchronized `Stats`); synchronized auto-incident check; CSV export/import with buffered streams; enums with fields and behaviour (`Role`, `Permission`, `Severity`); `Reading.asMap()` autoboxing |
| 5 Generics, collections | `Repository<T,ID>`, generic `UiUtil.col` / `badgeColumn`; ArrayList, HashMap, LinkedHashMap, EnumMap, EnumSet, ArrayDeque, FilteredList, Iterator |

## Rubric map (40 marks)
Problem analysis: WQI, stakeholders, roles | OOP: hierarchies, interfaces, enums with behaviour | GUI: 14 JavaFX screens, charts, dialogs, validation, roles |
JDBC: 8 tables, FK constraints, CRUD, joins, aggregates (monthly and zone averages) | Advanced/exceptions: threads, custom exceptions, security |
Report and testing: see `docs/`.
