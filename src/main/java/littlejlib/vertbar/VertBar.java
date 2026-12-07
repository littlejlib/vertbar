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

/// The title bar, to be put at the top of a window's vertical tab strip. The window buttons are anchored at the
/// right on every system (drawn as the coloured lights on a mac); the rest of the row is the app's. The platform moves,
/// maximises, snaps and resizes the window.
///
/// Needs a `StageStyle.EXTENDED` stage, and `VertBar.prepare()` before that stage is made.
public final class VertBar extends HeaderBar {

    static final double HEIGHT = 44, ICON = 28, MIN_TITLE = 50;
    static final PseudoClass INACTIVE = PseudoClass.getPseudoClass("inactive");

    final boolean mac;
    final Region buttons;
    final ImageView icon = new ImageView();
    final Label title = new Label();
    final HBox heading = new HBox(8, icon, title);
    final HBox row = new HBox();

    /// JavaFX 25 and 26 keep extended stages behind a preview switch.
    public static void prepare() {
        System.setProperty("javafx.enablePreview", "true");
        System.setProperty("javafx.suppressPreviewWarning", "true");
    }

    public VertBar(Stage stage) {
        this(stage, System.getProperty("os.name", "").toLowerCase().startsWith("mac"));
    }

    VertBar(Stage stage, boolean mac) {
        this.mac = mac;
        getStyleClass().add("vertbar");
        SystemButtons.hide(stage);
        setMinSize(0, HEIGHT);
        setPrefHeight(HEIGHT);

        icon.setFitWidth(ICON);
        icon.setFitHeight(ICON);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        icon.managedProperty().bind(icon.imageProperty().isNotNull());
        title.getStyleClass().add("vertbar-title");
        title.setMinWidth(0);
        heading.getStyleClass().add("vertbar-heading");
        buttons = new WindowButtons(stage, mac);
        content(heading);
        setDragType(heading, HeaderDragType.DRAGGABLE_SUBTREE);
        row.setMaxWidth(Double.MAX_VALUE);
        row.setMinWidth(0);
        row.setAlignment(Pos.TOP_LEFT);
        setDragType(row, HeaderDragType.DRAGGABLE);
        setCenter(row);

        stage.focusedProperty().subscribe(focused -> pseudoClassStateChanged(INACTIVE, !focused));
        widthProperty().subscribe(this::fitTitle);
        title.textProperty().subscribe(this::fitTitle);
    }

    public VertBar icon(Image image) {
        icon.setImage(image);
        fitTitle();
        return this;
    }

    public VertBar title(String text) {
        title.setText(text);
        return this;
    }

    /// Replaces the icon and title with the app's own row. Its empty parts drag the window and its controls work as
    /// usual; mark its labels and pictures with `draggable` to let them drag too.
    public VertBar content(Region node) {
        node.setMinWidth(0);
        node.setMaxSize(Double.MAX_VALUE, HEIGHT);
        node.setPrefHeight(HEIGHT);
        HBox.setHgrow(node, Priority.ALWAYS);
        setDragType(node, HeaderDragType.DRAGGABLE);
        row.getChildren().setAll(node, buttons);
        return this;
    }

    /// Wraps an empty area elsewhere in the strip so that it moves the window too. JavaFX honours dragging only
    /// inside a HeaderBar, hence the wrapper.
    public static HeaderBar dragArea(Region empty) {
        var area = new HeaderBar();
        empty.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setDragType(empty, HeaderDragType.DRAGGABLE_SUBTREE);
        area.setCenter(empty);
        area.setMinHeight(0);
        return area;
    }

    /// In a narrow strip the title goes altogether, leaving the icon.
    void fitTitle() {
        var room = getWidth() - buttons.prefWidth(-1) - (icon.getImage() == null ? 0 : ICON + 8) - 8;
        var fits = getWidth() == 0 || room >= Math.min(MIN_TITLE, title.prefWidth(-1));
        title.setVisible(fits);
        title.setManaged(fits);
    }

    @Override
    public String getUserAgentStylesheet() {
        return VertBar.class.getResource("vertbar.css").toExternalForm();
    }
}
