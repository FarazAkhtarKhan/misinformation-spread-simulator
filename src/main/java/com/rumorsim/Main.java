package com.rumorsim;

import com.rumorsim.dsa.BfsSpread;
import com.rumorsim.dsa.SpreadResult;
import com.rumorsim.dsa.UnionFind;
import com.rumorsim.model.Person;
import com.rumorsim.service.BenchmarkService;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import com.rumorsim.ui.RumorSimApp;
import javafx.application.Application;

import java.util.Random;

/**
 * Entry point. Prints a short console demo, then opens the JavaFX window.
 * <ul>
 *   <li>{@code --console}   only the console demo, no window</li>
 *   <li>{@code --benchmark} print the Efficiency benchmark table, no window</li>
 * </ul>
 */
public class Main {

    private static final int DEMO_K = 10;

    public static void main(String[] args) throws Exception {
        boolean consoleOnly = false;
        boolean benchmark = false;
        for (String arg : args) {
            consoleOnly |= arg.equals("--console");
            benchmark |= arg.equals("--benchmark");
        }
        if (benchmark) {
            printBenchmark();
            return;
        }
        printConsoleDemo(NetworkService.loadFromDatabase());
        if (!consoleOnly) {
            Application.launch(RumorSimApp.class, args);
        }
    }

    /** Spreads a rumour before and after fact-checking the top influencers and prints the numbers. */
    static void printConsoleDemo(NetworkService network) {
        FactCheckService factCheck = new FactCheckService(network.graph());
        int source = 0;
        Person sourcePerson = network.person(source);

        System.out.println("=== Misinformation Spread Simulator: console demo ===");
        System.out.printf("Network: %d people, %d friendships, %d communities%n",
                network.graph().personCount(), network.graph().friendshipCount(), network.communityCount());
        System.out.printf("Rumour starts at %s (%d friends)%n", sourcePerson.name(), network.graph().degree(source));

        boolean[] nobody = new boolean[network.graph().personCount()];
        printLine("No fact-checking", network, factCheck, source, nobody);

        int[] top = factCheck.topInfluencers(DEMO_K);
        StringBuilder names = new StringBuilder();
        for (int person : top) {
            names.append(String.format("%s (%d)  ", network.person(person).name(), network.graph().degree(person)));
        }
        System.out.println("Top " + DEMO_K + " influencers (MaxHeap): " + names.toString().trim());
        printLine("Fact-check top " + DEMO_K, network, factCheck, source, factCheck.toBlockedArray(top));

        int[] random = factCheck.randomPeople(DEMO_K, new Random(1));
        printLine("Fact-check " + DEMO_K + " random", network, factCheck, source, factCheck.toBlockedArray(random));
        System.out.println();
    }

    private static void printLine(String label, NetworkService network, FactCheckService factCheck,
                                  int source, boolean[] blocked) {
        SpreadResult spread = BfsSpread.spread(network.graph(), source, blocked);
        UnionFind groups = factCheck.buildGroups(blocked);
        System.out.printf("%-22s reach %3d people in %d hops | %3d groups, worst-case reach %3d%n",
                label + ":", spread.totalReached(), spread.hops(),
                groups.componentCount(), groups.largestComponentSize());
    }

    private static void printBenchmark() {
        BenchmarkService service = new BenchmarkService();
        System.out.println("people | friendships | BFS-all ms | Union-Find ms | sort ms | heap ms | same answer");
        for (int size : BenchmarkService.SIZES) {
            BenchmarkService.BenchmarkRow row = service.measure(size);
            System.out.printf("%6d | %11d | %10.3f | %13.4f | %7.4f | %7.4f | %s%n",
                    row.people(), row.friendships(), row.bfsAllMs(), row.unionFindMs(),
                    row.sortMs(), row.heapMs(), row.sameAnswer());
        }
    }
}
