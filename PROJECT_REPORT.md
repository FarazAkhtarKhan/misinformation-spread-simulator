# Project Report: Misinformation Spread Simulator

PAMCA501 Data Structures and Algorithms, MCA Mini Project (30 marks).
This report follows the official rubric. Each section heading shows the marks it maps to.

All numbers in this report come from the real program: the default network (300 people,
seed 42), the Results tab (Compare, seed 99) and the Efficiency tab (Run benchmark).

---

## A. Problem Identification and Objectives (5 marks)

### A1. The real-world problem

A fake WhatsApp forward can reach thousands of people within hours, because everyone who gets
it forwards it to all their friends, and those friends forward it again. Fact-checkers are slow
and few: in the first hours they can only personally reach a handful of people.

So the practical question is:

> **Which few people should be fact-checked first so the rumour reaches as few people as possible?**

This matters because misinformation during elections, health scares (for example vaccine
rumours) or communal tension can cause real harm before any correction appears. If you can
only warn 10 people, choosing the *right* 10 makes a huge difference.

The project models the social network as a **graph** and uses data structures to answer:

1. How far does a rumour spread from a given person, and how fast (hop by hop)? → **BFS + queue**
2. Who are the most connected people (influencers)? → **Max-heap**
3. After fact-checking some people, what is the *worst possible* spread, whoever starts it? → **Union-Find**
4. Find a person by name instantly → **Hash map**

### A2. Objectives (numbered and measurable)

| # | Objective | Result achieved |
|---|---|---|
| 1 | Simulate a rumour from any chosen person on a 300-person network and report, for every person, the exact hop at which they receive it, in O(V + E) time. | Done with BFS. Verified by 7 BFS tests (levels, blocked people, hop groups). From Aditya_0: 300 people in 7 hops. |
| 2 | Find the top-K influencers in O(n + K log n) using a hand-written max-heap, giving exactly the same answer as sorting everyone. | Done. Benchmark column "Same answer = yes" for all 5 sizes; heap is about 16x faster than full sort at 10,000 people. |
| 3 | Reduce the worst-case reach by **at least 50%** by fact-checking **at most 5%** of people. | Fact-checking the top 10 influencers (3.3% of 300) cuts worst-case reach from **300 to 145 (−51.7%)**. With 16 people (5.3%): 300 → 94 (−68.7%). |
| 4 | Show that targeting influencers is better than targeting random people: with the same budget K = 10, influencer fact-checking must leave **at most half** the worst-case reach of random fact-checking. | Influencers: **145**; random (average of 10 tries): **290**. Exactly half. At K = 16: 94 vs 284 (about one third). |
| 5 | Compute the worst-case reach for *all* starting people with Union-Find at least **100x faster** than running BFS from every person, on 10,000 people. | 0.763 ms vs 3,684 ms: about **4,800x faster**, same answer. |

### A3. Scope

**The system does:**
- generate a realistic, repeatable social network (6 friend circles + 10 influencers) and store it in SQLite;
- show it as an interactive 2D graph (zoom, pan, hover, search by name);
- animate a rumour hop by hop from a person you click;
- fact-check (block) the top-K influencers or K random people and show the new spread;
- compute the number of separate groups and the worst-case reach with Union-Find;
- compare influencer vs random strategies for K = 0..20 (chart + table);
- benchmark the data structures on networks up to 10,000 people;
- save every spread run to a history table;
- explain itself: a small **Demo network** (12 named people) and a 6-step **Guided demo** that
  runs each data structure in turn, plus a result card and plain-English narration of every action.

**The system does not:**
- detect or classify fake news (no machine learning, no text analysis);
- use real WhatsApp or social media data (the network is generated);
- model people who ignore the message: everyone forwards to everyone (see Limitations).

---

## B. Data Structure Selection and Application (10 marks)

All five data structures are written by hand in the package `com.rumorsim.dsa` using only
primitive arrays and my own classes: no `ArrayList`, `HashMap`, `PriorityQueue` or any other
Java collection is used in that package.

**The tiny example network used in this section (6 people, 6 friendships):**

```
   Asha(0) ---- Bilal(1)
      \          /
       \        /
       Chitra(2) ---- Dev(3) ---- Esha(4) ---- Farid(5)
```

Friendships: 0–1, 0–2, 1–2, 2–3, 3–4, 4–5.

### B1. Graph as an adjacency list (`dsa/Graph.java`)

**What it is.** Every person gets a row (an `int[]`) holding the ids of their friends.
`friendCount[p]` says how many slots of row p are in use. When a row is full it is copied into
an array twice as big (the same idea as `ArrayList`, written by hand). An undirected friendship
a–b is stored twice: b in a's row and a in b's row.

**Worked example.**

```
friends[0] = [1, 2]        Asha:   Bilal, Chitra
friends[1] = [0, 2]        Bilal:  Asha, Chitra
friends[2] = [0, 1, 3]     Chitra: Asha, Bilal, Dev
friends[3] = [2, 4]        Dev:    Chitra, Esha
friends[4] = [3, 5]        Esha:   Dev, Farid
friends[5] = [4]           Farid:  Esha
```

`degree(2)` = 3 (Chitra has 3 friends). 12 numbers are stored in total (2 × 6 friendships).

**Where it is used.**
- Built once at start-up in `NetworkService` (constructor) from the database rows.
- Read by every algorithm: `BfsSpread.spread` (Spread / Step buttons), `FactCheckService.topInfluencers`
  (Fact-check top K), `FactCheckService.buildGroups` (Statistics card, Show groups), `GraphLayout.compute` (the picture).

**Why an adjacency list and not an adjacency matrix?**

| | Adjacency list (chosen) | Adjacency matrix |
|---|---|---|
| Memory | O(V + E): 300 people + 2 × 1,006 friendships ≈ 2,300 numbers | O(V²): 300 × 300 = **90,000** cells, 97% of them empty |
| List all friends of p (what BFS does) | O(deg(p)) | O(V): must scan the whole row |
| Whole BFS | O(V + E) | O(V²) |
| "Are a and b friends?" | O(deg(a)) | O(1) |

Our network is **sparse** (average 6.7 friends out of 299 possible), and the main operation is
"go through all friends of this person". The list wins on both memory and speed. The matrix only
wins at the "are a and b friends?" question, which we only need when adding friendships.

### B2. Queue for BFS (`dsa/IntQueue.java`, used by `dsa/BfsSpread.java`)

**What it is.** A first-in-first-out queue stored in a **circular array**. `head` points at the
next item to remove and `tail` at the next free slot; both wrap around to 0 at the end of the
array so freed space is reused. If it fills up it doubles.

**How BFS uses it (spreading from Asha, 0).**

| Step | Dequeue | Newly reached (level) | Queue after |
|---|---|---|---|
| start | – | Asha (0) | [Asha] |
| 1 | Asha | Bilal (1), Chitra (1) | [Bilal, Chitra] |
| 2 | Bilal | – (Asha, Chitra already reached) | [Chitra] |
| 3 | Chitra | Dev (2) | [Dev] |
| 4 | Dev | Esha (3) | [Esha] |
| 5 | Esha | Farid (4) | [Farid] |
| 6 | Farid | – | [] |

Result: `level = [0, 1, 1, 2, 3, 4]`, reach = 6, hops = 4.
With **Dev fact-checked** BFS skips him: reach = 3 (Asha, Bilal, Chitra), hops = 1, and
Esha and Farid have level −1 (never reached).

BFS also records `parent[p]` (who forwarded it to p; e.g. `parent[3] = 2`, Chitra told Dev),
which the UI uses to colour the exact edge the message travelled along, and `peopleAtHop[h]`
so the animation can show one hop every 0.5 s.

**Where it is used.** `BfsSpread.spread`, called from `SpreadService.spread` when you press
**Spread** or **Step** on the Network tab, and in the console demo. `BfsSpread.worstCaseReach`
(BFS from every person) is used only in the Efficiency tab as the slow comparison.

**Why a queue (BFS) and not a stack (DFS)?**
A queue is FIFO, so everyone at hop 1 is processed before anyone at hop 2. The first time BFS
reaches a person is therefore along a **shortest** path, which is exactly the hop at which the
rumour would really arrive.
A stack (DFS) dives down one chain first: from Asha it could go Asha → Bilal → Chitra and label
Chitra as "hop 2", although she is Asha's direct friend (hop 1). DFS still finds *who* is reached,
but gives **wrong hop counts**, and the hop-by-hop animation would be wrong.
Both cost O(V + E), so BFS gives correct hops for free.

Why my own circular array and not a plain array with a growing index? A plain array never reuses
the slots before `head`. Here each person is enqueued at most once, so capacity V would be
enough anyway, but the circular version is the general, reusable queue and is unit-tested
separately (`IntQueueTest`, including wrap-around while growing).

### B3. Max-heap (`dsa/MaxHeap.java`)

**What it is.** A complete binary tree stored level by level in two parallel arrays
(`personIds[]`, `degrees[]`). For index i: children at 2i+1 and 2i+2, parent at (i−1)/2.
**Heap rule:** a parent's degree is ≥ its children's, so the most-connected person is always at
index 0. Ties are broken by the smaller id so the result is always the same.

**Worked example.** Degrees: Asha 2, Bilal 2, Chitra 3, Dev 2, Esha 2, Farid 1.

`buildHeap` starts from the last non-leaf (index 2) and moves backwards, pushing each item down:
- index 2 (Chitra 3): child Farid 1 is smaller → stays.
- index 1 (Bilal 2): children Dev 2, Esha 2 → tie, Bilal has the smaller id → stays.
- index 0 (Asha 2): children Bilal 2, Chitra 3 → Chitra is bigger → swap.

```
array: [Chitra 3, Bilal 2, Asha 2, Dev 2, Esha 2, Farid 1]

              Chitra 3
             /        \
        Bilal 2      Asha 2
        /     \       /
     Dev 2  Esha 2  Farid 1
```

`extractMax()` → **Chitra**. Farid moves to the root and sinks: his children Bilal 2 and Asha 2
tie, Asha has the smaller id, so Farid swaps with Asha. Next `extractMax()` → **Asha**.
Top-2 influencers = Chitra, Asha.

**Where it is used.** `FactCheckService.topInfluencers(k)`: builds the heap from all people's
degrees with `buildHeap`, then calls `extractMax` K times. Used by the **Fact-check top K**
button, the **Top 10 influencers** list, the Results tab and the console demo.

**Why a heap and not sorting?**

| | Heap (chosen) | Sort everyone |
|---|---|---|
| Time for top K | O(n + K log n): buildHeap O(n) + K × extractMax O(log n) | O(n log n) |
| n = 10,000, K = 20 | ≈ 10,000 + 20 × 14 ≈ 10,300 steps | ≈ 10,000 × 14 ≈ 140,000 steps |
| Measured at 10,000 people | **0.175 ms** | 2.768 ms |

We only need the top 20 people, not the full order of all 10,000, so sorting does a lot of
wasted work. A heap is also the natural structure if degrees change and we must keep asking
"who is the biggest now?" (insert/extract are O(log n)).

### B4. Hash map with separate chaining (`dsa/CustomHashMap.java`)

**What it is.** An array of "buckets". To store a key, compute `hashCode()`, clear the sign bit,
take `% buckets.length` → that is the bucket. Each bucket holds a small linked list (chain) of
`Node(key, value, next)`, so two keys that land in the same bucket (a **collision**) are both
kept. When `size / buckets > 0.75` (the **load factor**), the bucket array is doubled and every
node is re-inserted (**rehash**), keeping chains short.

**Worked example** (real Java hash codes, 16 buckets, lower-case names):

| Key | hashCode | bucket = hash % 16 |
|---|---|---|
| asha | 3,003,563 | 11 |
| bilal | 93,740,016 | 0 |
| chitra | −1,361,392,001 → sign bit cleared | 15 |
| dev | 99,349 | 5 |
| esha | 3,122,727 | 7 |
| farid | 97,201,778 | 2 |

`get("dev")` → compute bucket 5 → look at only that one chain → value 3. No scan of the other names.
Collision example (tested): `"Aa"` and `"BB"` have the same Java hash code, so they share a bucket
and sit in the same chain; both are still found correctly.
Rehash example (tested): after the 13th key, 13 / 16 = 0.81 > 0.75 → the map grows to 32 buckets.

**Where it is used.** `NetworkService` fills it with lower-case name → person id. The **Search**
card calls `NetworkService.findIdByName`, which is one `CustomHashMap.get`, when you press Enter or
pick a suggestion; the view then centres on that person.
(The drop-down suggestions are a prefix search, "names starting with Pri", which a hash map cannot
do, so they come from a simple scan of the name list; the actual lookup goes through the hash map.)

**Why hashing and not linear search?**

| | Hash map (chosen) | Linear search over the list |
|---|---|---|
| Find by name | **O(1) average** (one short chain) | O(n): compare with up to 300 names |
| Worst case | O(n) if every key collides (very unlikely with the 0.75 load factor) | O(n) |
| Insert | O(1) average (amortised, including rehash) | O(1) |

A sorted array with binary search would give O(log n), but needs sorting and keeping it sorted;
the hash map is simpler and faster for exact lookups.

### B5. Union-Find / Disjoint Set Union ★ advanced ★ (`dsa/UnionFind.java`)

**What it is.** It keeps people in groups. Each group is a small tree; the tree's root is the
group's representative.
- `parent[p]`: p's parent (a root is its own parent);
- `rank[r]`: an upper bound on the height of r's tree;
- `size[r]`: number of people in r's group.

Operations:
- `find(p)`: follow parents to the root. **Path compression:** afterwards, point every person on
  that path straight at the root, so the next `find` is one step.
- `union(a, b)`: find both roots; if different, hang the root of the **shorter** tree (lower rank)
  under the taller one (**union by rank**), add the sizes, and reduce the group count by 1.
- `connected(a, b)`, `componentSize(p)`, `componentCount()`, `largestComponentSize()`.

With both tricks, m operations take **O(m · α(n))**. α is the inverse Ackermann function; it grows
so slowly that α(n) ≤ 4 for any n you could ever store, so each operation is effectively O(1).

**Worked example (Dev fact-checked).** Union every friendship where *both* people are not blocked:
0–1, 0–2, 1–2, 4–5 (2–3 and 3–4 are skipped because Dev is blocked).

```
start:        parent = [0,1,2,3,4,5]  rank = [0,0,0,0,0,0]  6 groups
union(0,1):   equal ranks → parent[1]=0, rank[0]=1, size[0]=2      5 groups
union(0,2):   rank 1 vs 0 → parent[2]=0, size[0]=3                 4 groups
union(1,2):   find(1)=0, find(2)=0 → same group, nothing to do
union(4,5):   equal ranks → parent[5]=4, rank[4]=1, size[4]=2      3 groups
final:        parent = [0,0,0,3,4,4]
groups: {Asha, Bilal, Chitra}  {Dev}  {Esha, Farid}   largest = 3
```

So the **worst-case reach is 3**: no matter who starts the rumour, at most 3 people get it.
Check with BFS: from Asha, reach = 3 (same as section B2). From Esha, reach = 2 = her group's size.

**Where it is used.** `FactCheckService.buildGroups` unions every friendship whose two people are
both unblocked. It runs after **Fact-check top K**, **K random** and **Clear**, and its results feed
the **Statistics** card (groups, largest group), the **Show groups** colouring (largest group in red),
the **Results** tab (Compare) and the **Efficiency** tab.

**Why Union-Find and not repeated BFS?**
BFS answers "how far does it spread from **this** person?". To know the worst case over **all**
possible starting people with BFS, you must run it from every person: O(V · (V + E)).
Union-Find answers it for **all** starting people at once in O(V + E · α(V)), because a rumour
starting anywhere in a group reaches exactly that whole group (proved by the test
`bfsReachEqualsUnionFindComponentSize`, which checks this for all 200 sources of a random graph).

| | Union-Find (chosen) | BFS from every person |
|---|---|---|
| Time | O(V + E · α(V)) | O(V · (V + E)) |
| Measured, 10,000 people | **0.763 ms** | 3,684 ms |

### B6. Seeing all five in the app: the Demo network and the Guided demo

The 300-person network proves the point but is too big to follow by eye. So the Network tab has a
**Demo (12) | Full (300)** switch at the top of the side panel.

**Demo network** (`NetworkGenerator.generateDemo`): 12 named people in 3 friend circles of 4.

```
 circle 1: Arun, Priya, Kavya, Rahul      circle 2: Sneha, Vikram, Meera, Arjun
 circle 3: Divya, Karthik, Anjali, Rohan

 links between circles:  Priya — Vikram — Karthik   (Vikram is the bridge)
                         Rahul — Sneha              (one ordinary link)
```

Friend counts: Vikram 5, Priya 4, Karthik 4, everyone else 2–3. So the max-heap's top 3 are
**Vikram, Priya, Karthik**. Fact-checking them cuts the worst case from **12 to 6** (−50%). The 6
are Arun, Kavya, Rahul, Sneha, Meera and Arjun, who are still joined by the Rahul–Sneha link.
That leftover link shows why the worst case is "the largest group" and not simply zero.

**Guided demo** (`ui/GuidedDemo`): a narration card with Back / Next. Every step calls the
real code through `SimulationController`, so the numbers are never faked.

| Step | Bold sentence | Data structure shown | Real code run |
|---|---|---|---|
| 1 | This is a social network… | Adjacency list: "Arun → [Priya, Kavya]" | `Graph.getFriends` |
| 2 | Arun starts a rumour. | Node lookup O(1) | `SimulationController.chooseSource` |
| 3 | BFS spreads it hop by hop using a queue. | Queue shown as name chips filling and emptying | `BfsSpread.spread` + `BfsReplay.replay` |
| 4 | The max-heap finds the most connected people. | Top 3 with friend counts, pulsing | `FactCheckService.topInfluencers` (MaxHeap) |
| 5 | We fact-check them… | Blue people; BFS skips them | `applyFactChecks` + BFS again |
| 6 | Union-Find shows the network split into groups… | Groups coloured + result card | `FactCheckService.buildGroups` (UnionFind) |

**How the queue animation stays honest.** `BfsSpread.spread` runs in one go, so the guided demo
cannot "watch" its queue. Instead, `service/BfsReplay` rebuilds the queue from the real result:
when BFS dequeues person *u*, it enqueues exactly the friends whose `parent` is *u*, in
adjacency-list order. Replaying that rule gives the same queue, in the same order, as the real
run. `BfsReplayTest` checks this: one dequeue per reached person, levels never go down, and
the queue ends empty. The DSA code itself was not changed for the demo.

**Result card** (`ui/ResultCard`): after any fact-check + spread, the Statistics card shows
"Without fact-checking: **X** reached → With fact-checking: **Y** reached (−Z%)" and
"Worst case (any starter): **W** people". X is a second BFS from the same source with nobody
blocked; W is the largest Union-Find group.

---

## C. Algorithm Design and Efficiency Analysis (5 marks)

### C1. Pseudocode

**BFS spread** (`BfsSpread.spread`)

```
spread(graph, source, blocked):
    for every person p: level[p] = -1, parent[p] = -1
    level[source] = 0
    queue = new IntQueue; queue.enqueue(source)
    reached = 1
    if blocked[source]: return (reached = 1, hops = 0)   // fact-checked source never forwards
    while queue is not empty:
        current = queue.dequeue()
        for each friend of current:
            if level[friend] == -1 and not blocked[friend]:
                level[friend]  = level[current] + 1
                parent[friend] = current
                queue.enqueue(friend)
                reached = reached + 1
    group people by level → peopleAtHop[0..hops]
    return (level, parent, peopleAtHop, reached)
```

**Top-K influencers via heap** (`FactCheckService.topInfluencers`, `MaxHeap`)

```
topInfluencers(k):
    ids[p] = p, degrees[p] = graph.degree(p)   for every p
    heap.buildHeap(ids, degrees)
    repeat k times: result.add(heap.extractMax().personId)
    return result

buildHeap(ids, keys):
    copy into the heap arrays, size = n
    for i = n/2 - 1 down to 0: heapifyDown(i)

extractMax():
    top = item[0]
    item[0] = item[size-1]; size = size - 1
    heapifyDown(0)
    return top

heapifyDown(i):
    loop:
        biggest = i among i, left(i)=2i+1, right(i)=2i+2   (more friends wins; tie → smaller id)
        if biggest == i: stop
        swap(i, biggest); i = biggest
```

**Union-Find grouping** (`FactCheckService.buildGroups`, `UnionFind`)

```
buildGroups(graph, blocked):
    uf = new UnionFind(n)            // everyone alone
    for each person p not blocked:
        for each friend q of p:
            if p < q and q not blocked:   // each friendship once
                uf.union(p, q)
    return uf        // uf.largestComponentSize() = worst-case reach

find(p):
    root = p; while parent[root] != root: root = parent[root]
    while p != root: next = parent[p]; parent[p] = root; p = next     // path compression
    return root

union(a, b):
    ra = find(a); rb = find(b); if ra == rb: return false
    if rank[ra] < rank[rb]: swap ra, rb
    parent[rb] = ra; size[ra] += size[rb]                             // union by rank
    if rank[ra] == rank[rb]: rank[ra]++
    groups--; largest = max(largest, size[ra])
    return true
```

### C2. Time and space complexity of every operation

| Structure | Operation | Time | Space |
|---|---|---|---|
| Graph | addPerson | O(1) amortised | O(1) amortised |
| | addFriendship (with duplicate check) | O(deg(a)) | O(1) amortised |
| | areFriends | O(deg(a)) | O(1) |
| | getFriends (copy) | O(deg) | O(deg) |
| | friendAt, degree, personCount | O(1) | O(1) |
| | whole graph | – | O(V + E) |
| IntQueue | enqueue | O(1) amortised | O(1) amortised |
| | dequeue, isEmpty, size | O(1) | O(1) |
| BfsSpread | spread, countReach | O(V + E) | O(V) |
| | worstCaseReach (BFS from everyone) | O(V · (V + E)) | O(V) |
| MaxHeap | insert | O(log n) | O(1) amortised |
| | extractMax | O(log n) | O(1) |
| | peek, size | O(1) | O(1) |
| | buildHeap | **O(n)** | O(n) |
| | top-K (buildHeap + K extractMax) | O(n + K log n) | O(n) |
| CustomHashMap | put | O(1) average, O(n) during a rehash (O(1) amortised) | O(1) amortised |
| | get, containsKey, remove | O(1) average, O(n) worst | O(1) |
| | size | O(1) | O(1) |
| UnionFind | constructor | O(n) | O(n) |
| | find, union, connected, componentSize | O(α(n)) amortised | O(1) |
| | componentCount, largestComponentSize | O(1) (kept up to date) | O(1) |
| | buildGroups (whole graph) | O(V + E · α(V)) | O(V) |

**Why buildHeap is O(n), not O(n log n):** half of the nodes are leaves and do no work, a quarter
can sink at most 1 level, an eighth at most 2 levels, and so on. Total work ≤ n/4·1 + n/8·2 +
n/16·3 + … < n.

### C3. Benchmark numbers (Efficiency tab, this machine)

Networks generated with the same rules (communities of ~50, one influencer per 30 people). The
top 5 influencers are fact-checked so the network is split into groups. Times are averages after
a warm-up run (BFS-all 1 run, Union-Find 20 runs, sort and heap 50 runs).

| People | Friendships | BFS from everyone (ms) O(n·(V+E)) | Union-Find (ms) O(E·α(n)) | Full sort (ms) O(n log n) | Heap top-20 (ms) O(n + K log n) | Same answer |
|---|---|---|---|---|---|---|
| 500 | 1,672 | 7.012 | 0.049 | 0.241 | 0.062 | yes |
| 1,000 | 3,378 | 33 | 0.048 | 0.370 | 0.078 | yes |
| 2,000 | 6,797 | 136 | 0.135 | 0.887 | 0.026 | yes |
| 5,000 | 16,972 | 910 | 0.375 | 1.422 | 0.091 | yes |
| 10,000 | 33,961 | 3,684 | 0.763 | 2.768 | 0.175 | yes |

(Times change a little on every run and on every computer; the shape stays the same.)

**Do the numbers match the theory?**
- **BFS from everyone** should grow like n × (V + E), i.e. roughly **4x** when n doubles (both
  factors double). 5,000 → 10,000: 910 → 3,684 ms = **4.05x**. ✔ Quadratic.
- **Union-Find** should grow roughly linearly. 5,000 → 10,000: 0.375 → 0.763 ms = **2.03x**. ✔ Linear.
- At 10,000 people Union-Find is about **4,800x faster** than BFS-from-everyone and gives the same answer.
- **Full sort** should grow like n log n (a bit more than 2x per doubling): 1.422 → 2.768 ms = 1.95x. ✔
- **Heap top-20** should grow about linearly and stay far below sorting: 0.091 → 0.175 ms = 1.9x,
  and it is about **16x faster** than sorting at 10,000 people. ✔
- Very small times (under 0.1 ms) are noisy: the Java JIT compiler and the CPU cache can make a
  bigger input look faster (e.g. heap at 2,000 vs 1,000). The trend over the full range still matches.

### C4. Influencer vs random results (Results tab)

Default network: 300 people, 1,006 friendships, average 6.7 friends, min 3, max 25.
Top 10 influencers have 19–25 friends; the 11th person has only 13.

| K | Top-K influencers (worst case) | K random people (avg of 10) |
|---|---|---|
| 0 | 300 | 300.0 |
| 1 … 9 | 299 … 291 | 299.0 … 291.0 |
| **10** | **145** | **290.0** |
| 11 | 145 | 289.0 |
| 12 | 145 | 288.0 |
| 13 | 144 | 287.0 |
| 14 | 143 | 286.0 |
| 15 | 142 | 285.0 |
| **16** | **94** | **284.0** |
| 17 | 94 | 283.0 |
| 18 | 94 | 282.0 |
| 19 | 94 | 281.0 |
| 20 | 93 | 279.9 |

**What this proves.**
1. **Fact-checking K random people barely helps.** Each random person only removes themselves
   (300 → 299 → 298 …). Random people are almost never the bridges between friend circles.
2. **Fact-checking influencers splits the network.** The 10 influencers are the main bridges
   between the 6 friend circles. Once all 10 are fact-checked (3.3% of people), the network falls
   apart into separate groups and the worst case halves: **300 → 145**.
3. **It is a threshold effect.** For K = 1 … 9 influencers do no better than random, because the
   remaining influencers still connect everything. You must cut *all* the bridges between two parts
   before the worst case drops. This is an honest and important finding: partial fact-checking of
   bridges is wasted.
4. **The second drop at K = 16** happens because the 16th most-connected person (Varun_171) is one
   end of one of only three ordinary friendships between different circles. Blocking him cuts
   another bridge: 145 → 94.

---

## D. Implementation and Code Quality (5 marks)

### D1. Architecture

```
            ┌──────────────────────────── ui (JavaFX) ────────────────────────────┐
            │ RumorSimApp ─ builds window, tabs, status bar                       │
            │ NetworkScreen ─ Demo/Full switch, one workspace per network         │
            │ NetworkView ─ circles + lines, zoom/pan, hover, colours by CSS class│
            │ SimulationController ─ source, fact-checks, spread, narration       │
            │ SidePanel   ─ Search / Simulation / Fact-checking / Statistics cards│
            │ GuidedDemo, ResultCard, Narration                                   │
            │ ResultsTab, EfficiencyTab, HistoryTab, HowItWorksTab, Ui (helpers)  │
            └───────────────┬─────────────────────────────────────────────────────┘
                            │ calls
            ┌───────────────▼────────────── service ─────────────────────────────┐
            │ NetworkService   ─ loads people/friendships, builds Graph + HashMap│
            │ SpreadService    ─ runs BFS, saves runs to SQLite                  │
            │ FactCheckService ─ top-K (heap), random K, Union-Find groups,      │
            │                    influencer-vs-random comparison                 │
            │ BenchmarkService ─ times BFS vs Union-Find, sort vs heap           │
            │ BfsReplay        ─ rebuilds the BFS queue steps for the guided demo│
            └──────┬────────────────────────┬─────────────────────────┬──────────┘
                   │ uses                   │ uses                    │ uses
     ┌─────────────▼──── dsa ─────────┐ ┌───▼──── dao ──────────┐ ┌───▼──── util ──────────┐
     │ Graph        adjacency list    │ │ PersonDao             │ │ DBConnection  JDBC + schema│
     │ IntQueue     circular queue    │ │ FriendshipDao         │ │ NetworkGenerator  seeded   │
     │ BfsSpread    BFS spread        │ │ SimulationDao         │ │ DataSeeder    first run    │
     │ SpreadResult BFS output        │ │ (PreparedStatement)   │ │ GraphLayout   force layout │
     │ MaxHeap, HeapEntry             │ └──────────┬────────────┘ └────────────────────────────┘
     │ CustomHashMap                  │            │
     │ UnionFind  ★                   │      ┌─────▼─────┐      model: Person, Friendship,
     └────────────────────────────────┘      │rumorsim.db│             SimulationResult (records)
                                             └───────────┘
```

One line per class:

| Package | Class | Job |
|---|---|---|
| (root) | `Main` | Entry point: prints the console demo, then opens the window (`--console`, `--benchmark` options). |
| ui | `RumorSimApp` | JavaFX `Application`: theme, loads both networks, builds the 5 tabs and status bar; narrates tab changes. |
| ui | `NetworkScreen` | The Network tab: "Demo (12) \| Full (300)" switch; one workspace (view, controller, side panel, guided demo) per network. |
| ui | `NetworkView` | Draws one `Circle` per person and one `Line` per friendship (plus name labels in demo mode); zoom, pan, hover highlight, tooltip, legend, spread colouring, pulse animation, guided-demo spotlight. |
| ui | `SimulationController` | Holds the simulation state and actions (choose source, Spread/Step with the 0.5 s `Timeline`, fact-check, groups, queue replay) and narrates each one. |
| ui | `SidePanel` | The four cards; its buttons call the controller and it redraws from the controller's state. |
| ui | `GuidedDemo` | The 6-step narration card with Back / Next and the queue chips. |
| ui | `ResultCard` | "Without → With (−Z%)" and "Worst case (any starter)". |
| ui | `Narration` | Turns lists of people into plain English ("Priya, Rahul and 5 others"). |
| ui | `ResultsTab` | Compare button → background `Task` → line chart + table of influencer vs random. |
| ui | `EfficiencyTab` | Run benchmark → background `Task` → two line charts + table with complexities. |
| ui | `HistoryTab` | Table of saved runs from SQLite, refreshed when the tab opens. |
| ui | `HowItWorksTab` | Plain-English explanation of each data structure. |
| ui | `Ui` | Small helpers to build cards and buttons consistently. |
| service | `NetworkService` | Holds people, the `Graph` and the `CustomHashMap`; name search. |
| service | `SpreadService` | Calls `BfsSpread`; saves each run via `SimulationDao`. |
| service | `FactCheckService` | Top-K with `MaxHeap`, random K, `buildGroups` with `UnionFind`, strategy comparison. |
| service | `BenchmarkService` | Generates large networks and times the four methods. |
| service | `BfsReplay` | Rebuilds the order of queue operations from a real BFS result (for the guided demo). |
| dsa | `Graph` | Adjacency list from int arrays. |
| dsa | `IntQueue` | Circular-array FIFO queue. |
| dsa | `BfsSpread` | BFS spread, reach counting, BFS-from-everyone. |
| dsa | `SpreadResult` | level[], parent[], peopleAtHop[][] of one BFS run. |
| dsa | `MaxHeap` / `HeapEntry` | Array binary max-heap of (personId, degree). |
| dsa | `CustomHashMap` | Separate-chaining hash map with rehash at 0.75. |
| dsa | `UnionFind` | Path compression + union by rank, group sizes. |
| dao | `PersonDao`, `FriendshipDao`, `SimulationDao` | Plain JDBC with `PreparedStatement`. |
| model | `Person`, `Friendship`, `SimulationResult` | Immutable records of table rows. |
| util | `DBConnection` | Opens `rumorsim.db`, runs `schema.sql`. |
| util | `NetworkGenerator` | Seeded 300-person network (communities, few bridges, influencers) and the hand-made 12-person demo network. |
| util | `DataSeeder` | Saves the generated network on the first run. |
| util | `GraphLayout` | Communities on a big circle + Fruchterman-Reingold inside each (wider spacing for the demo network). |

### D2. Tech stack and why

| Tool | Why |
|---|---|
| Java 25 (JDK 25+) | Course language; records make the model classes short. |
| Maven + Maven Wrapper | One command builds, tests and runs on Windows and Fedora; the wrapper downloads Maven itself, so only a JDK is needed. |
| JavaFX 25 (2D only) | Standard Java desktop UI; `Circle`/`Line` nodes are easy to colour, animate and click. |
| AtlantaFX (PrimerDark) | Modern dark theme for standard controls (cards, toggle switch, charts) without custom drawing. |
| Ikonli Feather icons | Clean line icons on buttons and card titles. |
| SQLite (sqlite-jdbc) | A single-file database: no server to install, works the same on both OSes. |
| Plain JDBC + PreparedStatement | Simple, explainable SQL; prepared statements prevent SQL injection. |
| JUnit 5 | Standard unit testing; run by `mvnw test`. |

### D3. Testing

**43 tests, all passing** (`.\mvnw.cmd clean test` → `Tests run: 43, Failures: 0, Errors: 0`).

| Test class | Tests | What it proves |
|---|---|---|
| `GraphTest` | 6 | ids are 0,1,2…; friendships stored both ways; duplicates and self-links ignored; getFriends/degree/friendAt correct; arrays grow past initial capacity; bad ids rejected. |
| `IntQueueTest` | 3 | FIFO order; wrap-around and growing keep the order; dequeue on empty fails. |
| `BfsSpreadTest` | 7 | Levels equal hop distances on a known graph; people grouped by hop; parent = who forwarded; a blocked person stops the spread; blocked source reaches only itself; countReach matches spread; BFS-from-everyone worst case. |
| `MaxHeapTest` | 4 | insert + extractMax gives descending order; buildHeap gives the same order (ties by smaller id); 1,000 random items always come out in order; empty heap fails. |
| `CustomHashMapTest` | 5 | put/get/containsKey; same key replaces value; remove deletes only that key; **rehash** happens exactly when load > 0.75 and keeps all 1,000 entries; colliding keys ("Aa", "BB") share a chain correctly. |
| `UnionFindTest` | 4 | everyone starts alone; union counts groups and sizes; find gives one root per group; **BFS reach from every source = that source's Union-Find group size** (random 200-person graph with blocked people), and BFS worst case = largest group. |
| `FactCheckServiceTest` | 5 | top-20 sorted by friends and nobody outside has more; random picks are distinct; no blocking = one group of 300; influencers beat random and at least halve the worst case at K = 10; name lookup is case-insensitive. |
| `NetworkGeneratorTest` | 4 | same seed → identical network; 300 people, 6 communities, ids in order; no self-links or duplicates; **demo network**: 12 people in 3 circles of 4, heap top 3 = Vikram, Priya, Karthik, Vikram alone is a bridge, fact-checking the top 3 gives worst case 6. |
| `BfsReplayTest` | 2 | the replayed queue starts with Arun → [Priya, Kavya]; one dequeue per reached person, levels never decrease, everyone enqueued is one hop further, the queue ends empty. |
| `DaoTest` | 3 | seeding fills an empty database only once (temporary DB file); simulations (with their `network`) are saved and read back newest first; an **old database** without the `network` column is upgraded and keeps its rows. |

Every class in `dsa` has its own test class (`SpreadResult` and `HeapEntry` are tested through
`BfsSpreadTest` and `MaxHeapTest`).

### D4. Database (`src/main/resources/schema.sql`, file `rumorsim.db`)

| Table | Columns | When it is used |
|---|---|---|
| `people` | id, name, community | Written once by `DataSeeder` on the first run; read by `NetworkService.loadFromDatabase` on every start. |
| `friendships` | person_a, person_b | Same as `people`. |
| `simulations` | id, source_id, k_blocked, strategy, people_reached, hops, largest_group, created_at, network | One row is inserted by `SpreadService.saveRun` every time a new spread is computed (Spread, Step or a guided-demo step); read by the History tab. `strategy` is `none`, `top-k` or `random`; `network` is `demo` or `full`, so History shows the right source name. |

The demo network lives only in code (`NetworkGenerator.generateDemo`), so `people` and
`friendships` hold just the 300-person network. `network` was added after the first version;
`DBConnection.initSchema` checks `pragma_table_info` and runs `ALTER TABLE … ADD COLUMN` on older
databases, so existing history is kept (marked `full`).

### D5. One full run, step by step

**Start-up**
1. `Main.main` → `NetworkService.loadFromDatabase()` → `DBConnection.initSchema()` runs `schema.sql`.
2. `DataSeeder.seedIfEmpty()`: on the first run, `NetworkGenerator.generateDefault()` creates 300
   people and 1,006 friendships; `PersonDao.insertAll` and `FriendshipDao.insertAll` save them.
3. `PersonDao.findAll` / `FriendshipDao.findAll` → `new NetworkService(...)` builds the `Graph`
   (`addPerson`, `addFriendship`) and the `CustomHashMap` (`put(name, id)`).
4. `Main.printConsoleDemo` prints reach before and after fact-checking.
5. `RumorSimApp.start` builds the demo network in memory (`NetworkGenerator.generateDemo`) →
   `new NetworkScreen` creates one workspace per network: `GraphLayout.compute` (force-directed) →
   `new NetworkView` (circles, lines, labels in demo mode) → `new SimulationController` (computes
   the Union-Find groups) → `new SidePanel` (top influencers with the heap) → `new GuidedDemo`.

**Click a source**
6. Clicking a circle → `NetworkView` mouse handler → `SimulationController.chooseSource(id)` →
   `NetworkView.setSource(id)` → `refreshColours()` (the person turns gold); the side panel
   redraws from the controller (`SidePanel.refresh`).

**Spread**
7. **Spread** → `SimulationController.startSpread()` → `ensureSpreadComputed()` →
   `SpreadService.spread(source, blocked)` → `BfsSpread.spread` (uses `IntQueue`) → `SpreadResult`.
8. `SpreadService.saveRun` → `SimulationDao.insert` (one row in `simulations`).
9. A `Timeline` fires every 0.5 s → `SimulationController.showHop(h)` → `NetworkView.showHop(h)`
   colours everyone with `level ≤ h` red, turns their `parent` edge red, pulses the new people
   (`ScaleTransition`); the status bar narrates each hop with the forwarders' names, e.g.
   "Hop 2: Priya forwarded it to Rahul and Vikram (total 5)".

**Fact-check**
10. **Fact-check top K** → `SimulationController.factCheckTopK(K)` → `FactCheckService.topInfluencers(K)`
    → `MaxHeap.buildHeap` + K × `MaxHeap.extractMax`.
11. `SimulationController.applyFactChecks` → `FactCheckService.toBlockedArray` →
    `FactCheckService.buildGroups` (`UnionFind.union` for every unblocked friendship) →
    `NetworkView.setBlocked` (blue + white ring) and `setGroups`; Statistics shows groups and
    largest group.

**Spread again**
12. Steps 7–9 run again with the new `blocked[]`: BFS skips fact-checked people, so fewer are
    reached (from Aditya_0: 300 people in 7 hops before, 96 people in 8 hops after the top 10).
    A second row is saved with strategy `top-k`. When the animation ends, `ResultCard` shows
    "Without fact-checking: 300 → With fact-checking: 96 (−68%)" and the worst case, 145.

---

## E. Demonstration, Presentation and Viva Voce (5 marks)

### E1. How to run

Only a JDK (25 or newer) is needed. The Maven Wrapper downloads Maven the first time.

**Windows** (PowerShell, in the project folder):
```
.\mvnw.cmd javafx:run        # run the app
.\mvnw.cmd test              # run the 43 tests
```

**Fedora:**
```
sudo dnf install java-25-openjdk-devel
chmod +x mvnw                # once
./mvnw javafx:run
./mvnw test
```

Console only: add `-Djavafx.args=--console` (demo) or `-Djavafx.args=--benchmark` (timings).
Delete `rumorsim.db` to start with an empty history (it is recreated automatically).

### E2. 3-minute demo script

The app opens on the 12-person **Demo** network. Use the Guided demo to explain, then the full
network to prove it.

| Time | Click / show | Say | Rubric |
|---|---|---|---|
| 0:00 | Window opens (Demo network). | "A fake forward spreads friend to friend; fact-checkers can reach only a few people. **Which few should we fact-check first?** Here are 12 people in 3 friend circles." | A (problem) |
| 0:15 | **Guided demo** → step 1. Then **Next** (step 2). | "Each person keeps an array of friends: an **adjacency list**, O(V+E) memory. Arun's row is just Priya and Kavya. Arun starts the rumour." | B (Graph) |
| 0:35 | **Next** (step 3). Point at the queue chips while they move. | "**BFS with a queue**: whoever got it first forwards first, so the hop numbers are shortest distances. Watch the queue fill at the back and empty at the front. All 12 hear it in 4 hops." | B, C (BFS) |
| 1:00 | **Next** (step 4). | "My **max-heap** gives the most connected people in O(n + K log n): Vikram 5, Priya 4, Karthik 4. Vikram is the bridge between circles." | B (heap) |
| 1:15 | **Next** (step 5). | "We fact-check those 3. BFS skips them, and the rumour now reaches only 6 people." | B, C |
| 1:30 | **Next** (step 6). Point at the result card. | "**Union-Find** groups everyone the rumour can travel between. The largest group, 6, is the worst case whoever starts it: 12 → 6, −50%. It answers all starting people at once." | B (Union-Find ★) |
| 1:50 | **Finish**. Switch to **Full (300)**, type "Suresh" in Search. | "Same code on 300 people. Search uses my own **hash map**, O(1) on average." | B (hash map) |
| 2:05 | Results tab → **Compare**. | "Same budget: 10 influencers cut the worst case from 300 to 145, 10 random people only to 290. Note the threshold: you must remove *all* bridges." | A (objectives met), C |
| 2:25 | Efficiency tab → **Run benchmark** (talk while it runs). | "At 10,000 people Union-Find is thousands of times faster than BFS from everyone, and the heap beats sorting. Both give the same answer, and the growth matches O(n²) vs O(n)." | C (efficiency) |
| 2:45 | History tab, then mention the tests. | "Every run, demo or full, is saved with plain JDBC. 43 JUnit tests, including one proving BFS reach equals the Union-Find group size." | D (quality) |

### E3. Likely viva questions with short answers

1. **Why does BFS give the hop count?**
   BFS uses a FIFO queue, so it finishes all people at distance 1 before any at distance 2. The
   first time it reaches someone is via a shortest path, and that distance is the hop at which the
   rumour arrives.

2. **Why not DFS?**
   DFS (stack/recursion) follows one long chain first, so it can reach a direct friend "late" and
   label them with the wrong hop. It finds who is reached but not when.

3. **Why Union-Find instead of BFS for the worst-case reach?**
   BFS gives the reach from one source. The worst case needs every source: V BFS runs,
   O(V·(V+E)). Union-Find groups everyone in one pass, O(V + E·α(V)); the largest group is the
   worst case. Measured: 0.76 ms vs 3,684 ms at 10,000 people.

4. **What is path compression?**
   During `find(p)`, after locating the root, every node on the path is made to point directly at
   the root. Later finds on those nodes take one step.

5. **What is union by rank and why use it with path compression?**
   When joining two trees, hang the shorter one (lower rank) under the taller one so height grows
   only when both are equal. Together with path compression, each operation costs O(α(n)).

6. **What is α(n)?**
   The inverse Ackermann function. It grows so slowly that it is at most 4 for any realistic n, so
   Union-Find operations are effectively constant time.

7. **Why does blocking a person need a rebuild, but unblocking is just a union?**
   Union-Find can only **merge** groups, never split them. Blocking removes a person's friendships,
   which may split a group, so we rebuild from scratch: O(V + E·α). Unblocking adds friendships back,
   which can only merge groups, so we just `union` that person with their unblocked friends:
   O(deg·α). (In the app, "Clear" also simply rebuilds, because rebuilding 300 people is instant.)

8. **Why is buildHeap O(n) and not O(n log n)?**
   It sifts down from the bottom up. Half the nodes are leaves (no work), a quarter move at most
   1 level, an eighth at most 2, … The sum n/4 + 2n/8 + 3n/16 + … is less than n.

9. **Why a heap instead of sorting?**
   We need only the top K. Heap: O(n + K log n). Sorting: O(n log n) for an order we mostly throw
   away. At 10,000 people the heap was about 16x faster. If we needed everyone in order, sorting
   would be fine.

10. **Why are the highest-degree people good targets, and when are they not?**
    They have the most friends, so they are often the bridges between friend circles; blocking them
    cuts the routes. They are **not** good targets when a hub's friends are all inside one circle
    (blocking them doesn't split anything), or when there are many alternative bridges: our Results
    show K = 1…9 influencers gain nothing until the last bridge is cut. Measures like betweenness
    centrality find bridges better, but are more expensive (O(V·E)).

11. **Adjacency list vs adjacency matrix?**
    List: O(V+E) memory and O(deg) to visit a person's friends; matrix: O(V²) memory and O(V) per
    person. Our network is sparse (6.7 friends of 299 possible), so the list is far better.

12. **How does your hash map handle collisions, and why rehash at 0.75?**
    Separate chaining: each bucket is a linked list. Above 0.75 entries per bucket on average, the
    array doubles and all keys are re-inserted, so chains stay short and lookups stay O(1) on
    average. 0.75 is the usual balance between wasted memory and long chains (Java's own HashMap
    uses it).

13. **What is the worst case of your hash map?**
    O(n), if all keys land in the same bucket (e.g. every key with the same hash code). Rehashing
    and a good `hashCode` make this very unlikely.

14. **How do you know BFS and Union-Find agree?**
    The JUnit test `bfsReachEqualsUnionFindComponentSize` builds a random graph with blocked people
    and checks, for every one of 200 sources, that BFS reach equals that source's Union-Find group
    size. The benchmark also checks "same answer" at every size.

15. **Why does fact-checking K random people lower the worst case by only K?**
    A random person is almost never a bridge. Removing them removes just that one person from the
    big group (300 → 299 → 298 …), while the group stays connected through everyone else.

16. **Why is your queue a circular array?**
    `dequeue` just moves `head` forward in O(1) (no shifting), and the slots before `head` are
    reused by wrapping `tail` around. It doubles if it ever fills.

17. **BFS runs in one go. How can the guided demo show the queue changing?**
    `BfsReplay` rebuilds it from the real result: when BFS dequeues *u* it enqueues exactly the
    friends whose `parent` is *u*, in adjacency-list order. Replaying that gives the same queue as
    the real run, and a JUnit test checks it. Nothing in the DSA code was changed for the demo.

18. **In the demo, why is the worst case 6 and not smaller after fact-checking 3 people?**
    The Rahul–Sneha friendship still joins circles 1 and 2 (minus Priya and Vikram): Arun, Kavya,
    Rahul, Sneha, Meera and Arjun form one group of 6. Fact-checking Rahul or Sneha as well would
    cut it further. The worst case is always the largest remaining group.

### E4. Limitations

- **Everyone forwards everything.** Real people ignore, delay or doubt messages. A probabilistic
  model (each friend forwards with probability p) would be more realistic but less explainable.
- **Fact-checking is perfect and instant.** A fact-checked person never receives or forwards the
  rumour; in reality corrections are partly believed and arrive late.
- **Static, synthetic network.** The network is generated (seed 42) and does not change over time.
- **Degree is a simple proxy for importance.** It works here because the generator makes influencers
  the bridges; in other networks betweenness or other centrality measures would choose better.
- **Union-Find cannot delete.** Every change of fact-checked people rebuilds the groups (instant for
  300 people, still only O(V + E·α) in general).
- **No timing model.** One hop = one step; real forwarding has delays.

### E5. Deviations from SPEC.md and other notes

- **JDK version:** CLAUDE.md mentions JDK 26; this machine has JDK 25.0.4. The project compiles with
  `<release>25</release>`, which works on JDK 25 and 26.
- **Blocked people are never reached.** SPEC says fact-checked people "do not forward it" and BFS
  "skips blocked people". I treat them as not receiving it at all (they recognise it as fake). This
  is what makes "BFS reach = Union-Find group size" exactly true. If the source itself is
  fact-checked, the reach is 1 (just the source).
- **Group count includes fact-checked people** as groups of one (e.g. 13 groups after fact-checking
  10 people: 10 single blocked people + 3 real groups).
- **Search suggestions** are a prefix scan of the name list (a hash map cannot answer "starts with");
  the actual lookup on Enter or selection is `CustomHashMap.get`.
- **Extra helper classes in `dsa`:** `IntQueue` (the "own array-based queue" SPEC asks for, in its own
  class so it can be tested), `SpreadResult` (BFS output) and `HeapEntry` (heap item).
- **Extra service:** `BenchmarkService` holds the Efficiency-tab measurements. The "full sort" side of
  the benchmark uses Java's `Arrays.sort` in the service package (allowed outside `dsa`), as the
  standard O(n log n) baseline.
- **AtlantaFX 2.1.0** is used (a newer 3.0.0 exists) because 2.1.0's API (Card, ToggleSwitch,
  PrimerDark) is stable and well documented.
- The **How It Works** sections are plain `VBox`es styled like cards in `styles.css`, because the
  AtlantaFX `Card` clipped long wrapped text.
- The **top-10 influencer list** shows fact-checked names in blue (a style class only), so you can
  see which influencers are currently blocked.
- `Main` accepts `--console` (demo only) and `--benchmark` (prints the benchmark table) so the
  numbers can be shown without the window.
- "Fact-check K random" uses a seeded random generator, so the sequence of random choices is the
  same every time the app starts.
- The Compare and benchmark results are shown but not stored in SQLite; only spread runs are saved
  (as SPEC's "every run" refers to simulation runs).

**Added after the first version (Demo network and Guided demo):**
- The Network tab now has a **Demo (12) | Full (300)** switch and **opens on Demo**. The Results
  and Efficiency tabs always use the full network (K up to 20 makes no sense with 12 people).
- The demo network is built in code, not stored in `people` / `friendships`. To tell runs apart,
  `simulations` gained a `network` column (`demo` / `full`); older databases are upgraded automatically.
- In the demo network the K slider goes up to 6 (default 3) and the influencer list shows the top 6,
  i.e. at most half the people.
- The UI logic moved from `SidePanel` into a new `SimulationController`, so the buttons and the
  Guided demo share one state. `BfsReplay`, `GuidedDemo`, `ResultCard` and `Narration` are new.
  **No class in `dsa` was changed.**
- Each guided step resets and rebuilds its state (so Back works), and every step that spreads the
  rumour saves a history row like a normal Spread.
- While the narration card is open the network is refitted into the space above it, so the card
  never hides anyone.
