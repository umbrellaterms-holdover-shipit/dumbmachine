package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.author.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public final class AuthorView {
    private AuthorView(){}
    @FunctionalInterface private interface Work<T>{T run()throws Exception;}
    public static VBox open(Executor worker,Path db){
        var parent=new TextField("1");parent.setPrefColumnCount(5);
        var offset=new TextField("0");offset.setPrefColumnCount(5);
        var model=new ModelPicker(ModelSettings.current().authorModel(),false);
        var keyStatus=new Label("Key source: "+ModelSettings.keySource());
        var maxTokens=new TextField(Integer.toString(ModelSettings.current().authorTokens()));maxTokens.setPrefColumnCount(6);
        var runId=new TextField();runId.setPromptText("Saved author run ID");runId.setPrefColumnCount(7);
        var oracleModel=new ModelPicker(ModelSettings.current().oracleModel(),true);
        var requests=new TextField("30");requests.setPrefColumnCount(6);
        var spend=new TextField("30000");spend.setPrefColumnCount(8);
        var reserve=new TextField("1000");reserve.setPrefColumnCount(7);
        var preview=new Button("Build preview");
        var propose=new Button("Send preview to OpenRouter");propose.setDisable(true);
        var save=new Button("Save pasted proposal (offline)");
        var load=new Button("Load run");
        var stage=new Button("Stage version");
        var reject=new Button("Reject proposal");
        var test=new Button("Prepare comparison");
        var report=new Button("Refresh comparison");
        var status=new Label("Preview training excerpts before making an author call.");status.setWrapText(true);
        var context=new TextArea();context.setEditable(false);context.setPromptText("Preview of training excerpts and evidence sent to the model.");
        var response=new TextArea();response.setPromptText("Author JSON or paste a proposal for offline testing");
        var comparison=new TextArea();comparison.setEditable(false);comparison.setPromptText("Bounded comparison and acquired judgments");
        var saved=new ComboBox<String>();saved.setPromptText("Recent runs");
        var tabs=new TabPane(new Tab("Context preview",context),new Tab("Proposal",response),new Tab("Comparison",comparison));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs,Priority.ALWAYS);
        var row1=new HBox(8,new Label("Parent"),parent,new Label("Corpus offset"),offset,preview);
        var row2=new HBox(8,new Label("Author"),model,new Label("Output tokens"),maxTokens,propose);
        HBox.setHgrow(model,Priority.ALWAYS);
        var row3=new HBox(8,runId,saved,load,save,stage,reject);
        var row4=new HBox(8,new Label("Oracle"),oracleModel,new Label("Requests"),requests,new Label("Cap µ$"),spend,new Label("Reserve µ$"),reserve,test);
        HBox.setHgrow(oracleModel,Priority.ALWAYS);
        var box=new VBox(9,row1,row2,keyStatus,row3,row4,report,status,tabs);
        var buttons=List.of(preview,propose,save,load,stage,reject,test,report);
        var previewParent=new long[]{0};
        var busy=new boolean[]{false};
        class Controller {
            void sync(){
                for(var button:buttons)button.setDisable(busy[0]);
                propose.setDisable(busy[0]||previewParent[0]==0||context.getText().isBlank()||!parent.getText().strip().equals(Long.toString(previewParent[0])));
            }
            <T> void execute(String message,Work<T> work,Consumer<T> done){
                if(busy[0])return;
                busy[0]=true;sync();status.setText(message);
                var task=new Task<T>(){@Override protected T call()throws Exception{return work.run();}};
                task.setOnSucceeded(e->{busy[0]=false;try{done.accept(task.getValue());}finally{sync();}});
                task.setOnFailed(e->{busy[0]=false;status.setText("Failed: "+task.getException().getMessage());sync();});
                worker.execute(task);
            }
            void recent(){
                var task=new Task<List<String>>(){@Override protected List<String> call()throws Exception{
                    var rows=new ArrayList<String>();
                    try(var c=Database.open(db);var p=c.prepareStatement("SELECT id,state,parent_version,trial_version FROM author_runs ORDER BY id DESC LIMIT 100");var r=p.executeQuery()){
                        while(r.next())rows.add(r.getLong(1)+" | "+r.getString(2)+" | parent "+r.getLong(3)+" | trial "+Objects.toString(r.getObject(4),"—"));
                    }
                    return rows;
                }};
                task.setOnSucceeded(e->saved.getItems().setAll(task.getValue()));worker.execute(task);
            }
            long id(){return Long.parseLong(runId.getText().strip());}
            void display(AuthorStore.Run r){
                runId.setText(Long.toString(r.id()));parent.setText(Long.toString(r.parent()));
                context.setText(r.prompt());previewParent[0]=r.parent();response.setText(Objects.toString(r.response(),""));
                status.setText("Run "+r.id()+" | "+r.state()+" | trial "+Objects.toString(r.trial(),"—")+(r.error()==null?"":" | "+r.error()));
            }
        }
        var controller=new Controller();
        parent.textProperty().addListener((o,a,n)->controller.sync());
        saved.getSelectionModel().selectedItemProperty().addListener((o,a,n)->{if(n!=null&&!busy[0])runId.setText(n.split(" ",2)[0]);});
        preview.setOnAction(e->{
            final long p;final int off;
            try{p=Long.parseLong(parent.getText().strip());off=Integer.parseInt(offset.getText().strip());}catch(RuntimeException x){status.setText("Invalid parent or offset");return;}
            controller.execute("Building local context…",()->{try(var c=Database.open(db)){return AuthorContext.build(c,p,off);}},text->{context.setText(text);previewParent[0]=p;tabs.getSelectionModel().select(0);status.setText("Review the excerpts before sending. "+text.length()+" characters.");});
        });
        propose.setOnAction(e->{
            final String m=model.value(),prompt=context.getText(),credential=ModelSettings.credential();
            final long p=previewParent[0];final OpenRouterAuthor author;
            try{author=new OpenRouterAuthor(m,credential,Integer.parseInt(maxTokens.getText().strip()));}catch(RuntimeException x){status.setText(x.getMessage());return;}
            var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Send the displayed training/evidence excerpt to OpenRouter for one potentially billable author request?",ButtonType.OK,ButtonType.CANCEL);
            if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
            controller.execute("Requesting one theory proposal…",()->{
                try(var c=Database.open(db)){
                    var store=new AuthorStore(c);long id=store.begin(p,m,prompt);
                    try{
                        var reply=author.propose(prompt);store.complete(id,reply.content(),reply.input(),reply.output(),reply.cost(),reply.requestId());
                    }catch(Exception failure){store.fail(id,failure);}
                    return store.get(id);
                }
            },r->{controller.display(r);tabs.getSelectionModel().select(1);controller.recent();});
        });
        save.setOnAction(e->{
            final long p;final String raw=response.getText();
            try{p=Long.parseLong(parent.getText().strip());Proposal.parse(raw);}catch(RuntimeException x){status.setText("Invalid proposal: "+x.getMessage());return;}
            final String prompt=previewParent[0]==p?context.getText():"Offline proposal";
            controller.execute("Saving proposal…",()->{try(var c=Database.open(db)){var s=new AuthorStore(c);long id=s.begin(p,"offline/manual",prompt);s.complete(id,raw,0,0,0L,null);return s.get(id);}},r->{controller.display(r);controller.recent();});
        });
        load.setOnAction(e->{try{long id=controller.id();controller.execute("Loading run…",()->{try(var c=Database.open(db)){return new AuthorStore(c).get(id);}},r->{controller.display(r);tabs.getSelectionModel().select(1);});}catch(RuntimeException x){status.setText("Enter a run ID");}});
        stage.setOnAction(e->{try{long id=controller.id();controller.execute("Validating and staging proposal…",()->{try(var c=Database.open(db)){var s=new AuthorStore(c);s.stage(id);return s.get(id);}},r->{controller.display(r);status.setText("Trial version "+r.trial()+" staged. Parent unchanged; prepare a comparison or inspect Generator.");controller.recent();});}catch(RuntimeException x){status.setText("Enter a run ID");}});
        reject.setOnAction(e->{try{long id=controller.id();controller.execute("Rejecting proposal…",()->{try(var c=Database.open(db)){var s=new AuthorStore(c);s.reject(id);return s.get(id);}},r->{controller.display(r);controller.recent();});}catch(RuntimeException x){status.setText("Enter a run ID");}});
        test.setOnAction(e->{
            final long id;final OracleQueue.Config cfg;
            try{
                id=controller.id();String m=oracleModel.value();
                if(!ModelSettings.compatibleModel(m))throw new IllegalArgumentException("Choose a valid validation route");
                boolean fake=m.equals(new FakeOracle().version());
                cfg=new OracleQueue.Config(fake?m:OpenRouterOracle.versionFor(m),Integer.parseInt(requests.getText().strip()),Long.parseLong(spend.getText().strip()),fake?0:Long.parseLong(reserve.getText().strip()),"IMPACT",4);
            }catch(RuntimeException x){status.setText(x.getMessage());return;}
            controller.execute("Generating parent and trial samples locally…",()->{try(var c=Database.open(db)){return new TrialRunner(c).prepare(id,cfg,42);}},r->{status.setText("Trial "+r.trial()+" saved as oracle experiment "+r.experiment()+". Run it in Experiments; no calls have been sent.");comparison.setText("Parent "+r.parentOutputs()+" | trial "+r.trialOutputs()+" | shared "+r.shared()+" | trial-only "+r.newOutputs()+" | parent-only "+r.lost()+(r.bounded()?" | bounded/truncated":"")+"\nThese are sampled surfaces, not total coverage.");tabs.getSelectionModel().select(2);});
        });
        report.setOnAction(e->{try{long id=controller.id();controller.execute("Reading evidence…",()->{try(var c=Database.open(db)){return new TrialRunner(c).report(id);}},r->{comparison.setText(r);tabs.getSelectionModel().select(2);status.setText("Comparison refreshed");});}catch(RuntimeException x){status.setText("Enter a run ID");}});
        controller.sync();controller.recent();return box;
    }
}
