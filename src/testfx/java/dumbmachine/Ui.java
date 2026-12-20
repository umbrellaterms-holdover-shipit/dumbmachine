package dumbmachine;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;

/** Test-fx helper for the deliberate session-budget renewal confirmation (REAL_CORPUS_ACCEPTANCE
 *  P0): changing the persisted session limit at Start opens a modal confirmation. Unattended smokes
 *  confirm it like an operator would — the dialog's nested event loop pumps runLater callbacks, so
 *  the dismissal can be driven from the test thread while the Start handler waits. */
public final class Ui {
    private Ui(){}

    /** Confirm the budget-renewal dialog if one is showing. Non-blocking; returns true when a
     *  dialog was found and confirmed (call again after a beat if more dialogs may queue). */
    public static boolean confirmRenewalIfShowing(){
        for(var w:Window.getWindows()){
            if(!(w instanceof javafx.stage.Stage st)||!st.isShowing()||st.getScene()==null)continue;
            if(st.getScene().getRoot() instanceof DialogPane pane){
                var ok=pane.lookupButton(ButtonType.OK);
                if(ok instanceof Button b){b.fire();return true;}
            }
        }
        return false;
    }
}
