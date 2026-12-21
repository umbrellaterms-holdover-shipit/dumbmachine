package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/** Persistent experiment control; reads application-wide credentials at dispatch. */
public final class OracleView {
    private OracleView(){}
    public static VBox open(Executor executor,Path db){
        var id=new TextField();id.setPromptText("Existing experiment ID");
        var keyStatus=new Label("Key source: "+ModelSettings.keySource());keyStatus.setWrapText(true);
        var refresh=new Button("Refresh ledger");var run=new Button("Run / resume");var pause=new Button("Pause after batch");pause.setDisable(true);
        var status=new Label("Enter an experiment ID, or select one below.");status.setWrapText(true);
        var ledger=new ListView<String>();var experiments=new ListView<String>();
        var running=new AtomicBoolean();var pauseRequested=new AtomicBoolean();
        var pane=new VBox(10,new HBox(8,id,refresh,run,pause),keyStatus,status,new Label("Saved oracle experiments"),experiments,new Label("Attempt ledger"),ledger);
        VBox.setVgrow(experiments,Priority.ALWAYS);VBox.setVgrow(ledger,Priority.ALWAYS);
        experiments.getSelectionModel().selectedItemProperty().addListener((o,a,x)->{if(x!=null&&!running.get()){id.setText(x.split(" ",2)[0]);refresh.fire();}});
        Runnable load=()->{
            if(running.get())return;
            String selected=id.getText().strip();refresh.setDisable(true);
            var task=new Task<List<List<String>>>(){
                @Override protected List<List<String>> call()throws Exception{
                    var ex=new ArrayList<String>();var rows=new ArrayList<String>();
                    try(var c=Database.client(db)){
                        try(var p=c.prepareStatement("SELECT e.id,e.state,o.oracle_version FROM experiments e JOIN oracle_configs o ON o.experiment_id=e.id ORDER BY e.id DESC LIMIT 250");var r=p.executeQuery()){
                            while(r.next())ex.add(r.getLong(1)+" | "+r.getString(2)+" | "+r.getString(3));
                        }
                        if(!selected.isBlank()){
                            long experiment=Long.parseLong(selected);
                            try(var p=Sql.prepare(c,"SELECT a.id,a.state,q.candidate,o.judgment,a.actual_micros,a.reserved_micros,a.error,a.selection_reason,a.retry_authorized_at FROM oracle_attempts a JOIN queries q ON q.id=a.query_id LEFT JOIN observations o ON o.query_id=q.id WHERE a.experiment_id=? ORDER BY a.id DESC LIMIT 250",experiment);var r=p.executeQuery()){
                                while(r.next())rows.add("#"+r.getLong(1)+" "+r.getString(2)+" | "+r.getString(3)+" | "+Objects.toString(r.getString(4),"no judgment")+" | actual µ$ "+Objects.toString(r.getObject(5),"unknown")+" / reserved "+r.getLong(6)+" "+Objects.toString(r.getString(7),"")+" | "+Objects.toString(r.getString(8),"")+(r.getString(9)==null?"":" | RETRY AUTHORIZED "+r.getString(9)));
                            }
                            rows.add(0,format(new OracleQueue(c).progress(experiment,"Ledger")));
                        }
                    }
                    return List.of(ex,rows);
                }
            };
            task.setOnSucceeded(e->{experiments.getItems().setAll(task.getValue().get(0));ledger.getItems().setAll(task.getValue().get(1));refresh.setDisable(false);});
            task.setOnFailed(e->{status.setText("Read failed: "+task.getException().getMessage());refresh.setDisable(false);});
            executor.execute(task);
        };
        refresh.setOnAction(e->load.run());pause.setOnAction(e->{pauseRequested.set(true);status.setText("Pausing after current batch…");});
        run.setOnAction(e->{
            final long experiment;
            try{experiment=Long.parseLong(id.getText().strip());}catch(NumberFormatException x){status.setText("Enter a valid experiment ID");return;}
            String credential=ModelSettings.credential();keyStatus.setText("Key source: "+ModelSettings.keySource());
            if(!running.compareAndSet(false,true))return;
            pauseRequested.set(false);run.setDisable(true);refresh.setDisable(true);pause.setDisable(false);status.setText("Starting…");
            var task=new Task<OracleQueue.Progress>(){
                @Override protected OracleQueue.Progress call()throws Exception{
                    try(var c=Database.client(db)){
                        var queue=new OracleQueue(c);String version=queue.config(experiment).oracleVersion();
                        Oracle oracle;
                        if(version.equals(new FakeOracle().version()))oracle=new FakeOracle();
                        else if(OpenRouterOracle.supports(version))oracle=OpenRouterOracle.forVersion(version,credential);
                        else throw new IllegalArgumentException("Unsupported oracle identity");
                        return queue.run(experiment,oracle,pauseRequested::get,p->Platform.runLater(()->status.setText(format(p))));
                    }
                }
            };
            Runnable done=()->{running.set(false);run.setDisable(false);pause.setDisable(true);refresh.setDisable(false);load.run();};
            task.setOnSucceeded(x->{status.setText(format(task.getValue()));done.run();});
            task.setOnFailed(x->{status.setText("Run failed: "+task.getException().getClass().getSimpleName()+"; inspect ledger");done.run();});
            executor.execute(task);
        });
        load.run();return pane;
    }
    private static String format(OracleQueue.Progress p){
        return p.status()+" | "+p.completed()+" judged | "+p.attempts()+" attempts | "+p.unresolved()+" unresolved | "+p.pending()+" pending | known cost $"+String.format(Locale.ROOT,"%.6f",p.knownCostMicros()/1e6)+" | accounted $"+String.format(Locale.ROOT,"%.6f",p.accountedMicros()/1e6);
    }
}
