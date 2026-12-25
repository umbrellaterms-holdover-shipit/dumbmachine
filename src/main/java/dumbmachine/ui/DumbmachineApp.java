
package dumbmachine.ui;

import dumbmachine.core.IdentityGraph;
import dumbmachine.ui.labs.IdentityLab;
import dumbmachine.ui.labs.NeuralLab;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

import java.nio.file.Path;

public final class DumbmachineApp extends Application {

    private IdentityGraph graph;

    private IdentityLab identityLab;
    private NeuralLab neuralLab;

    @Override
    public void start(Stage stage) throws Exception {
        graph = new IdentityGraph(Path.of("data/v6"));

        identityLab = new IdentityLab(graph);
        neuralLab = new NeuralLab(graph);

        var tabs = new TabPane();

        tabs.setTabClosingPolicy(
                TabPane.TabClosingPolicy.UNAVAILABLE
        );

        var identityTab = new Tab("Lab 1: Identity", identityLab);
        var neuralTab = new Tab("Lab 2: Neural", neuralLab);

        identityTab.setOnSelectionChanged(event -> {
            if (identityTab.isSelected()) {
                identityLab.refresh();
            }
        });

        neuralTab.setOnSelectionChanged(event -> {
            if (neuralTab.isSelected()) {
                neuralLab.refresh();
            }
        });

        tabs.getTabs().addAll(identityTab, neuralTab);

        stage.setTitle("DumbMachine V6");
        stage.setScene(new Scene(tabs, 1150, 800));
        stage.setMinWidth(750);
        stage.setMinHeight(500);
        stage.show();
    }

    @Override
    public void stop() throws Exception {
        try {
            if (neuralLab != null) {
                neuralLab.close();
            }
        } finally {
            try {
                if (identityLab != null) {
                    identityLab.close();
                }
            } finally {
                if (graph != null) {
                    graph.close();
                }
            }
        }
    }
}
