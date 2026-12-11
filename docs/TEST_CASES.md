# Aquveillance Test Cases

## A. Automated checks (`com.aquveillance.tools.SelfTest`, no database needed)
Run: `java com.aquveillance.tools.SelfTest` (or run the class in the IDE). Expected last line: `31 passed, 0 failed`.

| ID | What is checked | Expected |
|---|---|---|
| T01 | Ideal water (pH 7, DO 8.3, rest 0) | WQI 0, Excellent |
| T02 | Every parameter exactly at its limit | WQI 100, Very Poor |
| T03 | Heavily polluted reading | Critical, 5 alerts |
| T04 | pH 5.5 (acidic side) | sub-index 100 |
| T05 | DO above saturation | sub-index 0, never negative |
| T06 | BOD 100 mg/L | sub-index capped at 200 |
| T07 | pH limit boundaries 6.5 / 8.5 / 8.6 | inside, inside, outside |
| T08 | Grade boundaries 25, 25.1, 50, 75, 100, 100.1 | Excellent, Good, Good, Poor, Very Poor, Critical |
| T09-T11 | pH 15, negative BOD, NaN | `InvalidReadingException` |
| T12-T14 | CSV line with text, too few values, blank | `InvalidReadingException` |
| T15-T17 | Title-case, phone validation, CSV escaping | correct strings / booleans |
| T18-T19 | Generated data for clean (0.04) and polluted (0.9) factors | Excellent/Good and Critical on average |
| T20-T21 | Recommendation engine | all failing parameters + Critical advice; "continue monitoring" for clean data |
| T22 | Polymorphism: Lake and Pond monitoring interval | 7 days and 14 days |
| T23 | 8 threads x 2000 synchronized updates | exactly 16000 readings, 8000 alerts (no lost updates) |
| T24 | Password hashing | verifies; wrong password fails; same password gets different salts; hash never contains the password |
| T25 | Password strength rules | short, letters-only and digits-only passwords refused |
| T26 | Corrupted or null stored hash | never verifies |
| T27 | Role permission matrix | admin all; inspector no user management; volunteer own tasks only; citizen reports only |
| T28-T29 | Session checks | nobody signed in = nothing allowed; citizen blocked from managing lakes but may report incidents |
| T30 | Disabled account | has no permissions |
| T31 | Avatar initials | "chitra citizen" gives "CC" |

## A2. Authentication checks (`com.aquveillance.tools.AuthCheck`, needs the database after SeedData)
Run: `java com.aquveillance.tools.AuthCheck`. Expected last line: `All authentication checks passed.` (20 checks).

| ID | What is checked |
|---|---|
| A01-A02 | Correct sign-in starts a session; logout clears it |
| A03-A06 | Wrong password, unknown user, empty fields are rejected with generic messages; usernames are not case-sensitive |
| A07-A08 | Five wrong attempts lock the account; the correct password is refused while locked |
| A09-A10 | Inspector and volunteer cannot create users (`AccessDeniedException`) |
| A11-A14 | Weak password, duplicate username, invalid username, volunteer without a volunteer record are refused |
| A15-A16 | Admin creates an account (hash stored, not the password); a disabled account cannot sign in |
| A17-A18 | Admin cannot delete themselves; the last active administrator cannot be demoted |
| A19-A20 | Password change works and needs the correct current password |

## B. Manual GUI test cases (database required)
| ID | Screen | Steps | Expected result |
|---|---|---|---|
| M01 | Dashboard | Open the app after `SeedData` | 8 water bodies, chart coloured by grade, ranking sorted worst-first |
| M02 | Lakes | Add "sankey tank" (Lake, 37, "Sadashivanagar", Central) | Duplicate name is rejected with a friendly message (name stored as "Sankey Tank") |
| M03 | Lakes | Add with empty name / area "abc" / area 0 | Error dialog each time, nothing saved |
| M04 | Lakes | Select a lake > Edit selected > change zone > OK | Table shows new zone |
| M05 | Stations | Add the same station name twice for one lake | Duplicate-entry error |
| M06 | Readings | Pick a station, enter 8.9, 1.2, 22, 38, 1150 > Save | WQI about 188 (Critical), 5 alerts, recommended actions listed, new point on trend chart |
| M07 | Readings | Enter pH 15 | "pH must be between 0.0 and 14.0" dialog; nothing saved |
| M08 | Readings | Enter text in a numeric box | "... must be a number" dialog |
| M09 | Readings | After M06 open Pollution Incidents | New Poor Water Quality incident for that lake (only one even if more Critical readings follow) |
| M10 | Readings | Filter dropdown > choose one lake | Table shows only that lake's readings |
| M11 | Readings | Import CSV with 2 good lines and 1 bad line | Message: 2 imported + the line number of the bad line |
| M12 | Incidents | Report incident without description | Error dialog |
| M13 | Incidents | Select incident > Create cleanup task | Task appears in Cleanup Tasks with a due date from the severity |
| M14 | Tasks | Assign volunteer, then set status In Progress, Completed | Table updates each time |
| M15 | Volunteers | Register with phone "12345" | "exactly 10 digits" error |
| M16 | Volunteers | Remove a volunteer who has tasks | Tasks stay but become unassigned |
| M17 | Simulator | Start with 3 readings per station | Log fills from many threads; final line "45 readings saved ..."; Stop button ends early |
| M18 | Reports | Generate, Export ranking CSV, Export readings CSV | Files are created and open correctly in Excel |
| M19 | Startup | Stop MySQL, start the app | Dialog explaining the connection failure, app closes cleanly |
| M20 | Login | Sign in as `citizen` / `Citizen@123` | Sidebar shows only Dashboard, Lakes & Stations (no forms), Report Incident, Settings |
| M21 | Login | Sign in as `volunteer` | Sidebar adds My Tasks; it lists only tasks assigned to Ananya Rao |
| M22 | Login | Sign in as `inspector` | No Users, Activity Log or Sensor Simulator; no Delete lake button |
| M23 | Login | Sign in as `admin` | Every menu item is visible, including Users and Activity Log |
| M24 | Login | Enter a wrong password 5 times | Account locked for one minute with a clear message |
| M25 | Sign-up | Create a citizen account with a weak password, then a strong one | Weak one is refused with a reason; strong one signs in directly |
| M26 | Citizen | Report an incident (lake, type, details) | Confirmation; it appears under "My reports" and in the admin's Incidents table with the citizen's name |
| M27 | Volunteer | Move an assigned task to In progress, then Completed | Status updates; admin sees the change and an activity-log entry |
| M28 | Users | Admin edits a role, disables an account, resets a password | Disabled user cannot sign in; reset password works |
| M29 | Users | Try to demote or delete the only administrator | Refused with an explanation |
| M30 | Activity log | After the steps above, open Activity Log | Sign-ins, reports and changes are listed with user and time |
| M31 | Settings | Change password with a wrong current password, then the right one | Error first; then success and the new password works on next sign-in |
| M32 | Inactivity | Stay idle for 15 minutes | Automatically returns to the login screen with a notice |
| M33 | Auto incident | As inspector save a Critical reading twice for the same lake | Exactly one "Poor Water Quality" incident is created |

## C. Sample CSV for M11
```
station_id,ph,dissolved_oxygen,bod,turbidity,tds
1,7.4,6.5,2.1,8,380
2,8.7,2.2,15,30,900
1,99,5,1,1,100
```
Line 4 must be rejected (pH 99). Use station ids that exist in your database.
