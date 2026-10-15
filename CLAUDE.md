# CLAUDE.md — Misinformation Spread Simulator

University DSA course project (MCA, PAMCA501 – Data Structures and Algorithms).
The full specification is in `SPEC.md`. Read it fully before writing any code.

## Marking rubric (30 marks) — every decision should serve these
| Criterion | Marks |
|---|---|
| Problem identification & objectives | 5 |
| **Data structure selection & application** | **10** |
| Algorithm design & efficiency analysis | 5 |
| Implementation & code quality | 5 |
| Demonstration, presentation & viva | 5 |

## What matters most
- The examiner grades the **data structures** and my ability to **explain them in a viva**.
- **Keep it simple.** Readable code beats clever code. I must be able to explain every line.
- Build ONLY what SPEC.md asks for. No extra features, tabs, or effects.

## Hard rules (never break these)
1. **No library collections in `com.rumorsim.dsa`.** Do not use `java.util.PriorityQueue`,
   `HashMap`, `HashSet`, `TreeMap`, `ArrayList`, `LinkedList`, `ArrayDeque`, or any graph
   library inside the `dsa` package. Only primitive arrays and my own classes.
   (Other packages may use normal Java collections.)
2. Every public method in `dsa` has a short Javadoc in plain English plus a
   `Time: O(...) | Space: O(...)` line.
3. Every `dsa` class has JUnit 5 tests.
4. **Build the whole project in one go**, following the phases in SPEC.md in order, without
   stopping to ask me to continue. After each phase, run the wrapper compile (and test
   once tests exist) and fix every error before the next phase.
5. **When everything is done**, run a clean test with the wrapper once more, then write
   `PROJECT_REPORT.md` as described in SPEC.md section 8, and finish with a short summary.
6. Database access is plain JDBC with `PreparedStatement`. No ORM.
7. No Spring, no web frontend, no game engines, no ML/NLP. This project does NOT detect
   fake news; it simulates how a message spreads and how to stop it.
8. If something in SPEC.md is impossible, use the closest simple alternative, note it in
   PROJECT_REPORT.md, and keep going.

## Tech stack
- JDK 26 installed; Maven `<release>25</release>`
- JavaFX 25.x, **2D only** (no 3D, no Canvas: Circle/Line nodes in a Pane)
- AtlantaFX (PrimerDark theme) + Ikonli Feather icons. **No other UI libraries.**
- SQLite via `org.xerial:sqlite-jdbc`, DB file `rumorsim.db` in project root
- JUnit 5, Maven

## Commands
Use the **Maven Wrapper** so Maven never has to be installed. In Phase 1, create
`mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties` by hand (the "only-script"
wrapper type, which downloads Maven itself on first run) — do not assume `mvn` exists.
- Windows: `.\mvnw.cmd javafx:run` / `.\mvnw.cmd test`
- Linux: `./mvnw javafx:run` / `./mvnw test`

## Environment notes
- Must run on **both Windows and Fedora Linux** (I develop on both). Use
  `Path`/`File` APIs, never hard-coded `/` or `\` separators.
- JDK 24+ prints native-access warnings for JavaFX and sqlite-jdbc. Add
  `--enable-native-access=ALL-UNNAMED` (and `javafx.graphics` where needed) to the
  javafx-maven-plugin and surefire config.

## Package layout
```
com.rumorsim
├── Main.java
├── ui        2D network view, side panel, tabs, styles.css (in resources)
├── service   NetworkService, SpreadService, FactCheckService
├── dsa       Graph, BfsSpread, MaxHeap, CustomHashMap, UnionFind (advanced)
├── dao       JDBC DAOs
├── model     Person, Friendship, SimulationResult
└── util      DBConnection, NetworkGenerator, DataSeeder, GraphLayout
```

## Code style
- Meaningful names (`parent`, `visited`, `level`), not `p`, `v`, `l`.
- Plain loops in `dsa` (no streams or lambdas).
- UI work on the JavaFX thread; anything slow runs in a background `Task`.

## UI rules (clean, not bloated, not plain)
- Follow the design rules in SPEC.md section 6 exactly. Good-looking comes from spacing,
  one accent colour, subtle glow and smooth animation, not from adding more widgets.
- No extra panels, menus, dialogs, splash screens, sounds or settings pages.
- All colours and spacing live in `styles.css`; no scattered inline styles.
