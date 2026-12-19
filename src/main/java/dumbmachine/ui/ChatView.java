package dumbmachine.ui;

import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Duration;
import java.util.concurrent.Executor;

/** Integrated Chat (spec §7, Gate F): a real JavaFX conversation view over the SAME common
 *  completion operation and telemetry as generation/recognition. The transcript is the exact
 *  boundary-delimited material (USER:/ASSISTANT: turns); each send appends {@code USER: <text>}
 *  and completes the remainder through {@link Mechanics} with a fixed deterministic seed. Replies
 *  are reconstructed byte-for-byte from their production derivation; ambiguous or unknown input
 *  gets a truthful diagnostic, never a canned answer or a provider call. All work runs on the
 *  background executor; the FX thread only updates controls. */
public final class ChatView {
    private ChatView(){}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,Duration.ofSeconds(15),42);

    private record Reply(String completionStatus,String replyMaterial,String productionName,long production,
                         long firings,long elapsedMs,boolean truncated,String diagnostic){}

    /** One local completion/recognition pass: no provider, no persistence writes. */
    private static Reply completeOnce(Connection c,long version,String prefix)throws Exception{
        var mechanics=new Mechanics(c);
        var r=mechanics.complete(new Mechanics.CompleteRequest(version,prefix,0,0,BOUNDS));
        if(r.status().equals(Mechanics.STATUS_SUPPORTED)){
            var comp=r.completions().get(0);
            String material=Mechanics.reconstructMaterial(c,comp.derivation()); // exact or throw
            String name=Sql.string(c,"SELECT name FROM productions WHERE id=?",comp.production());
            return new Reply(Mechanics.STATUS_SUPPORTED,material,name,comp.production(),r.firings(),r.elapsedMs(),r.truncated(),"");
        }
        if(r.status().equals(Mechanics.STATUS_NONE)){
            // Truthful diagnostic: recognize the candidate turn to distinguish an unknown span
            // from the machine refusing to guess.
            var rec=mechanics.recognize(new Mechanics.RecognizeRequest(version,prefix+"\nASSISTANT: ",0,0,BOUNDS));
            String detail=rec.status().equals(Mechanics.STATUS_HYPOTHESIS)
                ?"possible new spans are hypotheses, never automatic memberships":"material matches no supported production";
            return new Reply(Mechanics.STATUS_NONE,null,null,0,r.firings(),r.elapsedMs(),r.truncated(),detail);
        }
        return new Reply(r.status(),null,null,0,r.firings(),r.elapsedMs(),r.truncated(),"");
    }

    public static VBox open(Executor executor,Path db){
        var version=new TextField("1");version.setPromptText("Version id (sealed)");
        var install=new Button("Install chat fixture grammar");
        var clear=new Button("Clear conversation");
        var send=new Button("Send");
        var transcript=new TextArea();transcript.setEditable(false);transcript.setWrapText(true);
        transcript.setPromptText("Boundary-delimited transcript (USER: … / ASSISTANT: …)");
        var input=new TextArea();input.setWrapText(true);input.setPrefRowCount(3);
        input.setPromptText("Type a message — Enter sends, Shift+Enter inserts a newline");
        var status=new Label("Install the chat fixture grammar and pick its version. Replies are real local completions; no provider requests.");
        status.setWrapText(true);
        status.setId("chat-status");
        final long[] chatVersion={0};
        final StringBuilder[] material={new StringBuilder()};

        Runnable sendAction=()->{
            String text=input.getText();
            if(text.isBlank()){status.setText("Type a message first.");return;}
            final long v;
            try{v=Long.parseLong(version.getText());}catch(RuntimeException x){status.setText("Invalid version: "+x.getMessage());return;}
            if(v<=0){status.setText("Invalid version — install the fixture or pick a sealed version.");return;}
            String prefix=material[0].toString()+"USER: "+text;
            final String prefixF=prefix;
            send.setDisable(true);install.setDisable(true);
            status.setText("Completing locally under the common machine…");
            var task=new Task<Reply>(){@Override protected Reply call()throws Exception{
                try(var c=Database.open(db)){return completeOnce(c,v,prefixF);}
            }};
            task.setOnSucceeded(x->{
                var reply=task.getValue();
                if(reply.completionStatus().equals(Mechanics.STATUS_SUPPORTED)){
                    material[0].setLength(0);material[0].append(reply.replyMaterial());
                    transcript.setText(material[0].toString());
                    status.setText("SUPPORTED — reply derived by production "+reply.productionName()+" ("+reply.production()
                        +"), reconstructed byte-for-byte from the derivation · "+reply.firings()+" firings · "+reply.elapsedMs()+" ms"
                        +(reply.truncated()?" · bounded/truncated":"")
                        +" · completion.result telemetry recorded (existing SessionTelemetry JSONL)");
                    input.clear();
                }else{
                    status.setText(reply.completionStatus()+" — no supported reply for this input ("+reply.diagnostic()
                        +") · completion.result telemetry recorded");
                }
                send.setDisable(false);install.setDisable(false);
            });
            task.setOnFailed(x->{status.setText("Chat failed: "+task.getException());send.setDisable(false);install.setDisable(false);});
            executor.execute(task);
        };
        install.setOnAction(e->{
            install.setDisable(true);send.setDisable(true);
            status.setText("Installing the hand-authored chat fixture grammar…");
            var task=new Task<ChatFixture.Chat>(){@Override protected ChatFixture.Chat call()throws Exception{
                try(var c=Database.open(db)){return ChatFixture.install(c);}
            }};
            task.setOnSucceeded(x->{
                var chat=task.getValue();chatVersion[0]=chat.version();
                version.setText(""+chat.version());
                status.setText("Chat fixture grammar version "+chat.version()+" ready: recognized 'hi' and 'bye' reply via distinct response-slot colors; two-turn sessions supported.");
                install.setDisable(false);send.setDisable(false);
            });
            task.setOnFailed(x->{status.setText("Fixture install failed: "+task.getException());install.setDisable(false);send.setDisable(false);});
            executor.execute(task);
        });
        clear.setOnAction(e->{
            material[0].setLength(0);transcript.clear();
            status.setText("Conversation cleared.");
        });
        send.setOnAction(e->sendAction.run());
        input.setOnKeyPressed(e->{
            if(e.getCode()==KeyCode.ENTER&&!e.isShiftDown()){e.consume();sendAction.run();}
        });
        VBox.setVgrow(transcript,Priority.ALWAYS);
        return new VBox(10,new HBox(8,new Label("Chat version:"),version,install,clear),
            transcript,new HBox(8,input,send),status);
    }
}
