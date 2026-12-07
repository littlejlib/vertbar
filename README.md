# vertbar

A JavaFX title bar that sits at the top of a window's vertical tab strip. Minimise, maximise and close are anchored at the top right on every system (on a mac they are drawn as the coloured lights, in the same places); the rest of the row belongs to the app. The window is a native one: the platform moves, snaps, maximises and resizes it. No native code of our own, no `java.awt`.

Works with JavaFX 25, 26 and 27 (the app brings its own JavaFX).

## Use

```xml
<dependency>
    <groupId>io.github.littlejlib</groupId>
    <artifactId>littlejlib-vertbar</artifactId>
    <version>0.1</version>
</dependency>
```

Add your own `javafx-controls` dependency; the library does not bring one.

```java
VertBar.prepare();                          // first thing in main(), before launch()

stage.initStyle(StageStyle.EXTENDED);       // before the stage is shown
var bar = new VertBar(stage).icon(image).title("My App");
var strip = new VBox(bar, tabs);
```

- `content(region)` replaces the icon and title with the app's own row. Controls in it work as usual; its empty parts drag the window.
- `VertBar.dragArea(region)` wraps an empty area elsewhere in the strip so it drags the window too.
- In a narrow strip the title hides and the icon stays.
- Colours: set `-vertbar-fg` on `.vertbar` in the app's stylesheet (the default suits a dark strip).
- On a mac the green button maximises and restores the window; it does not go full screen.
- Close raises the stage's normal close request, so hiding to the tray in `setOnCloseRequest` keeps working.

## Check

`mvn test` runs headless (JavaFX 26 and later). `littlejlib.vertbar.NativeTrial` (Windows) checks a real window; with no argument it just opens one to try by hand. `MacTrial` is run on a Mac by the manual "Mac" workflow.
