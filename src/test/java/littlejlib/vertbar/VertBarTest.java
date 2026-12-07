package littlejlib.vertbar;

import module java.base;
import javafx.application.*;
import javafx.css.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javafx.stage.*;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class VertBarTest {

    @BeforeAll
    static void toolkit() throws InterruptedException {
        var up = new CountDownLatch(1);
        Platform.startup(up::countDown);
        assertTrue(up.await(20, TimeUnit.SECONDS));
    }

    static void fx(Runnable r) throws Exception {
        var task = new FutureTask<Void>(r, null);
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }

    static VertBar shown(double width, boolean mac) {
        var stage = new Stage(StageStyle.EXTENDED);
        var bar = new VertBar(stage, mac).icon(new WritableImage(32, 32)).title("FxTerm Tabs");
        var strip = new VBox(bar);
        strip.setMinWidth(width);
        strip.setMaxWidth(width);
        stage.setScene(new Scene(new HBox(strip), 600, 300));
        stage.show();
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().layout();
        stage.getScene().getRoot().layout();
        return bar;
    }

    static Bounds in(VertBar bar, String id) {
        var node = bar.lookup("#vertbar-" + id);
        return bar.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
    }

    @Test
    void windowsButtonsAreAnchoredTopRightInOrder() throws Exception {
        fx(() -> {
            for (var width : new double[]{160, 236, 316}) {
                var bar = shown(width, false);
                assertEquals(width, in(bar, "close").getMaxX(), 0.5);
                assertEquals(0, in(bar, "close").getMinY(), 0.5);
                assertTrue(in(bar, "minimise").getMaxX() <= in(bar, "maximise").getMinX() + 0.5);
                assertTrue(in(bar, "maximise").getMaxX() <= in(bar, "close").getMinX() + 0.5);
            }
        });
    }

    @Test
    void buttonsCarryTheirPlatformType() throws Exception {
        fx(() -> {
            var bar = shown(236, false);
            assertEquals(HeaderButtonType.ICONIFY, HeaderBar.getButtonType(bar.lookup("#vertbar-minimise")));
            assertEquals(HeaderButtonType.MAXIMIZE, HeaderBar.getButtonType(bar.lookup("#vertbar-maximise")));
            assertEquals(HeaderButtonType.CLOSE, HeaderBar.getButtonType(bar.lookup("#vertbar-close")));
        });
    }

    @Test
    void onAMacTheButtonsKeepTheSamePlaces() throws Exception {
        fx(() -> {
            var windows = shown(236, false);
            var mac = shown(236, true);
            for (var name : new String[]{"minimise", "maximise", "close"})
                assertEquals(in(windows, name), in(mac, name), name);
            assertEquals(windows.heading.getBoundsInParent(), mac.heading.getBoundsInParent());
        });
    }

    @Test
    void titleShowsWhenThereIsRoomAndHidesInANarrowStrip() throws Exception {
        fx(() -> {
            var wide = shown(236, false);
            assertTrue(wide.title.isVisible());
            assertTrue(wide.title.getWidth() >= wide.title.prefWidth(-1) - 0.5, "FxTerm Tabs is cut short at 236");
            assertFalse(shown(160, false).title.isVisible());
        });
    }

    @Test
    void anAppCanPutItsOwnRowThere() throws Exception {
        fx(() -> {
            var bar = shown(316, false);
            var own = new HBox(new TextField());
            bar.content(own);
            bar.layout();
            assertTrue(bar.row.getChildren().contains(own));
            assertTrue(own.getBoundsInParent().getMaxX() <= in(bar, "minimise").getMinX() + 0.5);
        });
    }
    /// What JavaFX itself decides a point of the window is; the platform's title bar behaviour follows from it.
    static String area(Node node) {
        try {
            var listener = Class.forName("javafx.scene.Scene$ScenePeerListener").getDeclaredConstructor(Scene.class);
            listener.setAccessible(true);
            var pick = listener.getDeclaringClass().getDeclaredMethod("pickHeaderArea", double.class, double.class);
            pick.setAccessible(true);
            var at = node.localToScene(node.getBoundsInLocal());
            return String.valueOf(pick.invoke(listener.newInstance(node.getScene()), at.getCenterX(), at.getCenterY()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void titleAndEmptyAreasDragButControlsDoNot() throws Exception {
        fx(() -> {
            var bar = shown(236, false);
            var strip = (VBox) bar.getParent();
            var tab = new Button("a tab");
            var empty = new Region();
            var below = VertBar.dragArea(empty);
            VBox.setVgrow(below, Priority.ALWAYS);
            strip.setPrefHeight(300);
            strip.getChildren().addAll(tab, below);
            bar.getScene().getRoot().applyCss();
            bar.getScene().getRoot().layout();
            bar.getScene().getRoot().layout();
            assertEquals("DRAGBAR", area(bar.title));
            assertEquals("DRAGBAR", area(empty));
            assertEquals("null", area(tab));
            assertEquals("CLOSE", area(bar.lookup("#vertbar-close")));
            var field = new TextField();
            bar.content(new HBox(field));
            bar.getScene().getRoot().applyCss();
            bar.getScene().getRoot().layout();
            assertNotEquals("DRAGBAR", area(field));
        });
    }

    @Test
    void eachSymbolSitsInTheMiddleOfItsButton() throws Exception {
        fx(() -> {
            var bar = shown(236, false);
            for (var name : new String[]{"minimise", "maximise", "close"}) {
                var button = (Button) bar.lookup("#vertbar-" + name);
                var glyph = button.getGraphic().getBoundsInParent();
                assertEquals(button.getWidth() / 2, glyph.getCenterX(), 1, name);
                assertEquals(button.getHeight() / 2, glyph.getCenterY(), 1, name);
            }
        });
    }

    @Test
    void onAMacTheGreenButtonZoomsInsteadOfGoingFullScreen() throws Exception {
        fx(() -> {
            var bar = shown(236, true);
            var green = (Button) bar.lookup("#vertbar-maximise");
            var stage = (Stage) bar.getScene().getWindow();
            assertNull(HeaderBar.getButtonType(green));
            green.fire();
            assertTrue(stage.isMaximized());
            assertFalse(stage.isFullScreen());
        });
    }
}
