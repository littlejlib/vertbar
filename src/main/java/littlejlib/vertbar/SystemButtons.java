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

/// An extended stage draws the platform's own buttons at the top right of the window; height 0 hides them. JavaFX 27
/// renamed the method, hence the lookup by name.
final class SystemButtons {

    static void hide(Stage stage) {
        for (var name : new String[]{"setSystemButtonHeight", "setPrefButtonHeight"}) {
            try {
                HeaderBar.class.getMethod(name, Stage.class, double.class).invoke(null, stage, 0d);
                return;
            } catch (NoSuchMethodException renamed) {
                // try the other name
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("this JavaFX cannot hide the system window buttons");
    }
}
