package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.util.concurrent.Executor;

public final class SettingsView {
    private SettingsView(){}
    /** Plain settings form; the secondary invalidation control needs a database path. */
    public static VBox open(){
        return open(Path.of("data","dumbmachine.db"),Runnable::run);
    }
    /** Settings form plus the secondary "Invalidate learning / Start fresh" control (Learn is primary). */
    public static VBox open(Path db,Executor worker){
        var settings=ModelSettings.current();
        var key=new PasswordField();key.setText(settings.key());
        if(ModelSettings.keySource().startsWith("AnaCat"))key.setText(ModelSettings.credential());key.setPromptText("Local OpenRouter API key");
        var author=new ModelPicker(settings.authorModel(),false);
        var oracle=new ModelPicker(settings.oracleModel(),false);
        var authorTokens=new TextField(Integer.toString(settings.authorTokens()));
        var oracleTokens=new TextField(Integer.toString(settings.oracleTokens()));
        var authorEffort=new ComboBox<String>();authorEffort.getItems().setAll(ModelSettings.EFFORTS);authorEffort.setValue(settings.authorEffort());
        var oracleEffort=new ComboBox<String>();oracleEffort.getItems().setAll(ModelSettings.EFFORTS);oracleEffort.setValue(settings.oracleEffort());
        var authorTimeout=new TextField(Integer.toString(settings.authorTimeoutSeconds()));
        var oracleTimeout=new TextField(Integer.toString(settings.oracleTimeoutSeconds()));
        var inference=new GridPane();inference.setHgap(10);inference.setVgap(8);
        inference.addRow(0,new Label("Role"),new Label("Max output tokens"),new Label("Reasoning effort"),new Label("Timeout (seconds)"));
        inference.addRow(1,new Label("Author"),authorTokens,authorEffort,authorTimeout);
        inference.addRow(2,new Label("Oracle"),oracleTokens,oracleEffort,oracleTimeout);
        var reset=new Button("Reset inference defaults");
        reset.setOnAction(resetEvent->{authorTokens.setText(Integer.toString(ModelSettings.DEFAULT_AUTHOR_TOKENS));oracleTokens.setText(Integer.toString(ModelSettings.DEFAULT_ORACLE_TOKENS));authorEffort.setValue("low");oracleEffort.setValue("low");authorTimeout.setText(Integer.toString(ModelSettings.DEFAULT_AUTHOR_TIMEOUT));oracleTimeout.setText(Integer.toString(ModelSettings.DEFAULT_ORACLE_TIMEOUT));});
        var inferenceNote=new Label("Token limits include reasoning and answer tokens. Default effort leaves the provider setting unchanged. Saved author token limits and models stay fixed in existing learning sessions; reasoning effort, request timeouts and oracle token limits are read at the start of each run/resume. Provider support varies. Larger limits can increase cost.");
        inferenceNote.setWrapText(true);
        var status=new Label("Key source: "+ModelSettings.keySource());status.setWrapText(true);
        var note=new Label("Saved locally in Documents/Dumbmachine/Settings/model.properties. The key is not encrypted. Before the first save, AnaCat settings are a read-only fallback; an inherited key displayed here is copied locally only if you save. An environment key also works. Existing experiments and sessions keep their original models; new views use these defaults.");note.setWrapText(true);
        var save=new Button("Save OpenRouter settings");
        var inherit=new Button("Copy AnaCat settings");
        var clear=new Button("Clear saved key");
        save.setOnAction(e->{
            try{
                new ModelSettings(key.getText(),author.value(),oracle.value(),Integer.parseInt(authorTokens.getText().strip()),Integer.parseInt(oracleTokens.getText().strip()),authorEffort.getValue(),oracleEffort.getValue(),Integer.parseInt(authorTimeout.getText().strip()),Integer.parseInt(oracleTimeout.getText().strip())).write(ModelSettings.path());
                status.setText("Settings saved. Key source: "+ModelSettings.keySource());
            }catch(Exception ex){status.setText("Could not save model settings: "+java.util.Objects.toString(ex.getMessage(),ex.getClass().getSimpleName()));}
        });
        inherit.setOnAction(e->{
            try{
                if(!java.nio.file.Files.isRegularFile(ModelSettings.anaCatPath()))throw new java.io.IOException("No AnaCat settings found");
                var p=new java.util.Properties();
                if(java.nio.file.Files.size(ModelSettings.anaCatPath())>32768)throw new java.io.IOException("Settings too large");
                try(var reader=java.nio.file.Files.newBufferedReader(ModelSettings.anaCatPath())){p.load(reader);}
                var model=p.getProperty("model",ModelSettings.DEFAULT_MODEL);
                var copy=new ModelSettings(p.getProperty("key",""),model,model);
                key.setText(copy.key());author.select(copy.authorModel());oracle.select(copy.oracleModel());
                status.setText("AnaCat values loaded into form. Save to apply locally; AnaCat remains unchanged.");
            }catch(Exception ex){status.setText("Could not load AnaCat settings.");}
        });
        clear.setOnAction(e->{key.clear();status.setText("Key cleared from form. Save to remove the local key and disable AnaCat fallback; environment key still works.");});
        var invalidateStatus=new Label();invalidateStatus.setWrapText(true);
        var invalidate=new Button("Invalidate learning / Start fresh");
        invalidate.setTooltip(new Tooltip("Archive current learned state under the old context and fork fresh active heads from the preserved root. No rows are deleted; the corpus, provenance, ledger and chat history stay byte-identical. Old learned state is read-only history, never used by the fresh context."));
        invalidate.setOnAction(e->{
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,
                "Invalidate learning and start fresh?\n\n• Current learned state is archived to quarantine_history under the old context.\n• Fresh sealed heads are forked from the preserved root under a new context.\n• Nothing is deleted; stale workers under the old context can no longer write into learning state.",
                ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            invalidate.setDisable(true);invalidateStatus.setText("Invalidating learning…");
            var task=new javafx.concurrent.Task<dumbmachine.learning.LearningContext.Reset>(){
                @Override protected dumbmachine.learning.LearningContext.Reset call()throws Exception{
                    try(var c=dumbmachine.persistence.Database.client(db)){return new dumbmachine.learning.LearningContext(c).reset("user initiated from Settings");}
                }};
            task.setOnSucceeded(done->{invalidate.setDisable(false);var r=task.getValue();
                invalidateStatus.setText("Learning invalidated: context "+r.contextKey()+", fresh heads for "+r.freshHeads().size()+" learner(s), "+r.archivedRows()+" archived row(s).");});
            task.setOnFailed(done->{invalidate.setDisable(false);invalidateStatus.setText("Invalidation failed: "+java.util.Objects.toString(task.getException().getMessage(),"unknown error"));});
            worker.execute(task);
        });
        var form=new VBox(10,new Label("OpenRouter settings"),new Label("API key"),key,new Label("Default theory author model"),author,new Label("Default validation / oracle model"),oracle,new Separator(),inference,inferenceNote,reset,new HBox(8,save,inherit,clear),status,note,
            new Separator(),new Label("Learning context"),invalidate,invalidateStatus);
        var scroll=new ScrollPane(form);scroll.setFitToWidth(true);var result=new VBox(scroll);VBox.setVgrow(scroll,Priority.ALWAYS);return result;
    }
}
