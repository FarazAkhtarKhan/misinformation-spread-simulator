# SPEC.md — Misinformation Spread Simulator (Lite)

## 1. Real-world problem
A fake WhatsApp forward can reach thousands of people within hours. Fact-checkers can only
reach a few people quickly. **Which few people should be fact-checked first so the rumour
reaches as few people as possible?**

The app:
1. Shows a social network as an interactive 2D graph
2. Lets me start a rumour from any person and watch it spread hop by hop
3. Ranks the most connected people (influencers)
4. Fact-checks (blocks) the top K influencers and shows how much smaller the spread becomes
5. Compares this against fact-checking K random people, to prove the strategy works

## 2. Network model
- **People** = nodes (default 300). **Friendships** = undirected edges.
- **NetworkGenerator** (fixed seed, so results are repeatable): about 6 communities (friend
  circles) with many links inside each community, a few links between communities, and
  ~10 "influencer" people with many more friends than average.
- **Spreading rule (keep it simple):** everyone who receives the message forwards it to all
  their friends in the next step. Fact-checked people do not forward it.

## 3. Data structures & algorithms (`com.rumorsim.dsa`)
No library collections in this package (see CLAUDE.md).

1. **Graph**: adjacency list built with my own arrays (resize when full).
   addPerson, addFriendship, getFriends, degree, personCount.
2. **BfsSpread**: BFS from the source person using my own array-based queue.
   - Skips blocked (fact-checked) people
   - Records `level[]` (the hop when each person received the message; -1 = never)
   - Returns: total people reached, number of hops, and the people reached at each hop
     (so the UI can animate one hop at a time)
3. **MaxHeap**: array-based binary heap of (personId, degree).
   insert, extractMax, peek, size, heapifyUp, heapifyDown, and **buildHeap(array)** using
   bottom-up heapify in O(n).
   Used to get the **top K influencers** (highest number of friends) in O(n + K log n),
   instead of sorting everyone in O(n log n).
4. **CustomHashMap\<K, V\>**: separate chaining, rehash at load factor > 0.75.
   put, get, containsKey, remove, size. Used for name → personId lookup (search box).
5. **UnionFind** ★ ADVANCED ★: arrays `parent[]`, `rank[]`, `size[]`.
   `find` with path compression, `union` by rank, `connected`, `componentSize`,
   `componentCount`, `largestComponentSize`.
   - Used after fact-checking: union every friendship where neither person is blocked.
   - **Why Union-Find and not BFS?** BFS answers "how far does it spread from THIS
     person". Union-Find answers it for ALL starting people at once:
     **worst-case reach = size of the largest group**, no matter who starts the rumour.
   - Javadoc must explain path compression, union by rank, and O(α(n)).

Tests: BFS levels on a small known graph, BFS with blocked people, heap order, hash-map
rehash, Union-Find component counts and sizes, and a check that the BFS reach from a source
equals that source's Union-Find component size.

## 4. Main flow
1. Click a person → they become the **source**
2. Press **Spread** → BfsSpread runs; the UI colours people hop by hop
3. Set K (slider 1–20) → press **Fact-check top K** → MaxHeap picks the top K influencers →
   they are marked blocked
4. Spread again → smaller reach
5. UnionFind computes the number of groups and the **largest group (worst-case reach)**
6. Press **Compare** → for K = 0…20, compute worst-case reach for (a) top-K influencers and
   (b) K random people (average of 10 random tries) → line chart
7. Every run is saved to SQLite

## 5. Database (`schema.sql`)
```sql
people(id INTEGER PK, name TEXT, community INTEGER)
friendships(person_a INTEGER, person_b INTEGER)
simulations(id INTEGER PK, source_id INTEGER, k_blocked INTEGER, strategy TEXT,
            people_reached INTEGER, hops INTEGER, largest_group INTEGER,
            created_at TEXT)
```
**DataSeeder:** on first run (empty tables), generate the network and save it.
People get simple generated names (e.g. "Arun_23", "Priya_7").

## 6. Interface (JavaFX 2D, no 3D)

### UI libraries (only these two, nothing else)
- **AtlantaFX** (`io.github.mkpaz:atlantafx-base`) with the **PrimerDark** theme: modern
  dark controls, cards, toggle switches, styled tables and charts
- **Ikonli** (`org.kordamp.ikonli:ikonli-javafx` + `ikonli-feather-pack`): clean line icons
  on buttons and section titles

### Design rules: clean, modern, not bloated
- **One accent colour** (rumour red/orange) plus the theme's neutrals. No rainbow UI, no
  gradients on panels, no splash screen, no pop-up dialogs except errors.
- Window: network view on the left (fills the space), one **side panel (~320 px)** on the
  right, made of 4 cards: **Search**, **Simulation**, **Fact-checking**, **Statistics**.
  The top-10 influencers list sits inside the Fact-checking card.
- Icons only on buttons and card titles. Short labels. Consistent 8/16 px spacing.
- A thin status bar at the bottom with one-line plain-English narration, e.g.
  "Hop 3: the rumour reached 41 new people (total 128)".
- A small legend overlay in the corner of the network view (4 colour dots + labels).
- Put all colours and spacing in one `styles.css` on top of AtlantaFX; no inline styles
  scattered through the code.

### Network view (Tab 1, the main screen)
- Drawn with plain JavaFX nodes: `Circle` per person, `Line` per friendship, in a `Pane`
  inside a `Group` that can be zoomed and panned. No Canvas, no 3D.
- **Layout:** communities are placed on a large circle; inside each community, people are
  arranged with a simple **force-directed layout** (Fruchterman-Reingold, ~300 iterations,
  computed once at startup in `util/GraphLayout.java`, fixed seed so it looks the same
  every run). This gives a natural, good-looking "social network" picture.
- **Style:**
  - Background: very dark (theme background)
  - Edges: thin (0.6 px), light grey at ~15% opacity, so the network looks like a web,
    not a mess
  - People: circle radius grows with number of friends (4–14 px); default fill is a soft
    muted tint per community (6 muted tints, low saturation)
  - Reached by the rumour: bright red/orange fill with a soft `DropShadow` glow; the edge
    the message travelled along turns red at higher opacity
  - Source: gold fill with a gold ring
  - Fact-checked: blue fill with a white ring (looks "shielded")
  - "Show groups" toggle: recolour people by Union-Find group (largest group highlighted in
    red, the rest in muted tints)
- **Interaction:**
  - Click a person → set as source
  - Hover a person → highlight that person and their friends, dim everyone else to ~20%
    opacity, show a small tooltip card (name, friends, community, status)
  - Scroll to zoom (smooth, clamped), drag the background to pan, "Fit to view" button
- **Spread animation:** one hop every 0.5 s using a `Timeline`; newly reached people do a
  quick pulse (`ScaleTransition` 1.0 → 1.4 → 1.0). "Step" advances one hop.

### Side panel (Tab 1)
- **Search card:** text field with suggestions, uses CustomHashMap; selecting a name centres
  the view on that person and highlights them
- **Simulation card:** Spread (play icon), Step, Reset
- **Fact-checking card:** K slider (1–20) with value label, "Fact-check top K",
  "Fact-check K random", "Clear", "Show groups" toggle switch, top-10 influencers list
  (name + friend count) from the MaxHeap
- **Statistics card:** people reached, hops, number of groups, largest group (worst-case
  reach), shown as large numbers with small labels

**Tab 2 – Results:** LineChart of worst-case reach vs K (influencers vs random) +
a TableView of the numbers.

**Tab 3 – Efficiency:** button "Run benchmark" (background Task) measuring actual running
time for networks of 500, 1,000, 2,000, 5,000 and 10,000 people:
- **Worst-case reach:** BFS from every person, O(n·(V+E)), vs Union-Find, O(E·α(n))
- **Top-K influencers (K = 20):** full sort, O(n log n), vs buildHeap + K extractMax,
  O(n + K log n)

Shows a LineChart per comparison plus a TableView of times (ms) next to the theoretical
complexity of each method.

**Tab 4 – History:** TableView of past simulations from SQLite.

**Tab 5 – How It Works:** short plain-English explanation of each DSA and where it is used.

## 7. Build phases (do all in one go; compile and test after each, fix before moving on)
1. pom.xml (JavaFX 25, AtlantaFX, Ikonli + Feather pack, sqlite-jdbc, JUnit 5,
   javafx-maven-plugin, surefire with native-access flags), folders, schema.sql,
   DBConnection, models, DAOs
2. dsa: Graph, BfsSpread, MaxHeap, CustomHashMap, UnionFind + tests
3. NetworkGenerator, DataSeeder, services; console demo in Main showing reach before and
   after fact-checking
4. GraphLayout (force-directed) + 2D network view + styles.css + zoom/pan + click/hover
   highlight + legend
5. Side panel: spread animation, fact-checking, show groups, stats, influencer list
6. Results, Efficiency, History and How It Works tabs
7. README.md: setup on Windows and Fedora (JDK only, via the Maven Wrapper), run/test commands

## 8. Final deliverable: PROJECT_REPORT.md
Plain English, for me to study before the viva. It is organised around the official
marking rubric (PAMCA501 Mini Project, 30 marks), so each section maps to marks:

**A. Problem Identification and Objectives (5 marks)**
1. The real-world problem, with why it matters
2. 4–5 clear, numbered, measurable objectives (e.g. "reduce worst-case reach by at least
   X% by fact-checking 5% of people")
3. Scope: what the system does and does not do (no fake-news detection)

**B. Data Structure Selection and Application (10 marks), the biggest section**
For EACH data structure (Graph/adjacency list, queue in BFS, MaxHeap, CustomHashMap,
UnionFind):
- what it is, in simple words, with a tiny worked example (e.g. 6 people)
- **where it is used** (file, method, and which button in the app)
- **why it was chosen over alternatives**: adjacency list vs adjacency matrix,
  queue vs stack (BFS vs DFS for hop counts), heap vs sorting, hashing vs linear search,
  Union-Find vs repeated BFS. Give the complexity of both options and the reason.

**C. Algorithm Design and Efficiency Analysis (5 marks)**
- Pseudocode for BFS spread, top-K via heap, and Union-Find grouping
- Time and space complexity table for every operation
- The actual benchmark numbers from the Efficiency tab, and whether they match the theory
- The influencer-vs-random results from the Results tab, and what they prove

**D. Implementation and Code Quality (5 marks)**
- Architecture: packages with an ASCII diagram, one line per class
- Tech stack and why each tool was chosen
- Testing: list of the JUnit tests and what each proves; final test count
- Database: each table and when it is used
- One full run, step by step: click source → spread → fact-check → spread again,
  naming the class and method at each step

**E. Demonstration, Presentation and Viva Voce (5 marks)**
- How to run on Windows and Fedora
- A 3-minute demo script: what to click and what to say, in an order that touches
  every rubric criterion
- 15 likely viva questions with short answers (e.g. why BFS gives hop count, why
  Union-Find instead of BFS for worst-case reach, path compression, union by rank, why
  blocking needs a rebuild but unblocking is just a union, why buildHeap is O(n), why
  highest-degree people are good targets and when they aren't)
- Limitations (e.g. everyone forwards; real people don't) and any deviations from SPEC.md
