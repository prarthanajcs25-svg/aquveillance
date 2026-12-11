# Aquveillance: Setup, Run, GitHub and Hosting Guide

## 1. What to install (one time)
| Tool | Version | Why | Download |
|---|---|---|---|
| JDK | 17 or newer (21 is fine) | compile and run Java | adoptium.net (Temurin) |
| MySQL Server + Workbench | 8.x | the database | dev.mysql.com/downloads/installer |
| IntelliJ IDEA Community | latest | editor with built-in Maven | jetbrains.com/idea/download |
| Git | latest | version control, GitHub | git-scm.com |

Maven comes bundled inside IntelliJ, so you do not need to install it separately.
After installing, open a terminal and check: `java -version` and `git --version`.

## 2. Set up the database
1. Open **MySQL Workbench** and connect to your local server (remember the root password you set).
2. Open `sql/schema.sql` (File > Open SQL Script) and press the lightning icon to run it.
3. Check that the schema `aquveillance` now has 8 tables: lake, station, reading, volunteer, app_user, incident, cleanup_task, activity_log.
4. If you ran an older version of `schema.sql` before, run this one again: it drops and recreates the database (your old test data is replaced).

## 3. Run the app
1. IntelliJ: **File > Open** and choose the `aquveillance` folder. Click "Trust Project". Wait for Maven to download libraries (bottom-right progress bar).
2. Open `db.properties` and put your MySQL password in `db.password`.
3. Fill demo data once: open `src/main/java/com/aquveillance/tools/SeedData.java`, click the green arrow next to `main` > Run. It adds illustrative readings and four demo accounts.
4. Start the app: open the Maven panel (right side) > Plugins > javafx > `javafx:run`.
   Terminal alternative: `mvn javafx:run`.
5. If Maven fails with a JavaFX error, run the class `com.aquveillance.ui.Launcher` instead and make sure the project JDK is 17+.

### Sign in
Use a demo account (change or delete them before real use):

| Username | Password | Role |
|---|---|---|
| admin | Admin@123 | Administrator |
| inspector | Inspect@123 | Inspector |
| volunteer | Volunteer@123 | Volunteer |
| citizen | Citizen@123 | Citizen |

If the database has no users (you skipped SeedData), the first launch shows "Welcome to Aquveillance" and asks you to create the administrator.
Anyone can also click "Create a citizen account" on the login screen.

### Tests
- `com.aquveillance.tools.SelfTest`: 31 checks, no database needed, all should say PASS.
- `com.aquveillance.tools.AuthCheck`: 20 sign-in and role checks, run after SeedData (needs the database).
- `com.aquveillance.tools.ConsoleDemo`: prints a report without the GUI.

## 4. Put it on GitHub
1. Create a free account at github.com, then click **New repository**. Name it `aquveillance`, keep it Public, do **not** tick "Add a README".
2. In a terminal inside the project folder:
```
git init
git add .
git commit -m "Aquveillance: lake water quality monitoring (Java, JavaFX, JDBC)"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/aquveillance.git
git push -u origin main
```
3. Never commit your real MySQL password. `db.properties` ships with a placeholder; keep it that way in the repository (or add `db.properties` to `.gitignore` and commit a `db.properties.example` instead).
4. Each teammate clones with `git clone <repo-url>`, works on a branch (`git checkout -b feature-name`), and opens a Pull Request. The commit history is also useful evidence for the **Teamwork** rubric row.

## 5. "Hosting" it
Aquveillance is a **desktop** application (JavaFX), so it cannot be hosted as a website like a web app. What you can host and share:

**a) A project website (GitHub Pages, free).** The folder `docs/` already contains a ready, light-themed landing page with screenshots.
1. On GitHub: repository > **Settings > Pages**.
2. Source: *Deploy from a branch*, Branch: `main`, Folder: `/docs`. Save.
3. After about a minute your site is live at `https://YOUR-USERNAME.github.io/aquveillance/`.
4. Edit `docs/index.html`: replace `YOUR-USERNAME` and add your team names.

**b) A downloadable app.** On GitHub go to **Releases > Draft a new release**, upload a build, and share the link. To build an installer: `mvn clean package`, then run `jpackage` (included in the JDK) to create a Windows `.exe`/`.msi`. This is optional.

**c) The database.** MySQL stays on the machine that runs the app. For a demo on one laptop, nothing else is needed. Cloud MySQL (for example Aiven or Railway free tiers) is possible, but only change `db.url` in `db.properties`; the code does not change.

## 6. Demo-day checklist
- MySQL service is running and `schema.sql` + `SeedData` have been run on the demo laptop.
- `SelfTest` and `AuthCheck` pass; app opens on the login screen.
- Demo flow (6 minutes): sign in as **citizen**, report an incident, sign out > sign in as **inspector**, add a Critical reading (see the auto-created incident), create a cleanup task from the citizen's report, assign the volunteer > sign in as **volunteer**, update the task > sign in as **admin**, show Analytics, Restoration, Users, Activity Log, run the Sensor Simulator, export a report.
- Keep a backup: screen recording of the demo, plus the zip of the project.

## 7. Troubleshooting
| Problem | Fix |
|---|---|
| "Cannot connect to the database" dialog | MySQL not running, wrong password in `db.properties`, or `schema.sql` not executed |
| `Access denied for user 'root'` | password mismatch: update `db.password` |
| `ClassNotFoundException` for JavaFX | run via `mvn javafx:run` or the `Launcher` class with JDK 17+ |
| Empty dashboard | run `SeedData` once |
| Unknown database `aquveillance` | run `sql/schema.sql` |
| "Unknown column" or "Table ... doesn't exist" | you have the old schema: run the new `sql/schema.sql` again, then `SeedData` |
| Forgot every admin password | in Workbench run `DELETE FROM app_user;` then start the app: it shows the first-run administrator setup |
| Login says the account is locked | wait one minute (5 wrong attempts lock it) |
