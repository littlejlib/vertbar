package littlejlib.vertbar;

import module java.base;
import javafx.animation.*;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.stage.*;
import javafx.util.Duration;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.*;

/// Windows only, not a unit test: opens a real window, asks Windows what is at each part of the bar, presses the
/// buttons by window messages (the mouse is not moved) and writes a picture of the window to the given .ppm file.
/// With no argument, or `mac` for the mac button layout, it only opens the window, to be tried by hand.
public class NativeTrial extends Application {

    static final int WM_NCHITTEST = 0x84, WM_NCMOUSEMOVE = 0xA0, WM_NCLBUTTONDOWN = 0xA1, WM_NCLBUTTONUP = 0xA2;
    static final Linker LINKER = Linker.nativeLinker();
    static final SymbolLookup USER32 = SymbolLookup.libraryLookup("user32", Arena.global());
    static final MethodHandle
        FIND = of("FindWindowW", FunctionDescriptor.of(ADDRESS, ADDRESS, ADDRESS)),
        SEND = of("SendMessageW", FunctionDescriptor.of(JAVA_LONG, ADDRESS, JAVA_INT, JAVA_LONG, JAVA_LONG)),
        POST = of("PostMessageW", FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_LONG, JAVA_LONG));

    static MethodHandle of(String name, FunctionDescriptor d) {
        return LINKER.downcallHandle(USER32.find(name).orElseThrow(), d);
    }

    Stage stage;
    VertBar bar;
    Region below;
    MemorySegment hwnd;
    int closeRequests;

    public static void main(String[] args) {
        VertBar.prepare();
        launch(args);
    }

    @Override
    public void start(Stage s) {
        stage = s;
        stage.initStyle(StageStyle.EXTENDED);
        var mac = getParameters().getRaw().equals(List.of("mac"));
        bar = (mac ? new VertBar(stage, true) : new VertBar(stage)).title("FxTerm Tabs");
        below = new Region();
        var area = VertBar.dragArea(below);
        VBox.setVgrow(area, Priority.ALWAYS);
        var strip = new VBox(bar, new Button("a tab"), area);
        strip.setPrefWidth(236);
        strip.setStyle("-fx-background-color: #262b32;");
        var content = new Region();
        content.setStyle("-fx-background-color: #1b1f24;");
        HBox.setHgrow(content, Priority.ALWAYS);
        stage.setScene(new Scene(new HBox(strip, content), 760, 400, Color.BLACK));
        stage.setTitle("vertbar trial");
        var byHand = mac || getParameters().getRaw().isEmpty();
        if (!byHand) stage.setOnCloseRequest(e -> { closeRequests++; e.consume(); });
        stage.show();
        if (!byHand) after(1200, this::probe);
    }

    static void after(int millis, Runnable r) {
        var p = new PauseTransition(Duration.millis(millis));
        p.setOnFinished(e -> r.run());
        p.play();
    }

    long point(Node n) {
        var b = n.localToScreen(n.getBoundsInLocal());
        var x = (int) Math.round(b.getCenterX() * stage.getOutputScaleX());
        var y = (int) Math.round(b.getCenterY() * stage.getOutputScaleY());
        return (y & 0xffffL) << 16 | (x & 0xffffL);
    }

    long hit(Node n) {
        try {
            return (long) SEND.invokeExact(hwnd, WM_NCHITTEST, 0L, point(n));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    void click(Node n) {
        var code = hit(n);
        var at = point(n);
        for (var message : new int[]{WM_NCMOUSEMOVE, WM_NCLBUTTONDOWN, WM_NCLBUTTONUP}) {
            try {
                var ignored = (int) POST.invokeExact(hwnd, message, code, at);
            } catch (Throwable t) {
                throw new IllegalStateException(t);
            }
        }
    }

    Node node(String id) {
        return bar.lookup("#vertbar-" + id);
    }

    void probe() {
        try (var arena = Arena.ofConfined()) {
            hwnd = (MemorySegment) FIND.invokeExact(MemorySegment.NULL, arena.allocateFrom("vertbar trial", StandardCharsets.UTF_16LE));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
        System.out.println("hit codes (caption 2, client 1, min 8, max 9, close 20)");
        System.out.println("  title " + hit(bar.title) + ", empty strip below " + hit(below) + ", minimise " + hit(node("minimise"))
                + ", maximise " + hit(node("maximise")) + ", close " + hit(node("close")));
        picture();
        buttonClicks();
    }

    void buttonClicks() {
        click(node("maximise"));
        after(900, () -> {
            System.out.println("after maximise click: maximised=" + stage.isMaximized());
            click(node("maximise"));
            after(900, () -> {
                System.out.println("after restore click: maximised=" + stage.isMaximized());
                click(node("close"));
                after(600, () -> {
                    System.out.println("close requests=" + closeRequests);
                    click(node("minimise"));
                    after(900, () -> {
                        System.out.println("after minimise click: iconified=" + stage.isIconified());
                        Platform.exit();
                    });
                });
            });
        });
    }

    void picture() {
        var image = stage.getScene().snapshot(null);
        int w = (int) image.getWidth(), h = (int) image.getHeight();
        var out = new ByteArrayOutputStream();
        out.writeBytes(("P6 " + w + " " + h + " 255\n").getBytes());
        for (var y = 0; y < h; y++)
            for (var x = 0; x < w; x++) {
                var argb = image.getPixelReader().getArgb(x, y);
                out.write(argb >> 16);
                out.write(argb >> 8);
                out.write(argb);
            }
        try {
            Files.write(Path.of(getParameters().getRaw().getFirst()), out.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
