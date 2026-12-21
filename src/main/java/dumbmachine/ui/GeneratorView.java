package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.generation.*;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Database;
import dumbmachine.oracle.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;

public final class GeneratorView {
    private GeneratorView(){}
    public static VBox open(Executor executor,Path db){
        var version=new TextField("1");var color=new TextField("0");var seed=new TextField("42");
        version.setPromptText("Version id");color.setPromptText("Color id");seed.setPromptText("Seed");
        var required=new TextField();required.setPromptText("Required tokens (repetition supported)");
        var positions=new TextField();positions.setPromptText("Optional positions: 1=red,3=run");
        var prefix=new TextField();prefix.setPromptText("Required literal prefix material");
        var min=new TextField("2");var max=new TextField("16");var depth=new TextField("4");
        var pool=new TextField("64");var cap=new TextField("500");var count=new TextField("100");
        var run=new Button("Generate locally");var demo=new Button("Install demonstration grammar");
        var queue=new Button("Queue outputs for validation");queue.setDisable(true);
        var exportName=new TextField();exportName.setPromptText("Output file name (.java)");
        var exportDir=new TextField();exportDir.setPromptText("Export folder");
        var browse=new Button("Browse…");var export=new Button("Export output");
        export.setDisable(true);
        var lastVersion=new long[]{0};
        var status=new Label("Select a grammar version and optional constraints. Color 0 means any.");
        status.setWrapText(true);
        status.setId("gen-status");
        var list=new ListView<Generator.Output>();
        list.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Generator.Output x,boolean empty){super.updateItem(x,empty);setText(empty||x==null?null:x.surface());}});
        var trace=new TextArea();trace.setEditable(false);trace.setPromptText("Select a result to inspect its derivation");
        list.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{
            trace.setText(b==null?"":b.trace());
            if(b!=null){exportName.setText(SourceExport.fileName(b.surface()));export.setDisable(b.derivation()==null);}
        });
        var grid=new GridPane();grid.setHgap(8);grid.setVgap(6);
        String[] labels={"Version ID","Color ID","Seed","Min tokens","Max tokens","Depth","Pool","Firing cap","Results"};
        TextField[] fields={version,color,seed,min,max,depth,pool,cap,count};
        for(int i=0;i<fields.length;i++){fields[i].setPrefColumnCount(7);grid.add(new Label(labels[i]),(i%3)*2,i/3);grid.add(fields[i],(i%3)*2+1,i/3);}
        var split=new SplitPane(list,trace);split.setDividerPositions(.48);
        var box=new VBox(10,grid,required,positions,prefix,new HBox(8,run,demo,queue),
            new HBox(8,new Label("Export:"),exportName,exportDir,browse,export),status,split);VBox.setVgrow(split,Priority.ALWAYS);
        demo.setOnAction(e->{
            run.setDisable(true);demo.setDisable(true);
            var task=new Task<DemoGrammar.Demo>(){@Override protected DemoGrammar.Demo call()throws Exception{try(var c=Database.client(db)){return DemoGrammar.install(c);}}};
            task.setOnSucceeded(x->{version.setText(""+task.getValue().version());color.setText(""+task.getValue().sentenceColor());status.setText("Demo installed. Generate to compose adjectives, nouns and verbs.");run.setDisable(false);demo.setDisable(false);});
            task.setOnFailed(x->{status.setText("Demo failed: "+task.getException());run.setDisable(false);demo.setDisable(false);});
            executor.execute(task);
        });
        run.setOnAction(e->{
            final Generator.Request request;
            try{
                var p=new HashMap<Integer,String>();
                if(!positions.getText().isBlank())for(String entry:positions.getText().split(",")){
                    var pair=entry.split("=",2);
                    if(pair.length!=2||pair[1].isBlank())throw new IllegalArgumentException("Use position=token");
                    p.put(Integer.parseInt(pair[0].strip()),pair[1].strip());
                }
                request=new Generator.Request(Long.parseLong(version.getText()),Long.parseLong(seed.getText()),Integer.parseInt(pool.getText()),Integer.parseInt(depth.getText()),Integer.parseInt(min.getText()),Integer.parseInt(max.getText()),Integer.parseInt(cap.getText()),Integer.parseInt(count.getText()),Long.parseLong(color.getText()),Tokenizer.tokenize(required.getText()).stream().map(Tokenizer.Token::surface).toList(),p,Duration.ofSeconds(30));
            }catch(RuntimeException failure){status.setText("Invalid request: "+failure.getMessage());return;}
            final String prefixF=prefix.getText()==null?null:prefix.getText().strip();
            run.setDisable(true);demo.setDisable(true);status.setText("Running bounded CLIPS inference…");list.getItems().clear();trace.clear();queue.setDisable(true);
            var task=new Task<Generator.Result>(){@Override protected Generator.Result call()throws Exception{try(var c=Database.client(db)){return new Generator(c).generate(request);}}};
            task.setOnSucceeded(x->{var r=task.getValue();
                // E2 prefix/material control: keep only results whose surface begins with the required literal prefix.
                var shown=(prefixF==null||prefixF.isEmpty())?r.outputs():r.outputs().stream().filter(o->o.surface().startsWith(prefixF)).toList();
                list.getItems().setAll(shown);lastVersion[0]=request.version();queue.setDisable(shown.isEmpty());
                status.setText(r.status()+" | "+shown.size()+" distinct results"+(prefixF!=null&&!prefixF.isEmpty()?" (prefix \""+prefixF+"\")":"")+" | "+r.firings()+" firings | "+r.candidates()+" new derivations"+(r.truncated()?" | bounded/truncated":""));run.setDisable(false);demo.setDisable(false);});
            task.setOnFailed(x->{status.setText("Generation failed: "+task.getException());run.setDisable(false);demo.setDisable(false);});
            executor.execute(task);
        });
        browse.setOnAction(e->{
            var chooser=new DirectoryChooser();
            if(!exportDir.getText().isBlank())chooser.setInitialDirectory(Path.of(exportDir.getText()).toFile());
            var choice=chooser.showDialog(list.getScene().getWindow());
            if(choice!=null)exportDir.setText(choice.toString());
        });
        export.setOnAction(e->{
            var selected=list.getSelectionModel().getSelectedItem();
            if(selected==null){status.setText("Select a generated result to export first.");return;}
            if(selected.derivation()==null){status.setText("Only derived (composed) results carry exact source bytes to export.");return;}
            final String name=exportName.getText();
            final String target=exportDir.getText();
            if(name.isBlank()||target.isBlank()){status.setText("Set an output file name and export folder first.");return;}
            // E2 safe overwrite: never silently clobber an existing file; ask first.
            if(Files.exists(Path.of(target).resolve(name))){
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"\""+name+"\" already exists in the export folder. Overwrite it?",
                    new ButtonType("Overwrite",ButtonBar.ButtonData.OK_DONE),new ButtonType("Cancel",ButtonBar.ButtonData.CANCEL_CLOSE));
                var choice=confirm.showAndWait();
                if(choice.isEmpty()||choice.get().getButtonData()!=ButtonBar.ButtonData.OK_DONE){status.setText("Export cancelled — existing file not overwritten.");return;}
            }
            export.setDisable(true);
            var task=new Task<Path>(){@Override protected Path call()throws Exception{
                try(var c=Database.client(db)){return SourceExport.write(c,Path.of(target),name,selected.derivation(),selected.surface(),true);}
            }};
            task.setOnSucceeded(x->{
                dumbmachine.telemetry.SessionTelemetry.event("generation.export",java.util.Map.of("version",lastVersion[0],"file",task.getValue().toString()));
                status.setText("Exported exact source bytes to "+task.getValue());export.setDisable(false);});
            task.setOnFailed(x->{status.setText("Export failed: "+task.getException().getMessage());export.setDisable(false);});
            executor.execute(task);
        });
        queue.setOnAction(e->{
            var dialog=new Dialog<OracleQueue.Config>();
            dialog.setTitle("Create validation experiment");
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
            var provider=new ComboBox<String>();provider.getItems().addAll("Synthetic demo (free)","OpenRouter");provider.setValue("Synthetic demo (free)");
            var model=new ModelPicker(ModelSettings.current().oracleModel(),false);
            var requests=new TextField("100");
            var spend=new TextField("30000");
            var reserve=new TextField("1000");
            var parallel=new TextField("4");
            var selector=new ComboBox<String>();selector.getItems().addAll("RANDOM","IMPACT");selector.setValue("IMPACT");
            var explore=new CheckBox("Explore adjacent-token rearrangements");explore.setSelected(true);
            var dialogFields=new GridPane();dialogFields.setHgap(8);dialogFields.setVgap(8);
            String[] names={"Oracle","Model","Request cap (0 unlimited)","Spend cap (µ$, -1 unlimited)","Reservation per call (µ$)","Parallelism","Selector"};
            javafx.scene.Node[] values={provider,model,requests,spend,reserve,parallel,selector};
            for(int i=0;i<names.length;i++){dialogFields.add(new Label(names[i]),0,i);dialogFields.add(values[i],1,i);}
            var note=new Label("1,000 µ$ = $0.001. Spend cap uses estimates; provider charges can exceed reservations. No calls until Run / resume in Experiments.");note.setWrapText(true);
            dialog.getDialogPane().setContent(new VBox(10,dialogFields,explore,note));
            dialog.setResultConverter(button->{
                if(button!=ButtonType.OK)return null;
                try{
                    boolean fake=provider.getValue().startsWith("Synthetic");
                    if(!fake&&!ModelSettings.compatibleModel(model.value()))throw new IllegalArgumentException("Choose a valid OpenRouter route");
                    return new OracleQueue.Config(fake?new FakeOracle().version():OpenRouterOracle.versionFor(model.value()),Integer.parseInt(requests.getText()),Long.parseLong(spend.getText()),fake?0:Long.parseLong(reserve.getText()),selector.getValue(),Integer.parseInt(parallel.getText()));
                }catch(RuntimeException x){status.setText("Invalid experiment settings: "+x.getMessage());return null;}
            });
            var config=dialog.showAndWait();if(config.isEmpty())return;
            boolean includeMutations=explore.isSelected();
            var candidates=list.getItems().stream().map(Generator.Output::surface).toList();
            long grammar=lastVersion[0];
            queue.setDisable(true);
            var task=new Task<Long>(){@Override protected Long call()throws Exception{
                try(var c=Database.client(db)){return new OracleQueue(c).create(grammar,candidates,config.get(),42,includeMutations);}
            }};
            task.setOnSucceeded(x->{status.setText("Experiment "+task.getValue()+" saved. Open Experiments to run it.");queue.setDisable(false);});
            task.setOnFailed(x->{status.setText("Queue failed: "+task.getException().getMessage());queue.setDisable(false);});
            executor.execute(task);
        });
        return box;
    }
}
