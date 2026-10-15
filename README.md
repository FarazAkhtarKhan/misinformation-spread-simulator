# Misinformation Spread Simulator

MCA mini project for PAMCA501 (Data Structures and Algorithms).

A fake forward can reach thousands of people within hours, and fact-checkers can only reach a
few people quickly. This JavaFX app simulates a rumour spreading through a 300-person social
network and shows which few people should be fact-checked first so the rumour reaches as few
people as possible. It does **not** detect fake news.

Data structures, all written by hand in `com.rumorsim.dsa` with no library collections:
an adjacency-list **Graph**, **BFS** with an array **queue**, a **MaxHeap**, a
**CustomHashMap** and **Union-Find** (path compression + union by rank).

## Requirements

- **JDK 25 or newer.** That is the only thing to install.
- You do not need Maven. The Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven 3.9.16 into
  `~/.m2/wrapper` the first time you run it. JavaFX, AtlantaFX, Ikonli and SQLite are
  downloaded by Maven.
- An internet connection the first time (to download Maven and the libraries).

Check your JDK:

```
java -version
```

## Windows (PowerShell or cmd)

1. Install a JDK 25+ (for example Oracle JDK or Eclipse Temurin) and make sure `java -version` works.
2. Open a terminal in the project folder.
3. Run the app:
   ```
   .\mvnw.cmd javafx:run
   ```
4. Run the tests:
   ```
   .\mvnw.cmd test
   ```

## Fedora Linux

1. Install a JDK:
   ```
   sudo dnf install java-25-openjdk-devel
   ```
   (or any newer `java-*-openjdk-devel` package)
2. Open a terminal in the project folder and make the wrapper executable (only needed once):
   ```
   chmod +x mvnw
   ```
3. Run the app:
   ```
   ./mvnw javafx:run
   ```
4. Run the tests:
   ```
   ./mvnw test
   ```

If `JAVA_HOME` is set, the wrapper uses that JDK; otherwise it uses `java` on your `PATH`.

## Other commands

| What | Windows | Fedora |
|---|---|---|
| Console demo only (no window) | `.\mvnw.cmd javafx:run "-Djavafx.args=--console"` | `./mvnw javafx:run -Djavafx.args=--console` |
| Benchmark table in the console | `.\mvnw.cmd javafx:run "-Djavafx.args=--benchmark"` | `./mvnw javafx:run -Djavafx.args=--benchmark` |
| Clean build + tests | `.\mvnw.cmd clean test` | `./mvnw clean test` |

Every normal start also prints the short console demo (reach before and after fact-checking)
in the terminal before the window opens.

## Database

The app creates `rumorsim.db` (SQLite) in the project folder on first run and fills it with the
generated 300-person network (fixed seed, so it is the same every time). The 12-person demo
network is built in code and is not stored in the `people` table. Every Spread on either network
is saved in the `simulations` table (its `network` column says `demo` or `full`) and shown in
the History tab. A database from an older version is upgraded automatically on start. To start
fresh, close the app and delete `rumorsim.db`; it is recreated on the next run.

## Using the app

The app opens on the **Network** tab with the small **Demo** network. The status bar at the
bottom narrates every action in plain English, e.g.
"Hop 2: Priya forwarded it to Rahul and Vikram (total 5)".

### Demo (12) | Full (300)

The switch at the top of the side panel chooses the network:

- **Demo (12):** 12 named people (Arun, Priya, Kavya, Rahul · Sneha, Vikram, Meera, Arjun ·
  Divya, Karthik, Anjali, Rohan) in 3 friend circles of 4. **Vikram** is the bridge: he is
  friends with Priya (circle 1) and Karthik (circle 3). One more ordinary link, Rahul–Sneha,
  joins circles 1 and 2. Names are shown next to the (larger) circles. Best for explaining.
- **Full (300):** the generated 300-person network with 6 friend circles and 10 influencers,
  stored in SQLite. Best for showing the real effect.

Each network keeps its own state, so you can switch back and forth.

### Guided demo

Press **Guided demo** (top-left of the network). A narration card opens at the bottom with
**Back** and **Next**. Each of the 6 steps runs the real code and highlights what changed:

| Step | What you see | Data structure |
|---|---|---|
| 1 | One person and their friends highlighted | Graph as an adjacency list, O(V + E) memory |
| 2 | Arun turns gold: he starts the rumour | Graph node lookup, O(1) |
| 3 | The rumour spreads; the **queue** is shown as name chips that fill and empty | BFS + queue, O(V + E) |
| 4 | The 3 most connected people pulse, with their friend counts | Max-heap, O(n + K log n) |
| 5 | They turn blue (fact-checked) and the rumour spreads again, smaller | BFS skipping blocked people |
| 6 | People coloured by group, plus the result card | Union-Find, O(α(n)) per operation |

In the demo network the queue animation shows every single dequeue; in the full network it
moves one hop at a time. It works in both networks.

### Doing it yourself

1. Click a person to make them the source, then press **Spread** (or **Step** for one hop at a time).
2. Set **K** with the slider and press **Fact-check top K** (uses the MaxHeap) or **K random**.
   Press **Spread** again: when it finishes, the **Statistics** card shows a result card,
   "Without fact-checking: X reached → With fact-checking: Y reached (−Z%)" and
   "Worst case (any starter): W people".
3. Turn on **Show groups** to colour people by Union-Find group; the largest group (red) is the
   worst-case reach.
4. **Results tab:** press **Compare** to plot influencers vs random people for K = 0 to 20
   (full network).
5. **Efficiency tab:** press **Run benchmark** (about 10 to 30 seconds) to time BFS vs
   Union-Find and sorting vs heap on networks of 500 to 10,000 people.
6. **History tab:** past runs from SQLite (both networks). **How It Works tab:** plain-English
   explanations.

Mouse: scroll to zoom, drag the background to pan, hover a person to see their friends,
**Fit to view** to reset.

## Project layout

```
src/main/java/com/rumorsim
├── Main.java        entry point (console demo, then the window)
├── ui               JavaFX screens: NetworkScreen (Demo/Full switch), NetworkView, SidePanel,
│                    SimulationController, GuidedDemo, ResultCard, tabs + styles.css in resources
├── service          NetworkService, SpreadService, FactCheckService, BenchmarkService, BfsReplay
├── dsa              Graph, IntQueue, BfsSpread, SpreadResult, MaxHeap, HeapEntry,
│                    CustomHashMap, UnionFind
├── dao              PersonDao, FriendshipDao, SimulationDao (plain JDBC)
├── model            Person, Friendship, SimulationResult
└── util             DBConnection, NetworkGenerator, DataSeeder, GraphLayout
src/main/resources/schema.sql
src/test/java/...    JUnit 5 tests
```

See `PROJECT_REPORT.md` for the full explanation, complexity analysis and viva notes.
