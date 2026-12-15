package dumbmachine.ui;

import dumbmachine.settings.*;
import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;

/** AnaCat-style editable model selector. Public catalog requests are explicit, never inference. */
public final class ModelPicker extends VBox {
    private final ComboBox<String> choices=new ComboBox<>();
    private final Button load=new Button("Load OpenRouter models");
    private final Label status=new Label();
    private final boolean synthetic;
    public ModelPicker(String selected,boolean synthetic){
        super(4);this.synthetic=synthetic;
        choices.setEditable(true);choices.setPromptText("Select or enter model route");
        choices.setAccessibleText("OpenRouter model");choices.setVisibleRowCount(14);choices.setMaxWidth(Double.MAX_VALUE);
        choices.setPrefWidth(240);HBox.setHgrow(choices,Priority.ALWAYS);
        status.setWrapText(true);getChildren().addAll(new HBox(6,choices,load),status);
        select(selected);
        status.setText(ModelCatalog.cached().isEmpty()?"Known routes available offline.":ModelCatalog.cached().size()+" cached model IDs");
        // Refresh an existing picker with the shared in-memory catalog without making a request.
        choices.setOnShowing(e->{String current=value();select(current);});
        load.setOnAction(e->loadCatalog());
    }
    public String value(){return Objects.toString(choices.getEditor().getText(),"").strip();}
    public void select(String model){
        var ids=new LinkedHashSet<String>();if(model!=null&&!model.isBlank())ids.add(model);
        ids.add(ModelSettings.DEFAULT_MODEL);ids.add("openrouter/free");ids.add("openrouter/auto");
        if(synthetic)ids.add("fake/demo-v1");
        ids.addAll(ModelCatalog.cached());
        choices.getItems().setAll(ids);choices.setValue(model);choices.getEditor().setText(Objects.toString(model,""));
    }
    private void loadCatalog(){
        load.setDisable(true);status.setText("Loading public model IDs…");
        var thread=new Thread(()->{
            try{
                var ids=ModelCatalog.load();
                Platform.runLater(()->{select(value());load.setDisable(false);status.setText(ids.size()+" models loaded");});
            }catch(Exception ex){
                Platform.runLater(()->{load.setDisable(false);status.setText("Catalog unavailable; existing routes still usable.");});
            }
        },"dumbmachine-model-catalog");
        thread.setDaemon(true);thread.start();
    }
}
