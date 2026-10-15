package com.rumorsim.ui;

import com.rumorsim.dsa.Graph;
import com.rumorsim.dsa.SpreadResult;
import com.rumorsim.dsa.UnionFind;
import com.rumorsim.model.Person;
import com.rumorsim.service.NetworkService;
import com.rumorsim.util.GraphLayout;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;
import org.kordamp.ikonli.feather.Feather;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The 2D network picture: one {@link Circle} per person and one {@link Line} per friendship,
 * inside a {@link Pane} in a {@link Group} that is zoomed (scroll) and panned (drag).
 * Colours come from CSS classes in styles.css; this class only decides which class each
 * circle gets. In demo mode circles are bigger and every person has a name label.
 */
public class NetworkView extends StackPane {

    private static final double MIN_RADIUS = 4;
    private static final double MAX_RADIUS = 14;
    private static final double DEMO_MIN_RADIUS = 13;
    private static final double DEMO_MAX_RADIUS = 21;
    private static final double LABEL_GAP = 6;
    private static final double MIN_ZOOM = 0.25;
    private static final double MAX_ZOOM = 6;
    private static final double ZOOM_STEP = 1.15;
    private static final double FOCUS_ZOOM = 1.8;
    private static final double DIM_OPACITY = 0.2;
    private static final double FIT_MARGIN = 60;
    private static final int TINT_COUNT = 6;
    private static final Duration ZOOM_DURATION = Duration.millis(180);
    private static final Duration PULSE_DURATION = Duration.millis(160);

    private final NetworkService network;
    private final Graph graph;
    private final GraphLayout layout;
    private final boolean demo;
    private final Consumer<String> status;

    private final Circle[] circles;
    private final Text[] labels;   // only in demo mode, otherwise null entries
    private final Map<Long, Line> edgeLines = new HashMap<>();
    private final List<Line> spreadLines = new ArrayList<>();
    private final List<Line> highlightedLines = new ArrayList<>();

    private final Pane viewport = new Pane();
    private final Pane graphPane = new Pane();
    private final Group zoomGroup = new Group(graphPane);
    private final Translate translate = new Translate();
    private final Scale scale = new Scale(1, 1, 0, 0);
    private Timeline zoomAnimation;
    private double targetScale = 1;
    private double targetX;
    private double targetY;
    private double dragStartX;
    private double dragStartY;
    private boolean panning;
    private boolean userMovedView;
    private double reservedBottom;   // space covered by the guided-demo card, kept free when fitting

    private final Pane overlay = new Pane();
    private final VBox tooltipCard = new VBox();
    private final Label tooltipName = new Label();
    private final Label tooltipDetails = new Label();

    // What is currently shown.
    private int source = -1;
    private boolean[] blocked;
    private SpreadResult spread;
    private boolean[] shownReached;   // people currently drawn as "reached"
    private UnionFind groups;
    private boolean showGroups;
    private int spotlightCentre = -1;  // guided demo: keep this person + friends bright
    private int[] spotlightPeople;     // guided demo: keep these people bright
    private IntConsumer onPersonClicked = person -> { };

    public NetworkView(NetworkService network, GraphLayout layout, boolean demo, Consumer<String> status) {
        this.network = network;
        this.graph = network.graph();
        this.layout = layout;
        this.demo = demo;
        this.status = status;
        this.circles = new Circle[graph.personCount()];
        this.labels = new Text[graph.personCount()];
        this.blocked = new boolean[graph.personCount()];
        this.shownReached = new boolean[graph.personCount()];

        getStyleClass().add("network-view");
        buildEdges();
        buildPeople();

        graphPane.setPickOnBounds(false);
        zoomGroup.getTransforms().addAll(translate, scale);
        viewport.getChildren().add(zoomGroup);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(viewport.widthProperty());
        clip.heightProperty().bind(viewport.heightProperty());
        viewport.setClip(clip);
        installZoomAndPan();

        tooltipCard.getStyleClass().add("tooltip-card");
        tooltipName.getStyleClass().add("tooltip-name");
        tooltipDetails.getStyleClass().add("tooltip-details");
        tooltipCard.getChildren().addAll(tooltipName, tooltipDetails);
        tooltipCard.setVisible(false);
        tooltipCard.setManaged(false);
        overlay.getChildren().add(tooltipCard);
        overlay.setMouseTransparent(true);

        Button fitButton = Ui.button("Fit to view", Feather.MAXIMIZE);
        fitButton.setMaxWidth(Region.USE_PREF_SIZE);
        fitButton.setOnAction(event -> {
            userMovedView = false;
            fitToView(true);
            status.accept("Zoomed to show the whole network.");
        });

        getChildren().addAll(viewport, overlay);
        addOverlay(buildLegend(), Pos.BOTTOM_LEFT);
        addOverlay(fitButton, Pos.TOP_RIGHT);
        refreshColours();

        // Keep the whole network in view when the window is resized, until the user zooms or pans.
        viewport.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            if (!userMovedView && newBounds.getWidth() > 0 && newBounds.getHeight() > 0) {
                fitToView(false);
            }
        });
    }

    // ------------------------------------------------------------------ public API

    /** Places a node (button, card) on top of the network, in a corner or edge. */
    public void addOverlay(Node node, Pos position) {
        StackPane.setAlignment(node, position);
        StackPane.setMargin(node, new Insets(Ui.GAP));
        getChildren().add(node);
    }

    /** Called with the person's id when a circle is clicked. */
    public void setOnPersonClicked(IntConsumer handler) {
        this.onPersonClicked = handler;
    }

    /** Marks who starts the rumour (-1 = nobody). */
    public void setSource(int person) {
        source = person;
        refreshColours();
    }

    /** Marks fact-checked people. */
    public void setBlocked(boolean[] blockedPeople) {
        blocked = blockedPeople;
        refreshColours();
    }

    /** Sets the BFS result to show; nobody is coloured as reached until showHop / reveal. */
    public void setSpread(SpreadResult result) {
        spread = result;
        shownReached = new boolean[circles.length];
        refreshColours();
    }

    /** Removes all spread colouring. */
    public void clearSpread() {
        setSpread(null);
    }

    /** Colours everyone reached up to this hop, and pulses the people reached exactly at it. */
    public void showHop(int hop) {
        if (spread == null) {
            return;
        }
        for (int person = 0; person < circles.length; person++) {
            shownReached[person] = spread.levelOf(person) >= 0 && spread.levelOf(person) <= hop;
        }
        refreshColours();
        pulse(spread.peopleAtHop(hop));
    }

    /** Colours these people as reached (one BFS dequeue at a time) and pulses them. */
    public void reveal(int[] people) {
        for (int person : people) {
            shownReached[person] = true;
        }
        refreshColours();
        pulse(people);
    }

    /** Union-Find groups used by the "Show groups" colouring. */
    public void setGroups(UnionFind unionFind) {
        groups = unionFind;
        refreshColours();
    }

    /** Switches between normal colours and colouring by Union-Find group. */
    public void setShowGroups(boolean show) {
        showGroups = show;
        refreshColours();
    }

    /** Short "grow and shrink" animation on each person, to draw the eye. */
    public void pulse(int[] people) {
        for (int person : people) {
            ScaleTransition pulse = new ScaleTransition(PULSE_DURATION, circles[person]);
            pulse.setFromX(1.0);
            pulse.setFromY(1.0);
            pulse.setToX(1.4);
            pulse.setToY(1.4);
            pulse.setAutoReverse(true);
            pulse.setCycleCount(2);
            pulse.play();
        }
    }

    /** Guided demo: keep one person and their friends bright, dim everyone else. */
    public void spotlightFriends(int person) {
        spotlightCentre = person;
        spotlightPeople = null;
        restoreHighlight();
    }

    /** Guided demo: keep only these people bright, dim everyone else. */
    public void spotlight(int[] people) {
        spotlightCentre = -1;
        spotlightPeople = people;
        restoreHighlight();
    }

    /** Guided demo: everyone bright again. */
    public void clearSpotlight() {
        spotlightCentre = -1;
        spotlightPeople = null;
        restoreHighlight();
    }

    /** Centres the view on a person, zooms in a little and highlights their friends. */
    public void focusOn(int person) {
        userMovedView = true;
        double newScale = Math.max(targetScale, demo ? 1 : FOCUS_ZOOM);
        animateTo(newScale,
                viewport.getWidth() / 2 - layout.x(person) * newScale,
                viewport.getHeight() / 2 - layout.y(person) * newScale);
        highlight(person);
        pulse(new int[]{person});
    }

    /**
     * Keeps the bottom {@code pixels} of the view free (the guided-demo card sits there) and
     * refits the network into the space above it. 0 = use the whole view again.
     */
    public void reserveBottom(double pixels) {
        if (Math.abs(pixels - reservedBottom) < 1) {
            return;
        }
        reservedBottom = pixels;
        userMovedView = false;
        fitToView(true);
    }

    /** Zooms and pans so the whole network fits in the view (above any reserved space). */
    public void fitToView(boolean animate) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int person = 0; person < circles.length; person++) {
            minX = Math.min(minX, layout.x(person));
            minY = Math.min(minY, layout.y(person));
            maxX = Math.max(maxX, layout.x(person));
            maxY = Math.max(maxY, layout.y(person));
        }
        double width = maxX - minX + 2 * FIT_MARGIN;
        double height = maxY - minY + 2 * FIT_MARGIN;
        double freeHeight = Math.max(1, viewport.getHeight() - reservedBottom);
        double newScale = clamp(Math.min(viewport.getWidth() / width, freeHeight / height));
        double newX = viewport.getWidth() / 2 - (minX + maxX) / 2 * newScale;
        double newY = freeHeight / 2 - (minY + maxY) / 2 * newScale;
        if (animate) {
            animateTo(newScale, newX, newY);
        } else {
            jumpTo(newScale, newX, newY);
        }
    }

    // ------------------------------------------------------------------ building

    private void buildEdges() {
        for (int person = 0; person < graph.personCount(); person++) {
            for (int i = 0; i < graph.degree(person); i++) {
                int friend = graph.friendAt(person, i);
                if (person < friend) {
                    Line line = new Line(layout.x(person), layout.y(person), layout.x(friend), layout.y(friend));
                    line.getStyleClass().addAll("edge", demo ? "demo" : "full");
                    line.setMouseTransparent(true);
                    edgeLines.put(edgeKey(person, friend), line);
                    graphPane.getChildren().add(line);
                }
            }
        }
    }

    private void buildPeople() {
        int minDegree = Integer.MAX_VALUE;
        int maxDegree = 0;
        for (int person = 0; person < graph.personCount(); person++) {
            minDegree = Math.min(minDegree, graph.degree(person));
            maxDegree = Math.max(maxDegree, graph.degree(person));
        }
        double smallest = demo ? DEMO_MIN_RADIUS : MIN_RADIUS;
        double largest = demo ? DEMO_MAX_RADIUS : MAX_RADIUS;
        for (int person = 0; person < graph.personCount(); person++) {
            double share = maxDegree == minDegree ? 0
                    : (double) (graph.degree(person) - minDegree) / (maxDegree - minDegree);
            double radius = smallest + share * (largest - smallest);
            Circle circle = new Circle(layout.x(person), layout.y(person), radius);
            int id = person;
            circle.setOnMouseEntered(event -> {
                highlight(id);
                showTooltip(id, event);
            });
            circle.setOnMouseMoved(event -> showTooltip(id, event));
            circle.setOnMouseExited(event -> {
                restoreHighlight();
                tooltipCard.setVisible(false);
            });
            circle.setOnMouseClicked(event -> {
                if (event.isStillSincePress()) {
                    onPersonClicked.accept(id);
                }
            });
            circles[person] = circle;
            graphPane.getChildren().add(circle);
        }
        if (demo) {
            for (int person = 0; person < graph.personCount(); person++) {
                Text label = new Text(network.person(person).name());
                label.getStyleClass().add("person-label");
                label.setMouseTransparent(true);
                label.setX(layout.x(person) + circles[person].getRadius() + LABEL_GAP);
                label.setY(layout.y(person) + LABEL_GAP);
                labels[person] = label;
                graphPane.getChildren().add(label);
            }
        }
    }

    private VBox buildLegend() {
        VBox legend = new VBox(
                legendRow("community", "Not reached"),
                legendRow("reached", "Reached"),
                legendRow("source", "Source"),
                legendRow("blocked", "Fact-checked"));
        legend.getStyleClass().add("legend");
        legend.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        legend.setMouseTransparent(true);
        return legend;
    }

    private HBox legendRow(String styleClass, String text) {
        Circle dot = new Circle(5);
        dot.getStyleClass().addAll("legend-dot", styleClass);
        HBox row = new HBox(dot, new Label(text));
        row.getStyleClass().add("legend-row");
        return row;
    }

    // ------------------------------------------------------------------ colours

    /** Gives every circle exactly one state class and marks the edges the rumour used. */
    private void refreshColours() {
        int largestRoot = showGroups && groups != null ? findLargestRoot() : -1;
        int[] tintOfRoot = new int[circles.length];
        int nextTint = 0;
        for (int person = 0; person < circles.length; person++) {
            String state;
            if (blocked[person]) {
                state = "blocked";
            } else if (showGroups && groups != null) {
                int root = groups.find(person);
                if (root == largestRoot) {
                    state = "group-largest";
                } else {
                    if (tintOfRoot[root] == 0) {
                        tintOfRoot[root] = 1 + nextTint++ % TINT_COUNT;
                    }
                    state = "community-" + (tintOfRoot[root] - 1);
                }
            } else if (person == source) {
                state = "source";
            } else if (isReached(person)) {
                state = "reached";
            } else {
                state = "community-" + network.person(person).community() % TINT_COUNT;
            }
            circles[person].getStyleClass().setAll("person", state);
        }

        for (Line line : spreadLines) {
            line.getStyleClass().remove("edge-spread");
        }
        spreadLines.clear();
        if (spread != null && !showGroups) {
            for (int person = 0; person < circles.length; person++) {
                if (isReached(person) && spread.parentOf(person) >= 0) {
                    Line line = edgeLines.get(edgeKey(person, spread.parentOf(person)));
                    line.getStyleClass().add("edge-spread");
                    spreadLines.add(line);
                }
            }
        }
    }

    private boolean isReached(int person) {
        return spread != null && shownReached[person];
    }

    private int findLargestRoot() {
        for (int person = 0; person < circles.length; person++) {
            if (groups.componentSize(person) == groups.largestComponentSize()) {
                return groups.find(person);
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ highlight (hover + guided demo)

    /** Keeps the person and their friends bright and dims everyone else. */
    private void highlight(int person) {
        boolean[] lit = new boolean[circles.length];
        lit[person] = true;
        for (int i = 0; i < graph.degree(person); i++) {
            lit[graph.friendAt(person, i)] = true;
        }
        dimAllExcept(lit, person);
    }

    /** Back to the guided-demo spotlight if there is one, otherwise everyone bright. */
    private void restoreHighlight() {
        if (spotlightCentre >= 0) {
            highlight(spotlightCentre);
        } else if (spotlightPeople != null) {
            boolean[] lit = new boolean[circles.length];
            for (int person : spotlightPeople) {
                lit[person] = true;
            }
            dimAllExcept(lit, -1);
        } else {
            dimAllExcept(null, -1);
        }
    }

    /** lit == null means nobody is dimmed. Friendships of {@code centre} are drawn brighter. */
    private void dimAllExcept(boolean[] lit, int centre) {
        for (Line line : highlightedLines) {
            line.getStyleClass().remove("edge-highlight");
        }
        highlightedLines.clear();
        for (int person = 0; person < circles.length; person++) {
            double opacity = lit == null || lit[person] ? 1 : DIM_OPACITY;
            circles[person].setOpacity(opacity);
            if (labels[person] != null) {
                labels[person].setOpacity(opacity);
            }
        }
        for (Line line : edgeLines.values()) {
            line.setOpacity(lit == null ? 1 : DIM_OPACITY);
        }
        if (centre >= 0) {
            for (int i = 0; i < graph.degree(centre); i++) {
                Line line = edgeLines.get(edgeKey(centre, graph.friendAt(centre, i)));
                line.setOpacity(1);
                line.getStyleClass().add("edge-highlight");
                highlightedLines.add(line);
            }
        }
    }

    private void showTooltip(int person, MouseEvent event) {
        Person info = network.person(person);
        tooltipName.setText(info.name());
        tooltipDetails.setText(graph.degree(person) + " friends · circle " + (info.community() + 1)
                + "\n" + statusText(person));
        tooltipCard.setVisible(true);
        tooltipCard.autosize();
        Point2D local = overlay.sceneToLocal(event.getSceneX(), event.getSceneY());
        double x = Math.min(local.getX() + 14, overlay.getWidth() - tooltipCard.getWidth() - 4);
        double y = Math.min(local.getY() + 14, overlay.getHeight() - tooltipCard.getHeight() - 4);
        tooltipCard.relocate(Math.max(4, x), Math.max(4, y));
    }

    private String statusText(int person) {
        if (blocked[person]) {
            return "Fact-checked (will not forward)";
        }
        if (person == source) {
            return "Source of the rumour";
        }
        if (isReached(person)) {
            return "Reached at hop " + spread.levelOf(person);
        }
        return "Not reached";
    }

    // ------------------------------------------------------------------ zoom and pan

    private void installZoomAndPan() {
        viewport.addEventHandler(ScrollEvent.SCROLL, event -> {
            if (event.getDeltaY() != 0) {
                userMovedView = true;
                double factor = event.getDeltaY() > 0 ? ZOOM_STEP : 1 / ZOOM_STEP;
                zoomAt(event.getX(), event.getY(), factor);
            }
            event.consume();
        });
        viewport.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            panning = !(event.getTarget() instanceof Circle);
            if (panning) {
                restoreHighlight();
            }
            dragStartX = event.getX() - translate.getX();
            dragStartY = event.getY() - translate.getY();
        });
        viewport.addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> {
            if (panning) {
                userMovedView = true;
                jumpTo(targetScale, event.getX() - dragStartX, event.getY() - dragStartY);
            }
        });
        viewport.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> panning = false);
    }

    /** Zooms by {@code factor} keeping the point under the mouse fixed on screen. */
    private void zoomAt(double mouseX, double mouseY, double factor) {
        double newScale = clamp(targetScale * factor);
        double worldX = (mouseX - targetX) / targetScale;
        double worldY = (mouseY - targetY) / targetScale;
        animateTo(newScale, mouseX - worldX * newScale, mouseY - worldY * newScale);
    }

    private void animateTo(double newScale, double newX, double newY) {
        targetScale = newScale;
        targetX = newX;
        targetY = newY;
        if (zoomAnimation != null) {
            zoomAnimation.stop();
        }
        zoomAnimation = new Timeline(new KeyFrame(ZOOM_DURATION,
                new KeyValue(scale.xProperty(), newScale, Interpolator.EASE_OUT),
                new KeyValue(scale.yProperty(), newScale, Interpolator.EASE_OUT),
                new KeyValue(translate.xProperty(), newX, Interpolator.EASE_OUT),
                new KeyValue(translate.yProperty(), newY, Interpolator.EASE_OUT)));
        zoomAnimation.play();
    }

    private void jumpTo(double newScale, double newX, double newY) {
        if (zoomAnimation != null) {
            zoomAnimation.stop();
        }
        targetScale = newScale;
        targetX = newX;
        targetY = newY;
        scale.setX(newScale);
        scale.setY(newScale);
        translate.setX(newX);
        translate.setY(newY);
    }

    private static double clamp(double zoom) {
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom));
    }

    private long edgeKey(int a, int b) {
        int low = Math.min(a, b);
        int high = Math.max(a, b);
        return (long) low * graph.personCount() + high;
    }
}
