package littlejlib.vertbar;

import module java.base;
import javafx.application.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.robot.Robot;
import javafx.stage.*;

/// For a mac with nobody at it (a build runner): opens a window, drives the real pointer over the bar, prints what
/// the window did and takes a screenshot of the whole screen after each step into the folder given.
public class MacTrial extends Application {

    Stage stage;
    VertBar bar;
    Robot robot;
    Path out;
    final AtomicInteger closeRequests = new AtomicInteger();

    public static void main(String[] args) {
        VertBar.prepare();
        launch(args);
    }

    @Override
    public void start(Stage s) {
        stage = s;
        out = Path.of(getParameters().getRaw().getFirst());
        stage.initStyle(StageStyle.EXTENDED);
        bar = new VertBar(stage).title("FxTerm Tabs");
        var strip = new VBox(bar, new Button("a tab"));
        strip.setPrefWidth(236);
        strip.setStyle("-fx-background-color: #262b32;");
        var content = new Region();
        content.setStyle("-fx-background-color: #1b1f24;");
        HBox.setHgrow(content, Priority.ALWAYS);
        stage.setScene(new Scene(new HBox(strip, content), 760, 400));
        stage.setOnCloseRequest(e -> { closeRequests.incrementAndGet(); e.consume(); });
        stage.setX(100);
        stage.setY(100);
        stage.show();
        stage.toFront();
        robot = new Robot();
        Thread.ofPlatform().start(this::run);
    }

    <T> T fx(Supplier<T> s) {
        var task = new FutureTask<>(s::get);
        Platform.runLater(task);
        try {
            return task.get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    void act(Runnable r, int millis) {
        fx(() -> { r.run(); return null; });
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    Point2D centre(Node n) {
        return fx(() -> {
            var b = n.localToScreen(n.getBoundsInLocal());
            return new Point2D(b.getCenterX(), b.getCenterY());
        });
    }

    Node button(String name) {
        return fx(() -> bar.lookup("#vertbar-" + name));
    }

    void move(Point2D p) {
        act(() -> robot.mouseMove(p), 800);
    }

    void click(String name) {
        move(centre(button(name)));
        act(() -> robot.mousePress(MouseButton.PRIMARY), 120);
        act(() -> robot.mouseRelease(MouseButton.PRIMARY), 1800);
    }

    void shot(String name) {
        try {
            new ProcessBuilder("screencapture", "-x", out.resolve(name + ".png").toString()).inheritIO().start().waitFor();
        } catch (Exception e) {
            System.out.println("no screenshot " + name + ": " + e);
        }
    }

    String window() {
        return fx(() -> "at " + (int) stage.getX() + "," + (int) stage.getY() + " size " + (int) stage.getWidth() + "x" + (int) stage.getHeight()
                + " maximised=" + stage.isMaximized() + " iconified=" + stage.isIconified());
    }

    void run() {
        try {
            act(() -> { }, 3000);
            System.out.println("start: " + window());
            shot("1-at-rest");
            move(centre(button("maximise")));
            shot("2-hover");

            var from = centre(fx(() -> bar.title));
            move(from);
            act(() -> robot.mousePress(MouseButton.PRIMARY), 300);
            for (var i = 1; i <= 10; i++) {
                var to = from.add(20 * i, 10 * i);
                act(() -> robot.mouseMove(to), 60);
            }
            act(() -> robot.mouseRelease(MouseButton.PRIMARY), 1000);
            System.out.println("after dragging the title by 200,100: " + window());
            shot("3-dragged");

            click("maximise");
            System.out.println("after the green button: " + window());
            shot("4-maximised");
            click("maximise");
            System.out.println("after the green button again: " + window());
            click("close");
            System.out.println("after the red button: close requests=" + closeRequests.get());
            click("minimise");
            System.out.println("after the yellow button: " + window());
            shot("5-minimised");
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            Platform.exit();
        }
    }
}
