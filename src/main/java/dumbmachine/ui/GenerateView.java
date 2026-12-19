package dumbmachine.ui;

import dumbmachine.generation.Generator;
import dumbmachine.generation.Prose;
import dumbmachine.persistence.Database;
import dumbmachine.population.PopulationStore;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executor;

/** Simple Generate screen in the primary navigation: pick a learner (follow-latest head version),
 *  choose how many sentences, press Generate, and read the machine's output as paragraph-formatted
 *  prose in a large selectable/copyable text area. Uses the SAME corpus-backed {@link Generator} and
 *  the current learned grammar; runs asynchronously on the shared background executor without
 *  blocking the UI or Learn/Chat. Paragraphs are random 5–9 sentence groups separated by blank
 *  lines, producing exactly the requested count and avoiding undersized trailing paragraphs when
 *  possible. If the machine cannot produce that many distinct sentences, the shortfall is reported
 *  honestly — no canned text is ever substituted. The advanced Generator view is unchanged. */
public final class GenerateView {
    private GenerateView(){}
    private static final int MAX_COUNT=500; // Generator.Request resultCap bound

    public static VBox open(Executor executor,Path db){
        var heading=new Label("Generate prose");heading.getStyleClass().add("heading");
        var intro=new Label("Generate a paragraph-formatted prose block from the current learned grammar. Choose a learner, set a sentence count, then press Generate. Generation is local and bounded; if the machine cannot produce the requested distinct sentences, the shortfall is reported honestly (no canned text).");intro.setWrapText(true);
        var learnerBox=new ComboBox<String>();
        learnerBox.setPromptText("Learner (follow-latest)");
        var count=new Spinner<Integer>(new SpinnerValueFactory.IntegerSpinnerValueFactory(1,MAX_COUNT,100,10));
        count.setEditable(true);
        var run=new Button("Generate");
        var output=new TextArea();
        output.setEditable(false);output.setWrapText(true);
        output.setPromptText("Generated prose appears here — selectable and copyable");
        output.setPrefRowCount(18);
        var status=new Label("Select a learner, set a sentence count, and press Generate. No provider calls happen on this path.");
        status.setWrapText(true);
        status.setId("generate-status");
        final List<Long> learnerIds=new ArrayList<>();
        final List<Long> learnerVersions=new ArrayList<>();
        Runnable reloadLearners=()->{
            try(var c=Database.open(db)){
                var store=new PopulationStore(c);
                var pop=store.defaultPopulation();
                learnerIds.clear();learnerVersions.clear();learnerBox.getItems().clear();
                for(var l:store.learners(pop.id())){
                    learnerIds.add(l.id());
                    learnerVersions.add(l.currentVersion());
                    learnerBox.getItems().add(l.name()+" — v"+l.currentVersion()+" ["+l.state()+"]");
                }
                if(!learnerIds.isEmpty()){
                    // Default to the learner with the most advanced (highest) grammar head so the
                    // screen naturally produces from the current learned grammar; the user can still
                    // pick any learner (follow-latest uses that learner's current head version).
                    int best=0;
                    for(int i=1;i<learnerVersions.size();i++)if(learnerVersions.get(i)>learnerVersions.get(best))best=i;
                    learnerBox.getSelectionModel().select(best);
                }
                else status.setText("No learners configured yet — open Learn to create/adopt a learner, then generate.");
            }catch(Exception x){status.setText("Could not load learners: "+x.getMessage());}
        };
        reloadLearners.run();
        run.setOnAction(e->{
            int n;
            try{n=Integer.parseInt(count.getEditor().getText()==null||count.getEditor().getText().isBlank()?""+count.getValue():count.getEditor().getText().strip());}
            catch(NumberFormatException nfe){status.setText("Enter a valid sentence count (1–"+MAX_COUNT+").");return;}
            if(n<1||n>MAX_COUNT){status.setText("Sentence count must be between 1 and "+MAX_COUNT+".");return;}
            int idx=learnerBox.getSelectionModel().getSelectedIndex();
            if(idx<0||idx>=learnerIds.size()){status.setText("Select a learner first.");return;}
            final long learner=learnerIds.get(idx);
            final long version;
            try(var c=Database.open(db)){version=new PopulationStore(c).getLearner(learner).currentVersion();}
            catch(Exception x){status.setText("Could not resolve the learner's head version: "+x.getMessage());return;}
            final int countF=n;
            final long seed=new Random().nextLong();
            run.setDisable(true);
            status.setText("Generating up to "+countF+" distinct sentences under version "+version+" (seed "+seed+")…");
            var task=new Task<Generator.Result>(){@Override protected Generator.Result call()throws Exception{
                var request=new Generator.Request(version,seed,64,4,1,16,500,countF,0,List.of(),Map.of(),Duration.ofSeconds(30));
                try(var c=Database.open(db)){return new Generator(c).generate(request);}
            }};
            task.setOnSucceeded(x->{
                var r=task.getValue();
                var surfaces=r.outputs().stream().map(Generator.Output::surface).toList();
                String prose=Prose.layout(surfaces,new Random(seed));
                output.setText(prose);
                int paragraphs=prose.isEmpty()?0:prose.split("\n\n",-1).length;
                int sentences=surfaces.size();
                dumbmachine.telemetry.SessionTelemetry.event("generate.prose",Map.of("version",version,"requested",countF,"produced",sentences,"paragraphs",paragraphs,"firings",r.firings(),"truncated",r.truncated(),"seed",seed));
                StringBuilder msg=new StringBuilder();
                if(sentences==0)msg.append("Requested "+countF+" sentences but the machine produced none under version "+version+" within the bounded search (not evidence of invalidity).");
                else if(sentences<countF)msg.append("HONEST SHORTFALL: requested "+countF+" sentences, but the machine produced only "+sentences+" distinct sentences under version "+version+" within the bounded search — shown below; no canned text substituted.");
                else msg.append("Generated exactly "+sentences+" sentences under version "+version+".");
                msg.append(" "+paragraphs+" paragraph(s) · "+r.firings()+" firings"+(r.truncated()?" · bounded/truncated":"")+" · seed "+seed);
                status.setText(msg.toString());
                run.setDisable(false);
            });
            task.setOnFailed(x->{status.setText("Generation failed: "+task.getException());run.setDisable(false);});
            task.setOnCancelled(x->{status.setText("Generation cancelled.");run.setDisable(false);});
            executor.execute(task);
        });
        var controls=new HBox(10,new Label("Learner:"),learnerBox,new Label("Sentences:"),count,run);
        VBox.setVgrow(output,Priority.ALWAYS);
        return new VBox(10,heading,intro,controls,status,output);
    }
}