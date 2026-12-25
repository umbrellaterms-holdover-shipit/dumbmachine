
package dumbmachine.ui;

import dumbmachine.core.IdentityGraph;

import dumbmachine.ui.labs.IdentityLab;
import dumbmachine.ui.labs.NeuralLab;
import dumbmachine.ui.labs.GrammarLab;
import dumbmachine.ui.labs.ProbabilityFieldLab;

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
    private GrammarLab grammarLab;
    private ProbabilityFieldLab probabilityFieldLab;

    @Override
    public void start(Stage stage) throws Exception {

        graph = new IdentityGraph(Path.of("data", "v6"));

        identityLab = new IdentityLab(graph);
        neuralLab = new NeuralLab(graph);
        grammarLab = new GrammarLab(graph);
        probabilityFieldLab = new ProbabilityFieldLab(graph);

        Tab identityTab = new Tab(
                "Lab 1: Identity",
                identityLab);

        Tab neuralTab = new Tab(
                "Lab 2: Neural",
                neuralLab);

        Tab grammarTab = new Tab(
                "Lab 3: Grammar",
                grammarLab);

        Tab probabilityFieldTab = new Tab(
                "Lab 4: Probability Field",
                probabilityFieldLab);

        TabPane tabs = new TabPane(
                identityTab,
                neuralTab,
                grammarTab,
                probabilityFieldTab);

        tabs.setTabClosingPolicy(
                TabPane.TabClosingPolicy.UNAVAILABLE);

        tabs.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, previous, selected) -> {

                    if (selected == identityTab) {

                        identityLab.refresh();

                    } else if (selected == neuralTab) {

                        neuralLab.refresh();

                    } else if (selected == grammarTab) {

                        grammarLab.refresh();

                    } else if (selected == probabilityFieldTab) {

                        probabilityFieldLab.refresh();
                    }
                });

        Scene scene = new Scene(tabs, 1150, 800);

        stage.setTitle("DumbMachine V6");
        stage.setMinWidth(750);
        stage.setMinHeight(500);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() throws Exception {

        try {

            if (probabilityFieldLab != null) {
                probabilityFieldLab.close();
            }

        } finally {

            try {

                if (grammarLab != null) {
                    grammarLab.close();
                }

            } finally {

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
    }

    public static void main(String[] args) {

        launch(args);
    }
}
