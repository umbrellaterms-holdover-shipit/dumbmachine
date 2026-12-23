package dumbmachine.ui;

import dumbmachine.core.DumbMachine;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.fxmisc.richtext.InlineCssTextArea;

public class DumbmachineApp extends Application {

    private DumbMachine machine;

    @Override
    public void start(Stage stage) throws Exception {

        machine = new DumbMachine();

        InlineCssTextArea editor = new InlineCssTextArea();

        editor.setWrapText(true);
        editor.replaceText("Hello, DumbMachine!");

        renderText(editor);

        editor.plainTextChanges().subscribe(change -> {
            renderText(editor);
        });

        stage.setTitle("DumbMachine V5");
        stage.setScene(new Scene(editor, 800, 600));
        stage.show();
    }

    private void renderText(InlineCssTextArea editor) {

        var classifications = machine.classify(editor.getText());

        editor.setStyle(0, editor.getLength(),
                "-fx-font-size: 48px; -fx-fill: black;");

        for (var fragment : classifications) {

            editor.setStyle(
                    fragment.start(),
                    fragment.end(),
                    "-fx-font-size: 48px; -fx-fill: "
                            + fragment.color() + ";"
            );
        }

        for (int i = 0; i < editor.getParagraphs().size(); i++) {
            editor.setParagraphStyle(i,
                    "-fx-text-alignment: center;");
        }
    }

    @Override
    public void stop() {
        machine.close();
    }
}