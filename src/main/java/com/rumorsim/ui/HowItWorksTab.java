package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/** Tab 5: plain-English explanation of each data structure and where it is used. */
public class HowItWorksTab extends Tab {

    private static final double TEXT_WIDTH = 860;

    public HowItWorksTab() {
        super("How It Works");
        setGraphic(new FontIcon(Feather.BOOK_OPEN));

        Label title = new Label("Which few people should be fact-checked first?");
        title.getStyleClass().add(Styles.TITLE_3);
        Label intro = text("A fake forward spreads from friend to friend. Fact-checkers can only reach a few "
                + "people quickly. This app simulates the spread and shows that fact-checking the best-connected "
                + "people (influencers) shrinks the rumour far more than fact-checking random people. "
                + "It does not detect fake news; it only models how a message travels and how to stop it.");

        VBox page = new VBox(new VBox(title, intro),
                section(Feather.SHARE_2, "1. Graph (adjacency list)",
                        "Each person is a node and each friendship is an undirected edge. Every person keeps an "
                                + "array of their friends' ids, which grows (doubles) when full. This uses memory "
                                + "proportional to people + friendships, O(V + E). An adjacency matrix would need "
                                + "300 x 300 = 90,000 cells even though each person has only a handful of friends.",
                        "Used in: dsa/Graph.java, built by NetworkService at start-up; every algorithm below reads it."),
                section(Feather.RADIO, "2. Queue + Breadth-First Search (spreading the rumour)",
                        "BFS starts at the source and uses a first-in-first-out queue: everyone who got the "
                                + "message at hop 1 forwards it before anyone at hop 2. So the first time BFS "
                                + "reaches a person is the hop at which they would really receive it, stored in "
                                + "level[]. Fact-checked people are skipped. A stack (DFS) would chase one long "
                                + "chain first and give wrong hop numbers. Time O(V + E).",
                        "Used in: dsa/BfsSpread.java + dsa/IntQueue.java, when you press Spread or Step."),
                section(Feather.AWARD, "3. Max-heap (top-K influencers)",
                        "A binary tree stored in an array where every parent has at least as many friends "
                                + "as its children, so the most-connected person is always at the top. buildHeap "
                                + "arranges all n people in O(n) (bottom-up), then each extractMax costs O(log n). "
                                + "Getting the top K costs O(n + K log n) instead of sorting everyone, O(n log n).",
                        "Used in: dsa/MaxHeap.java via FactCheckService.topInfluencers, for \"Fact-check top K\" "
                                + "and the top-10 list."),
                section(Feather.SEARCH, "4. Hash map (search by name)",
                        "A name is turned into a number (its hash) that picks a bucket in an array, so a lookup "
                                + "jumps straight to the right place: O(1) on average instead of checking all "
                                + "300 names one by one, O(n). Names that land in the same bucket are chained in "
                                + "a small linked list. When the map is more than 75% full it doubles and "
                                + "re-inserts everything (rehash) so chains stay short.",
                        "Used in: dsa/CustomHashMap.java via NetworkService.findIdByName, in the Search card."),
                section(Feather.LAYERS, "5. Union-Find  ★ advanced ★  (worst-case reach)",
                        "After fact-checking, every friendship between two unblocked people is \"unioned\". "
                                + "People end up in groups; inside a group the rumour can reach everyone, and it "
                                + "can never cross into another group. So the largest group is the worst-case "
                                + "reach, no matter who starts the rumour. BFS answers this for one source; "
                                + "Union-Find answers it for all sources at once. Path compression (point everyone "
                                + "straight at the group's root) and union by rank (hang the shorter tree under "
                                + "the taller) make each operation almost O(1): O(α(n)), where α(n) ≤ 4 in practice. "
                                + "Fact-checked people count as groups of one.",
                        "Used in: dsa/UnionFind.java via FactCheckService.buildGroups, for the Statistics card, "
                                + "\"Show groups\", the Results tab and the Efficiency tab."));
        page.getStyleClass().add("tab-content");
        page.setMaxWidth(TEXT_WIDTH);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        setContent(scroll);
    }

    private static VBox section(Ikon icon, String heading, String body, String where) {
        Label whereLabel = new Label(where);
        whereLabel.getStyleClass().add("explain-where");
        whereLabel.setWrapText(true);
        whereLabel.setMinHeight(Region.USE_PREF_SIZE);
        Label title = new Label(heading, new FontIcon(icon));
        title.getStyleClass().add("card-title");
        // A plain VBox styled like a card: it sizes wrapped text correctly.
        VBox section = new VBox(title, text(body), whereLabel);
        section.getStyleClass().add("explain-card");
        return section;
    }

    private static Label text(String body) {
        Label label = new Label(body);
        label.getStyleClass().add("explain-text");
        label.setWrapText(true);
        label.setMinHeight(Region.USE_PREF_SIZE);   // let a wrapped label grow taller inside a Card
        return label;
    }
}
