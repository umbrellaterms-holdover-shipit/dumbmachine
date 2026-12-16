package dumbmachine.ui;

import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.improvement.*;
import dumbmachine.oracle.OpenRouterOracle;
import dumbmachine.persistence.Database;
import dumbmachine.settings.ModelSettings;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class LearnView {
    private LearnView(){}
    public static VBox open(Executor worker,Path db,Consumer<String> navigate){
        var heading=new Label("Learn from your corpus");heading.getStyleClass().add("heading");
        var intro=new Label("Dumbmachine proposes a grammar, generates sentences locally, asks the oracle to judge them, and keeps improvements.");intro.setWrapText(true);
        var corpus=new Label("Checking corpus…");var models=new Label();models.setWrapText(true);
        var count=new TextField("1");count.setPrefColumnCount(5);count.setPromptText("0 = unlimited");
        count.setTooltip(new Tooltip("Enter 1–100 cycles, or 0 to run without a cycle limit or total session spend cap."));
        count.setTextFormatter(new TextFormatter<String>(change->change.getControlNewText().matches("[0-9]{0,3}")?change:null));
        java.util.function.IntSupplier cycleCount=()->{
            try{int n=Integer.parseInt(count.getText());return n>=0&&n<=100?n:-1;}
            catch(NumberFormatException ex){return -1;}
        };
        var learn=new Button("Start learning");learn.getStyleClass().add("primary-button");learn.setDisable(true);
        var pause=new Button("Pause");pause.setDisable(true);
        var refresh=new Button("Refresh");
        var endBlocked=new Button("End blocked session");endBlocked.setVisible(false);endBlocked.managedProperty().bind(endBlocked.visibleProperty());
        var retryOracle=new Button("Retry failed oracle requests");retryOracle.setVisible(false);retryOracle.managedProperty().bind(retryOracle.visibleProperty());
        var importButton=new Button("Import corpus");importButton.setOnAction(e->navigate.accept("Corpus"));
        var settings=new Button("Model settings");settings.setOnAction(e->navigate.accept("Settings"));
        var status=new Label("Loading…");status.setWrapText(true);
        var progress=new TextArea();progress.setEditable(false);progress.setWrapText(true);progress.setPrefRowCount(6);
        var output=new TextArea();output.setEditable(false);output.setWrapText(true);
        var chart=new Button("Performance graphs");chart.setOnAction(e->navigate.accept("Performance"));
        var advanced=new Button("Review session");advanced.setOnAction(e->navigate.accept("Improvement"));
        var estimate=new Label();estimate.setWrapText(true);
        Runnable budget=()->{
            int n=cycleCount.getAsInt();
            estimate.setText(n<0?"Enter 0–100 cycles (0 = unlimited).":n==0?"Unlimited cycles. No total session spend cap; per-stage budgets still apply. Pause to stop at a checkpoint.":String.format(Locale.ROOT,"Up to $%.2f estimated session budget for %d cycle(s). Provider costs may exceed reservations.",QuickLearning.CYCLE_CAP*n/1e6,n));
        };
        budget.run();
        var box=new VBox(10,heading,intro,corpus,models,new HBox(8,importButton,settings),new HBox(8,learn,pause,new Label("Cycles"),count,refresh),estimate,status,progress,new Label("Generated examples and oracle judgments"),output,new HBox(8,chart,advanced,retryOracle,endBlocked));
        VBox.setVgrow(output,Priority.ALWAYS);
        var stop=new AtomicBoolean();
        class Controller{
            boolean busy,loading;
            QuickLearning.Snapshot current;
            void updateModels(){var s=ModelSettings.current();models.setText("Author: "+s.authorModel()+"\nOracle: "+s.oracleModel()+" · "+ModelSettings.keySource());}
            void display(QuickLearning.Snapshot s){
                current=s;corpus.setText(String.format(Locale.ROOT,"%,d training sentences · %,d vocabulary entries · current grammar %d",s.sentences(),s.vocabulary(),s.version()));
                progress.setText(s.summary());output.setText(s.examples());updateModels();
                boolean resume=s.state().equals("READY")||s.state().equals("PAUSED");
                learn.setText(resume?"Resume learning":"Start learning");
                status.setText(s.state().equals("BLOCKED")||s.state().equals("RUNNING")?"Session requires review; no automatic replay.":s.sentences()==0?"Import your corpus to begin.":ModelSettings.credential().isBlank()?"Configure OpenRouter in Settings.":"Ready.");
                controls();
            }
            void controls(){
                boolean review=current!=null&&(current.state().equals("BLOCKED")||current.state().equals("RUNNING"));
                boolean resume=current!=null&&(current.state().equals("READY")||current.state().equals("PAUSED"));
                learn.setDisable(busy||loading||current==null||current.sentences()==0||review||(!resume&&cycleCount.getAsInt()<0)||ModelSettings.credential().isBlank());
                endBlocked.setVisible(current!=null&&current.state().equals("BLOCKED"));endBlocked.setDisable(busy||loading);
                retryOracle.setVisible(current!=null&&current.state().equals("BLOCKED")&&current.summary().contains("Unresolved oracle attempts in experiment "));retryOracle.setDisable(busy||loading);
                count.setDisable(busy||resume);refresh.setDisable(busy||loading);pause.setDisable(!busy);
                if(resume)estimate.setText("Resume uses the saved session's original models and budget; see session summary.");else budget.run();
            }
            void reload(){
                if(busy||loading)return;
                loading=true;controls();
                var task=new Task<QuickLearning.Snapshot>(){@Override protected QuickLearning.Snapshot call()throws Exception{
                    try(var c=Database.open(db)){return new QuickLearning(c).read();}
                }};
                task.setOnSucceeded(e->{loading=false;display(task.getValue());});
                task.setOnFailed(e->{loading=false;controls();status.setText("Could not read learning state: "+task.getException().getMessage());});
                worker.execute(task);
            }
        }
        var controller=new Controller();
        count.textProperty().addListener((o,a,n)->controller.controls());
        refresh.setOnAction(e->controller.reload());
        pause.setOnAction(e->{stop.set(true);status.setText("Pausing at next checkpoint; current requests may finish.");});
        endBlocked.setOnAction(endEvent->{
            var s=controller.current;
            if(controller.busy||controller.loading||s==null||s.session()==null||!s.state().equals("BLOCKED"))return;
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,"End this blocked session without resending its requests? Prior attempts and charges stay in the ledger. The next Start learning creates a new session with a new budget. Unknown charges may still settle.",ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            controller.busy=true;controller.controls();pause.setDisable(true);
            var task=new Task<QuickLearning.Snapshot>(){@Override protected QuickLearning.Snapshot call()throws Exception{
                try(var c=Database.open(db)){var quick=new QuickLearning(c);quick.endBlocked(s.session());return quick.read();}
            }};
            task.setOnSucceeded(done->{controller.busy=false;controller.display(task.getValue());});
            task.setOnFailed(failed->{controller.busy=false;controller.controls();status.setText("Could not end session: "+task.getException().getMessage());});
            worker.execute(task);
        });
        retryOracle.setOnAction(retryEvent->{
            var snapshot=controller.current;
            if(controller.busy||controller.loading||snapshot==null||snapshot.session()==null)return;
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Authorize retry of the failed oracle requests? Existing judgments and experiments are retained. The prior attempts may still be charged; retries use the remaining experiment and session budget. No requests are sent until you resume.",ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            controller.busy=true;controller.controls();pause.setDisable(true);
            var task=new Task<QuickLearning.Snapshot>(){@Override protected QuickLearning.Snapshot call()throws Exception{
                try(var c=Database.open(db)){var quick=new QuickLearning(c);quick.retryBlockedOracle(snapshot.session());return quick.read();}
            }};
            task.setOnSucceeded(done->{controller.busy=false;controller.display(task.getValue());});
            task.setOnFailed(failed->{controller.busy=false;controller.controls();status.setText("Retry unavailable: "+task.getException().getMessage());});
            worker.execute(task);
        });
        learn.setOnAction(learnEvent->{
            if(controller.busy||controller.loading||controller.current==null)return;
            var s=ModelSettings.current();String key=ModelSettings.credential();
            if(key.isBlank()){navigate.accept("Settings");return;}
            boolean resume=controller.current.state().equals("READY")||controller.current.state().equals("PAUSED");
            int cycles=resume?1:cycleCount.getAsInt();
            if(cycles<0){controller.controls();return;}
            String message=resume?"Resume the existing session with its saved budget and models?":cycles==0?"Run unlimited learning cycles with no total session spend cap? Per-stage budgets still apply. Pause stops future dispatch at checkpoints.":String.format(Locale.ROOT,"Run %d learning cycle(s) with an estimated $%.2f budget?",cycles,QuickLearning.CYCLE_CAP*cycles/1e6);
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,message+"\nTraining excerpts and generated candidates will be sent to OpenRouter. Actual provider charges can exceed the estimate.",ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            controller.busy=true;stop.set(false);controller.controls();status.setText("Starting learner…");
            var task=new Task<QuickLearning.Snapshot>(){@Override protected QuickLearning.Snapshot call()throws Exception{
                try(var c=Database.open(db)){
                    var quick=new QuickLearning(c);long id=quick.startOrResume(s,cycles);
                    var loop=new Improvement(c);var cfg=loop.get(id).config();
                    String ov=cfg.oracleVersion();
                    if(!OpenRouterOracle.supports(ov))throw new IllegalStateException("Not a live session");
                    var author=new OpenRouterAuthor(cfg.authorModel(),key,cfg.authorTokens(),s.authorEffort(),s.authorTimeoutSeconds());
                    var oracle=OpenRouterOracle.forVersion(ov,key,s.oracleTokens(),s.oracleEffort(),s.oracleTimeoutSeconds());
                    loop.run(id,author::propose,oracle,stop::get,p->{
                        Platform.runLater(()->status.setText("Cycle "+(p.finished()+1)+" · "+p.detail()));
                        try{var snapshot=quick.read();Platform.runLater(()->{progress.setText(snapshot.summary());output.setText(snapshot.examples());});}
                        catch(java.sql.SQLException ignored){}
                    });
                    return quick.read();
                }
            }};
            task.setOnSucceeded(successEvent->{controller.busy=false;controller.display(task.getValue());});
            task.setOnFailed(failureEvent->{controller.busy=false;controller.controls();dumbmachine.telemetry.SessionTelemetry.error("learn.task",task.getException());String error=task.getException().getMessage();status.setText("Learning stopped: "+error);var alert=new Alert(Alert.AlertType.ERROR,java.util.Objects.toString(error,"Learning failed"));alert.setHeaderText("Learning stopped");alert.show();controller.reload();});
            worker.execute(task);
        });
        // Cached view is reattached after navigation; refresh settings and counts when shown again.
        box.parentProperty().addListener((o,a,n)->{if(n!=null&&!controller.busy)controller.reload();});
        controller.updateModels();controller.reload();return box;
    }
}
