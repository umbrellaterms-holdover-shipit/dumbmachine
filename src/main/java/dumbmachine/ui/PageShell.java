package dumbmachine.ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** REAL_CORPUS_ACCEPTANCE P4 (responsive GUI): one shared page shell for application screens.
 *  A page fills the window WIDTH (fit-to-width) and scrolls VERTICALLY as one document, so a
 *  small window never squeezes, clips or starves a GUI region — it just scrolls. Optional
 *  sticky top content (e.g. the Learn lifecycle Start/Pause/Resume/Stop bar) is hosted OUTSIDE
 *  the scrolled region so the primary controls stay reachable while the page scrolls. */
public final class PageShell {
    private PageShell(){}

    /** Wrap a page in the responsive shell: fit-to-width, independent vertical scroll. */
    public static ScrollPane wrap(Node page){
        var scroll=new ScrollPane(page);
        scroll.setFitToWidth(true);   // page width follows the viewport — no horizontal squeeze
        scroll.setFitToHeight(false); // vertical scrolling stays independent of content height
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(scroll,Priority.ALWAYS);
        return scroll;
    }

    /** Page with a sticky (non-scrolling) top region: controls stay visible while the page body
     *  scrolls beneath them. Used by the primary Learn workflow. */
    public static BorderPane stickyTop(Node sticky,Node page){
        var root=new BorderPane();
        root.setTop(sticky);
        root.setCenter(wrap(page));
        BorderPane.setMargin(sticky,new Insets(0,0,8,0));
        return root;
    }
}
