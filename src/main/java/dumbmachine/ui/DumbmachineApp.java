package dumbmachine.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

public class DumbmachineApp extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("DumbMachine V5");
        stage.setScene(new Scene(new Pane(), 800, 600));
        stage.show();
    }
}
