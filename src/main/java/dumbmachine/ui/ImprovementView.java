package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.improvement.Improvement;
import dumbmachine.oracle.OpenRouterOracle;
import dumbmachine.persistence.Database;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ImprovementView {
    private ImprovementView(){}
    @FunctionalInterface private interface Work<T>{T run()throws Exception;}
    private record Snapshot(Improvement.Progress progress,List<Improvement.Cycle> cycles){}
    public static VBox open(Executor worker,Path db){
        var parent=new TextField("1");var limit=new TextField("3");var offset=new TextField("0");var seed=new TextField("42");
        var authorModel=new ModelPicker(ModelSettings.current().authorModel(),false);
        var oracleModel=new ModelPicker(ModelSettings.current().oracleModel(),false);
        var authorTokens=new TextField(Integer.toString(ModelSettings.current().authorTokens()));var authorReserve=new TextField("10000");
        var activeRequests=new TextField("20");var activeSpend=new TextField("10000");
        var sample=new TextField("20");var benchmarkSpend=new TextField("20000");
        var oracleReserve=new TextField("1000");var total=new TextField("100000");
        var keyStatus=new Label("Key source: "+ModelSettings.keySource());
        var defaults=new Button("Use saved model defaults");defaults.setOnAction(e->{var s=ModelSettings.current();authorModel.select(s.authorModel());oracleModel.select(s.oracleModel());authorTokens.setText(Integer.toString(s.authorTokens()));keyStatus.setText("Key source: "+ModelSettings.keySource());});
        var session=new TextField();session.setPromptText("Existing session ID");session.setPrefColumnCount(8);
        var recent=new ComboBox<String>();recent.setPromptText("Saved sessions");
        var create=new Button("Create session");var run=new Button("Run / resume");var pause=new Button("Pause");var refresh=new Button("Refresh");
        pause.setDisable(true);
        var status=new Label("Create a session locally, then explicitly start it. No network calls during creation.");status.setWrapText(true);
        var log=new TextArea();log.setEditable(false);log.setWrapText(true);
        var note=new Label("Budgets in microdollars: 100,000 = $0.10. Author reserve and oracle reserves are estimates, not provider hard limits. Each cycle has one author request, an active experiment, and two fixed random benchmark samples. Inconclusive trials are not promoted.");note.setWrapText(true);
        var grid=new GridPane();grid.setHgap(8);grid.setVgap(6);
        String[] names={"Parent version","Cycle cap","Corpus offset","Seed","Author tokens","Author reserve µ$","Active requests","Active cap µ$","Sample / version","Benchmark cap µ$","Oracle reserve µ$","Session cap µ$"};
        TextField[] controls={parent,limit,offset,seed,authorTokens,authorReserve,activeRequests,activeSpend,sample,benchmarkSpend,oracleReserve,total};
        for(int j=0;j<controls.length;j++){controls[j].setPrefColumnCount(7);grid.add(new Label(names[j]),(j%3)*2,j/3);grid.add(controls[j],(j%3)*2+1,j/3);}
        var authorBox=new VBox(4,new Label("Theory author"),authorModel);var oracleBox=new VBox(4,new Label("Validation oracle"),oracleModel);
        var models=new HBox(8,authorBox,oracleBox);HBox.setHgrow(authorBox,Priority.ALWAYS);HBox.setHgrow(oracleBox,Priority.ALWAYS);
        var box=new VBox(9,grid,models,new HBox(8,keyStatus,defaults),note,new HBox(8,create,session,recent,run,pause,refresh),status,log);
        VBox.setVgrow(log,Priority.ALWAYS);
        var stop=new AtomicBoolean();
        class Controller{
            boolean busy;
            long id(){return Long.parseLong(session.getText().strip());}
            void controls(boolean value,boolean canPause){
                busy=value;create.setDisable(value);run.setDisable(value);refresh.setDisable(value);pause.setDisable(!canPause);recent.setDisable(value);session.setDisable(value);
            }
            <T> void execute(String message,boolean canPause,Work<T> work,Consumer<T> done){
                if(busy)return;controls(true,canPause);status.setText(message);
                var task=new Task<T>(){@Override protected T call()throws Exception{return work.run();}};
                task.setOnSucceeded(e->{controls(false,false);done.accept(task.getValue());});
                task.setOnFailed(e->{controls(false,false);status.setText("Failed: "+task.getException().getMessage());});
                worker.execute(task);
            }
            Snapshot snapshot(long id)throws Exception{
                try(var c=Database.open(db)){var loop=new Improvement(c);return new Snapshot(loop.progress(id),loop.cycles(id));}
            }
            void display(Snapshot s){
                var p=s.progress();session.setText(Long.toString(p.session()));status.setText(format(p));
                var lines=new StringBuilder();
                for(var cycle:s.cycles()){
                    lines.append("Cycle ").append(cycle.ordinal()).append(" | parent ").append(cycle.parent()).append(" | author run ").append(Objects.toString(cycle.author(),"—")).append(" | active experiment ").append(Objects.toString(cycle.active(),"—")).append('\n');
                    lines.append("  Benchmarks: ").append(Objects.toString(cycle.base(),"—")).append(" / ").append(Objects.toString(cycle.trial(),"—")).append(" | ").append(Objects.toString(cycle.outcome(),"in progress")).append('\n');
                    if(cycle.detail()!=null)lines.append("  ").append(cycle.detail()).append('\n');
                }
                log.setText(lines.toString());
            }
            void recent(){
                var task=new Task<List<String>>(){@Override protected List<String> call()throws Exception{
                    var list=new ArrayList<String>();
                    try(var c=Database.open(db);var p=c.prepareStatement("SELECT id,state,current_version FROM improvement_sessions ORDER BY id DESC LIMIT 100");var r=p.executeQuery()){
                        while(r.next())list.add(r.getLong(1)+" | "+r.getString(2)+" | version "+r.getLong(3));
                    }
                    return list;
                }};
                task.setOnSucceeded(e->recent.getItems().setAll(task.getValue()));worker.execute(task);
            }
        }
        var controller=new Controller();
        recent.getSelectionModel().selectedItemProperty().addListener((o,a,n)->{if(n!=null&&!controller.busy)session.setText(n.split(" ",2)[0]);});
        create.setOnAction(e->{
            final Improvement.Config config;
            try{
                String a=authorModel.value(),o=oracleModel.value();
                if(!ModelSettings.compatibleModel(a)||!ModelSettings.compatibleModel(o)||a.equals("offline/scripted")||o.startsWith("fake/"))throw new IllegalArgumentException("Enter real author and validation model IDs");
                config=new Improvement.Config(number(parent),a,OpenRouterOracle.versionFor(o),integer(limit),integer(authorTokens),number(authorReserve),integer(activeRequests),number(activeSpend),integer(sample),number(benchmarkSpend),number(oracleReserve),number(total),number(seed),integer(offset));
            }catch(RuntimeException failure){status.setText(failure.getMessage());return;}
            controller.execute("Creating local session…",false,()->{
                long id;try(var c=Database.open(db)){id=new Improvement(c).create(config);}
                return controller.snapshot(id);
            },s->{controller.display(s);controller.recent();});
        });
        refresh.setOnAction(e->{try{long id=controller.id();controller.execute("Reading session…",false,()->controller.snapshot(id),controller::display);}catch(RuntimeException x){status.setText("Enter a session ID");}});
        pause.setOnAction(e->{stop.set(true);status.setText("Pausing at the next checkpoint; an in-flight batch may finish.");});
        run.setOnAction(e->{
            final long id;
            try{id=controller.id();}catch(RuntimeException x){status.setText("Enter a session ID");return;}
            String credential=ModelSettings.credential();keyStatus.setText("Key source: "+ModelSettings.keySource());
            if(credential==null||credential.isBlank()){status.setText("OpenRouter credential required");return;}
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Run the saved session using its stored models and budgets? Training excerpts and candidate utterances will be sent to OpenRouter. Costs are estimated; pause stops future dispatch at checkpoints.",ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            stop.set(false);
            controller.execute("Starting session…",true,()->{
                try(var c=Database.open(db)){
                    var loop=new Improvement(c);var config=loop.get(id).config();
                    String ov=config.oracleVersion();
                    if(!ov.startsWith("openrouter/")||!ov.endsWith("/natural-v1")||config.authorModel().equals("offline/scripted"))throw new IllegalArgumentException("Not a live OpenRouter session");
                    String model=ov.substring("openrouter/".length(),ov.length()-"/natural-v1".length());
                    var author=new OpenRouterAuthor(config.authorModel(),credential,config.authorTokens());
                    var oracle=new OpenRouterOracle(model,credential);
                    loop.run(id,author::propose,oracle,stop::get,p->Platform.runLater(()->status.setText(format(p))));
                }
                return controller.snapshot(id);
            },s->{controller.display(s);controller.recent();});
        });
        controller.recent();return box;
    }
    private static long number(TextField f){return Long.parseLong(f.getText().strip());}
    private static int integer(TextField f){return Integer.parseInt(f.getText().strip());}
    private static String format(Improvement.Progress p){
        return "Session "+p.session()+" | "+p.state()+" | current version "+p.version()+" | cycles "+p.finished()+" | accounted $"+String.format(Locale.ROOT,"%.6f",p.accounted()/1e6)+" | "+p.detail();
    }
}
