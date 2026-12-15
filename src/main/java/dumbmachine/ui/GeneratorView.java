package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.generation.*;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Database;
import dumbmachine.oracle.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;

public final class GeneratorView {
    private GeneratorView(){}
    public static VBox open(Executor executor,Path db){
        var version=new TextField("1");var color=new TextField("0");var seed=new TextField("42");
        var required=new TextField();required.setPromptText("Required tokens (repetition supported)");
        var positions=new TextField();positions.setPromptText("Optional positions: 1=red,3=run");
        var min=new TextField("2");var max=new TextField("16");var depth=new TextField("4");
        var pool=new TextField("64");var cap=new TextField("500");var count=new TextField("100");
        var run=new Button("Generate locally");var demo=new Button("Install demonstration grammar");
        var queue=new Button("Queue outputs for validation");queue.setDisable(true);
        var lastVersion=new long[]{0};
        var status=new Label("Select a grammar version and optional constraints. Color 0 means any.");
        status.setWrapText(true);
        var list=new ListView<Generator.Output>();
        list.setCellFactory(v->new ListCell<>(){@Override protected void updateItem(Generator.Output x,boolean empty){super.updateItem(x,empty);setText(empty||x==null?null:x.surface());}});
        var trace=new TextArea();trace.setEditable(false);trace.setPromptText("Select a result to inspect its derivation");
        list.getSelectionModel().selectedItemProperty().addListener((o,a,b)->trace.setText(b==null?"":b.trace()));
        var grid=new GridPane();grid.setHgap(8);grid.setVgap(6);
        String[] labels={"Version ID","Color ID","Seed","Min tokens","Max tokens","Depth","Pool","Firing cap","Results"};
        TextField[] fields={version,color,seed,min,max,depth,pool,cap,count};
        for(int i=0;i<fields.length;i++){fields[i].setPrefColumnCount(7);grid.add(new Label(labels[i]),(i%3)*2,i/3);grid.add(fields[i],(i%3)*2+1,i/3);}
        var split=new SplitPane(list,trace);split.setDividerPositions(.48);
        var box=new VBox(10,grid,required,positions,new HBox(8,run,demo,queue),status,split);VBox.setVgrow(split,Priority.ALWAYS);
        demo.setOnAction(e->{
            run.setDisable(true);demo.setDisable(true);
            var task=new Task<DemoGrammar.Demo>(){@Override protected DemoGrammar.Demo call()throws Exception{try(var c=Database.open(db)){return DemoGrammar.install(c);}}};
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
            run.setDisable(true);demo.setDisable(true);status.setText("Running bounded CLIPS inference…");list.getItems().clear();trace.clear();queue.setDisable(true);
            var task=new Task<Generator.Result>(){@Override protected Generator.Result call()throws Exception{try(var c=Database.open(db)){return new Generator(c).generate(request);}}};
            task.setOnSucceeded(x->{var r=task.getValue();list.getItems().setAll(r.outputs());lastVersion[0]=request.version();queue.setDisable(r.outputs().isEmpty());status.setText(r.status()+" | "+r.outputs().size()+" distinct results | "+r.firings()+" firings | "+r.candidates()+" new derivations"+(r.truncated()?" | bounded/truncated":""));run.setDisable(false);demo.setDisable(false);});
            task.setOnFailed(x->{status.setText("Generation failed: "+task.getException());run.setDisable(false);demo.setDisable(false);});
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
                try(var c=Database.open(db)){return new OracleQueue(c).create(grammar,candidates,config.get(),42,includeMutations);}
            }};
            task.setOnSucceeded(x->{status.setText("Experiment "+task.getValue()+" saved. Open Experiments to run it.");queue.setDisable(false);});
            task.setOnFailed(x->{status.setText("Queue failed: "+task.getException().getMessage());queue.setDisable(false);});
            executor.execute(task);
        });
        return box;
    }
}
