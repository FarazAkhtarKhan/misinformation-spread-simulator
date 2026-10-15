package com.rumorsim.util;

import com.rumorsim.dsa.Graph;
import com.rumorsim.model.Person;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Computes x/y screen positions for every person, once at start-up.
 *
 * <p>Communities are placed evenly on a large circle. Inside each community the people are
 * arranged with the <b>Fruchterman-Reingold</b> force-directed algorithm: every pair of
 * people pushes apart (like magnets), every friendship pulls its two people together (like a
 * spring), and the maximum move per step ("temperature") shrinks each iteration until the
 * picture settles. A fixed seed makes the picture identical on every run.
 */
public final class GraphLayout {

    private static final int ITERATIONS = 300;
    /** Default distance scale: community radius = spacing * sqrt(size). Larger = more spread out. */
    public static final double DEFAULT_SPACING = 22.0;
    private static final double COMMUNITY_GAP = 90.0;  // empty space between neighbouring communities

    private final double[] x;
    private final double[] y;

    private GraphLayout(double[] x, double[] y) {
        this.x = x;
        this.y = y;
    }

    public double x(int person) {
        return x[person];
    }

    public double y(int person) {
        return y[person];
    }

    /** Computes the layout for the whole network with the default spacing. */
    public static GraphLayout compute(Graph graph, List<Person> people, int communityCount, long seed) {
        return compute(graph, people, communityCount, seed, DEFAULT_SPACING);
    }

    /** Computes the layout; {@code spacing} sets how far apart people are drawn. */
    public static GraphLayout compute(Graph graph, List<Person> people, int communityCount, long seed,
                                      double spacing) {
        Random random = new Random(seed);
        double[] x = new double[people.size()];
        double[] y = new double[people.size()];

        List<List<Integer>> members = new ArrayList<>();
        for (int c = 0; c < communityCount; c++) {
            members.add(new ArrayList<>());
        }
        for (Person person : people) {
            members.get(person.community()).add(person.id());
        }

        double largestRadius = 0;
        for (List<Integer> community : members) {
            largestRadius = Math.max(largestRadius, spacing * Math.sqrt(community.size()));
        }
        // Big circle just large enough that neighbouring communities do not overlap.
        double bigRadius = communityCount < 2 ? 0
                : (2 * largestRadius + COMMUNITY_GAP) / (2 * Math.sin(Math.PI / communityCount));

        for (int c = 0; c < communityCount; c++) {
            double angle = 2 * Math.PI * c / communityCount - Math.PI / 2;
            double centreX = bigRadius * Math.cos(angle);
            double centreY = bigRadius * Math.sin(angle);
            layoutCommunity(graph, members.get(c), centreX, centreY, spacing, x, y, random);
        }
        return new GraphLayout(x, y);
    }

    /** Fruchterman-Reingold inside one community, then moved to the community's centre. */
    private static void layoutCommunity(Graph graph, List<Integer> community, double centreX, double centreY,
                                        double spacing,
                                        double[] x, double[] y, Random random) {
        int m = community.size();
        if (m == 0) {
            return;
        }
        double radius = spacing * Math.sqrt(m);
        double idealDistance = Math.sqrt(Math.PI * radius * radius / m);

        int[] localIndex = new int[x.length];   // -1 = not in this community
        Arrays.fill(localIndex, -1);
        double[] posX = new double[m];
        double[] posY = new double[m];
        for (int i = 0; i < m; i++) {
            localIndex[community.get(i)] = i;
            posX[i] = (random.nextDouble() * 2 - 1) * radius;
            posY[i] = (random.nextDouble() * 2 - 1) * radius;
        }

        double[] moveX = new double[m];
        double[] moveY = new double[m];
        double startTemperature = radius / 4;
        for (int iteration = 0; iteration < ITERATIONS; iteration++) {
            double temperature = startTemperature * (1.0 - (double) iteration / ITERATIONS);
            for (int i = 0; i < m; i++) {
                moveX[i] = 0;
                moveY[i] = 0;
            }
            // Repulsion between every pair: force = k^2 / distance.
            for (int i = 0; i < m; i++) {
                for (int j = i + 1; j < m; j++) {
                    double dx = posX[i] - posX[j];
                    double dy = posY[i] - posY[j];
                    double distance = Math.max(0.01, Math.sqrt(dx * dx + dy * dy));
                    double force = idealDistance * idealDistance / distance;
                    moveX[i] += dx / distance * force;
                    moveY[i] += dy / distance * force;
                    moveX[j] -= dx / distance * force;
                    moveY[j] -= dy / distance * force;
                }
            }
            // Attraction along friendships inside the community: force = distance^2 / k.
            for (int i = 0; i < m; i++) {
                int person = community.get(i);
                for (int f = 0; f < graph.degree(person); f++) {
                    int friend = graph.friendAt(person, f);
                    if (friend < person || localIndex[friend] == -1) {
                        continue;
                    }
                    int j = localIndex[friend];
                    double dx = posX[i] - posX[j];
                    double dy = posY[i] - posY[j];
                    double distance = Math.max(0.01, Math.sqrt(dx * dx + dy * dy));
                    double force = distance * distance / idealDistance;
                    moveX[i] -= dx / distance * force;
                    moveY[i] -= dy / distance * force;
                    moveX[j] += dx / distance * force;
                    moveY[j] += dy / distance * force;
                }
            }
            // Move each person at most "temperature" and keep them inside the community circle.
            for (int i = 0; i < m; i++) {
                double length = Math.max(0.01, Math.sqrt(moveX[i] * moveX[i] + moveY[i] * moveY[i]));
                double step = Math.min(length, temperature);
                posX[i] += moveX[i] / length * step;
                posY[i] += moveY[i] / length * step;
                double fromCentre = Math.sqrt(posX[i] * posX[i] + posY[i] * posY[i]);
                if (fromCentre > radius) {
                    posX[i] = posX[i] / fromCentre * radius;
                    posY[i] = posY[i] / fromCentre * radius;
                }
            }
        }
        for (int i = 0; i < m; i++) {
            x[community.get(i)] = centreX + posX[i];
            y[community.get(i)] = centreY + posY[i];
        }
    }
}
