package littlejlib.vertbar;

import javafx.application.*;
import javafx.css.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javafx.stage.*;

/// Minimise, maximise or restore, close. The button types make the platform act on them, which on Windows 11 also
/// gives the snap layouts when the pointer rests on maximise. On a mac they are drawn as the coloured lights, in the
/// same places, so an app lays out its row once.
final class WindowButtons extends HBox {

    static final String
        MINIMISE = "M0 5.5 H10",
        MAXIMISE = "M0.5 0.5 H9.5 V9.5 H0.5 Z",
        RESTORE = "M0.5 2.5 H7.5 V9.5 H0.5 Z M2.5 2.5 V0.5 H9.5 V7.5 H7.5",
        CLOSE = "M0.5 0.5 L9.5 9.5 M9.5 0.5 L0.5 9.5";

    static final String
        MAC_MINIMISE = "M0 3 H6",
        MAC_MAXIMISE = "M0 3 H6 M3 0 V6",
        MAC_CLOSE = "M0.5 0.5 L5.5 5.5 M5.5 0.5 L0.5 5.5";

    WindowButtons(Stage stage, boolean mac) {
        getStyleClass().add("window-buttons");
        if (mac) getStyleClass().add("mac");
        var maximise = button("maximise", mac ? MAC_MAXIMISE : MAXIMISE, HeaderButtonType.MAXIMIZE);
        getChildren().addAll(button("minimise", mac ? MAC_MINIMISE : MINIMISE, HeaderButtonType.ICONIFY), maximise,
                button("close", mac ? MAC_CLOSE : CLOSE, HeaderButtonType.CLOSE));
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        var glyph = (SVGPath) maximise.getGraphic();
        // a mac takes a MAXIMIZE header button to full screen and hides all three there, so the mac one zooms itself
        if (mac) {
            HeaderBar.setButtonType(maximise, null);
            maximise.setOnAction(e -> stage.setMaximized(!stage.isMaximized()));
        }
        if (!mac) stage.maximizedProperty().subscribe(max -> glyph.setContent(max ? RESTORE : MAXIMISE));
    }

    static Button button(String name, String path, HeaderButtonType type) {
        var glyph = new SVGPath();
        glyph.setContent(path);
        var b = new Button(null, glyph);
        b.setId("vertbar-" + name);
        b.getStyleClass().setAll("window-button", name);
        b.setFocusTraversable(false);
        b.setAccessibleText(name);
        HeaderBar.setButtonType(b, type);
        return b;
    }
}
