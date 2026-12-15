# Interview Q&A: Planned Metro Journey Planner

## Environment & Setup

**Q1: What did `java -version` and `javac -version` prove, and what would it mean if only one worked?**
**A:** It proved we have a JDK (Java Development Kit), not just a JRE (Java Runtime Environment). `java` runs the app, `javac` compiles the code. Spring Boot/Maven requires `javac` to build the project. If only `java` worked, we couldn't compile our code.

**Q2: Why `git init` inside the project folder and not the parent folder?**
**A:** If you initialize Git in a parent folder (like `C:\`), it will track every single file on your computer, including other projects. Initializing inside the specific project folder isolates the repository so it only tracks the code for this specific app.

**Q3: Why did we choose to keep Node v24 instead of forcing an install of v26?**
**A:** v24 is a modern, stable version that fully supports Vite and React. Forcing an upgrade and fighting Windows PATH variables wastes time. We prioritize stability and productivity over chasing the absolute latest version number.


## Data Collection

**Q: Why track the source and capture date for every row?**
**A:** Because planning documents change. A news report from 2024 might have a different plan than a 2026 report. By tracking the source and date, we can audit our data and honestly say exactly where a station came from. It prevents inventing data.

**Q: What is the difference between `OFFICIAL` and `REPORTED` origin?**
**A:** `OFFICIAL` means it came from a government DPR or official authority page. `REPORTED` means it came from a news article or a project page summarizing the plan. We used `OFFICIAL` for the AMRC website data.


## Database Design (Schema)

**Q: Why do we need a `line_station` join table instead of just linking a line directly to a station?**
**A:** Because a station can be on multiple lines (e.g., RTC Complex), and we need to store the sequence (e.g., it's the 3rd stop on Line II, but the 5th stop on Line III). The join table holds this sequence data and the distance between stops.

**Q: Why are the metro lines modeled as bidirectional in your graph?**
**A:** Because the metro trains will run in both directions. Modeling them as directed graphs would halve the possible routes a user could take and give incorrect results.

**Q: What is the purpose of the `plan_version` table?**
**A:** It allows us to group lines and stations by the specific plan (e.g., the older 4-corridor plan vs. a revised 3-corridor plan). It lets us compare versions and keeps published plans immutable.