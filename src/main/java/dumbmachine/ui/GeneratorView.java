package dumbmachine.ui;

import dumbmachine.generation.*;
import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Database;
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
        var box=new VBox(10,grid,required,positions,new HBox(8,run,demo),status,split);VBox.setVgrow(split,Priority.ALWAYS);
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
            run.setDisable(true);demo.setDisable(true);status.setText("Running bounded CLIPS inference…");list.getItems().clear();trace.clear();
            var task=new Task<Generator.Result>(){@Override protected Generator.Result call()throws Exception{try(var c=Database.open(db)){return new Generator(c).generate(request);}}};
            task.setOnSucceeded(x->{var r=task.getValue();list.getItems().setAll(r.outputs());status.setText(r.status()+" | "+r.outputs().size()+" distinct results | "+r.firings()+" firings | "+r.candidates()+" new derivations"+(r.truncated()?" | bounded/truncated":""));run.setDisable(false);demo.setDisable(false);});
            task.setOnFailed(x->{status.setText("Generation failed: "+task.getException());run.setDisable(false);demo.setDisable(false);});
            executor.execute(task);
        });
        return box;
    }
}
