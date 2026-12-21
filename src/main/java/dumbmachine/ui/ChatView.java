package dumbmachine.ui;

import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.ChatStore;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/** Gate F2 — the REAL integrated Chat (spec §3, §5-F2): a persistent JavaFX conversation view over the
 *  SAME common completion operation and telemetry as generation/recognition. No fixture is required:
 *  the user selects an existing learner (follow-latest) or pins a sealed version; every user
 *  contribution is persisted even when no reply is available/fails/cancels, and accepted replies are
 *  persisted separately with exact context/provenance. The transcript is the exact boundary-delimited
 *  material reconstructed from stored contributions. Chat runs on its OWN dedicated executor so the
 *  Learn coordinator (on the shared app worker) never blocks it; Send is real common completion with a
 *  request-epoch guard against stale results, Stop cancels the in-flight request, and no provider call
 *  ever occurs on the reply path. A clearly-labeled laboratory fixture remains only for demonstration. */
public final class ChatView {
    private ChatView(){}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,Duration.ofSeconds(15),42);
    /** Keep a bounded suffix of prior complete turns so long conversations stay within Mechanics' prefix cap. */
    private static final int MAX_SUFFIX_TURNS=6;

    private record Reply(String status,String replyText,String productionName,long production,
                         int firings,long elapsedMs,boolean truncated,String diagnostic,long version){}

    /** One local completion/recognition pass: no provider, no writes (persistence is done by the view). */
    private static Reply completeOnce(Connection c,long version,String prefix)throws Exception{
        var mechanics=new Mechanics(c);
        var r=mechanics.complete(new Mechanics.CompleteRequest(version,prefix,0,0,BOUNDS));
        if(r.status().equals(Mechanics.STATUS_SUPPORTED)){
            var comp=r.completions().get(0);
            String material=Mechanics.reconstructMaterial(c,comp.derivation()); // exact or throw
            // Chat correctness (spec §7.1.3): the completion must reproduce the supplied prefix EXACTLY
            // (history and user input are never rewritten), and the missing tail must be exactly ONE
            // assistant contribution — its boundary plus the reply text ending at the closed boundary.
            // Multiple invented exchanges or a fabricated future user turn are rejected, never displayed
            // or persisted.
            if(!material.startsWith(prefix))throw new IllegalStateException("Completion did not reproduce the exact prefix");
            String suffix=material.substring(prefix.length());
            if(!suffix.startsWith("\nASSISTANT: ")||!suffix.endsWith("\n"))
                throw new IllegalStateException("Completion lacks exactly one closed assistant boundary");
            String body=suffix.substring("\nASSISTANT: ".length(),suffix.length()-1);
            if(body.contains("\nUSER: ")||body.contains("\nASSISTANT: "))
                throw new IllegalStateException("Completion invented additional turns beyond the single assistant reply");
            String replyText=body;
            String name=Sql.string(c,"SELECT name FROM productions WHERE id=?",comp.production());
            return new Reply(Mechanics.STATUS_SUPPORTED,replyText,name,comp.production(),r.firings(),r.elapsedMs(),r.truncated(),"",version);
        }
        if(r.status().equals(Mechanics.STATUS_NONE)){
            var rec=mechanics.recognize(new Mechanics.RecognizeRequest(version,prefix+"\nASSISTANT: ",0,0,BOUNDS));
            String detail=rec.status().equals(Mechanics.STATUS_HYPOTHESIS)
                ?"possible new spans are hypotheses, never automatic memberships — enable learning to acquire evidence"
                :"material matches no supported production — enable learning to acquire rules";
            return new Reply(Mechanics.STATUS_NONE,null,null,0,r.firings(),r.elapsedMs(),r.truncated(),detail,version);
        }
        return new Reply(r.status(),null,null,0,r.firings(),r.elapsedMs(),r.truncated(),"",version);
    }

    public static VBox open(Path db){
        // Chat owns its own single-thread executor: independent from the shared app worker so a long
        // Learn population run (which occupies that worker) never blocks chat, per spec §3.
        ExecutorService executor=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"chat-completion");t.setDaemon(true);return t;});

        var convBox=new ComboBox<String>();
        convBox.setPromptText("Conversation");
        var newConv=new Button("New");
        var learnerBox=new ComboBox<String>();
        learnerBox.setPromptText("Learner (follow-latest)");
        var follow=new CheckBox("Follow latest");
        follow.setSelected(true);
        var pin=new TextField();pin.setPromptText("Pinned version id");
        pin.setDisable(true);
        var install=new Button("Lab: chat fixture (demo)");
        var clear=new Button("Clear");
        var send=new Button("Send");
        var stop=new Button("Stop");stop.setDisable(true);
        var transcript=new TextArea();transcript.setEditable(false);transcript.setWrapText(true);
        transcript.setPromptText("Boundary-delimited transcript (USER: … / ASSISTANT: …)");
        var input=new TextArea();input.setWrapText(true);input.setPrefRowCount(3);
        input.setPromptText("Type a message — Enter sends, Shift+Enter inserts a newline");
        var status=new Label("Select a conversation, choose a learner (follow-latest) or pin a version, then type. Replies are real local completions; no provider requests.");
        status.setWrapText(true);
        status.setId("chat-status");
        var derivation=new Label("");
        derivation.setWrapText(true);
        derivation.setId("chat-derivation");
        // user-authorized feedback/correction/example capture (spec §7.1.4): OPTIONAL explicit judgment
        // on the most recent assistant contribution, persisted as durable external evidence.
        var feedbackNote=new TextField();feedbackNote.setPromptText("Feedback note (optional)");
        var fbGood=new Button("Good");var fbBad=new Button("Bad");var fbFix=new Button("Correction");
        fbGood.setTooltip(new Tooltip("Endorse the latest assistant reply as good evidence"));
        fbBad.setTooltip(new Tooltip("Mark the latest assistant reply as a bad judgment"));
        fbFix.setTooltip(new Tooltip("Provide a correction for the latest assistant reply"));
        var feedbackStatus=new Label("");feedbackStatus.setWrapText(true);
        feedbackStatus.setId("chat-feedback-status");

        // mutable chat state
        final AtomicLong convId=new AtomicLong(-1);
        final AtomicLong requestEpoch=new AtomicLong(0);
        final java.util.concurrent.atomic.AtomicReference<Task<?>> currentTask=new java.util.concurrent.atomic.AtomicReference<>();
        final List<Long> learnerIds=new ArrayList<>();
        final boolean[] hasLearners={false};

        Runnable reloadConversations=()->{
            try(var c=Database.client(db)){
                String sel=convBox.getSelectionModel().getSelectedItem();
                var convs=ChatStore.conversations(c);
                String current=convId.get()<0?null:("Conv "+convId.get());
                convBox.getItems().clear();
                for(var conv:convs)convBox.getItems().add(("Conv "+conv.id())+" — "+conv.label());
                if(convs.isEmpty())convBox.getItems().add("(none yet)");
                if(current!=null&&convBox.getItems().contains(current))convBox.getSelectionModel().select(current);
                else if(sel!=null&&convBox.getItems().contains(sel))convBox.getSelectionModel().select(sel);
                else convBox.getSelectionModel().selectFirst();
            }catch(Exception x){status.setText("Error loading conversations: "+x.getMessage());}
        };
        Runnable reloadLearners=()->{
            try(var c=Database.client(db)){
                var store=new PopulationStore(c);
                var pop=store.defaultPopulation();
                learnerIds.clear();
                learnerBox.getItems().clear();
                for(var l:store.learners(pop.id())){
                    learnerIds.add(l.id());
                    learnerBox.getItems().add(l.name()+" — v"+l.currentVersion()+" ["+l.state()+"]");
                }
                hasLearners[0]=!learnerIds.isEmpty();
                if(!learnerIds.isEmpty())learnerBox.getSelectionModel().selectFirst();
            }catch(Exception x){status.setText("Error loading learners: "+x.getMessage());}
        };
        Runnable reloadTranscript=()->{
            try(var c=Database.client(db)){
                transcript.setText(convId.get()<0?"":ChatStore.transcriptMaterial(c,convId.get()));
            }catch(Exception x){status.setText("Error loading conversation: "+x.getMessage());}
        };
        reloadLearners.run();
        reloadConversations.run();

        // Resolve the sealed version to use: follow the selected learner's head, else the pinned version.
        java.util.function.Supplier<Long> resolveVersion=()->{
            try(var c=Database.client(db)){
                if(follow.isSelected()){
                    int idx=learnerBox.getSelectionModel().getSelectedIndex();
                    if(idx<0||idx>=learnerIds.size())return null;
                    long learner=learnerIds.get(idx);
                    return new PopulationStore(c).getLearner(learner).currentVersion();
                }
                if(pin.getText()==null||pin.getText().isBlank())return null;
                long v=Long.parseLong(pin.getText());
                if(v<=0)return null;
                return v;
            }catch(Exception x){return null;}
        };
        follow.selectedProperty().addListener((o,a,b)->{pin.setDisable(b);status.setText(b
            ?"Following the selected learner's latest promoted version."
            :"Using the pinned version id for each reply.");});

        Runnable sendAction=()->{
            String text=input.getText();
            if(text==null||text.isBlank()){status.setText("Type a message first.");return;}
            if(convId.get()<0){
                // lazily create a conversation on first send
                Long learner=null;
                if(follow.isSelected()&&!learnerIds.isEmpty()){
                    int idx=learnerBox.getSelectionModel().getSelectedIndex();
                    if(idx>=0&&idx<learnerIds.size())learner=learnerIds.get(idx);
                }
                Long pinned=null;
                if(!follow.isSelected()&&pin.getText()!=null&&!pin.getText().isBlank())pinned=Long.parseLong(pin.getText());
                try(var c=Database.client(db)){
                    convId.set(ChatStore.createConversation(c,learner,pinned,follow.isSelected()));
                    reloadConversations.run();
                }catch(Exception x){status.setText("Error creating conversation: "+x.getMessage());return;}
            }
            final Long version=resolveVersion.get();
            if(version==null||version<=0){status.setText("No grammar version — select a learner to follow or pin a sealed version.");return;}
            final long versionF=version;
            final String textF=text;
            final String requestId=UUID.randomUUID().toString();
            final long epoch=requestEpoch.incrementAndGet();

            // bounded suffix of PRIOR complete turns (never the just-typed current message) plus the
            // new user text; always keeps the latest user contribution as the only gap to complete.
            final String prefix;
            try(var c=Database.client(db)){
                prefix=ChatStore.suffixPrefix(c,convId.get(),textF,MAX_SUFFIX_TURNS);
            }catch(Exception x){status.setText("Error preparing context: "+x.getMessage());return;}
            final String prefixF=prefix;

            // persist the user contribution immediately (even if the reply fails/cancels)
            final long[] userMsg={-1};
            try(var c=Database.client(db)){
                userMsg[0]=ChatStore.appendUser(c,convId.get(),textF,requestId);
            }catch(Exception x){status.setText("Error persisting message: "+x.getMessage());return;}
            final long userMsgF=userMsg[0];

            send.setDisable(true);stop.setDisable(false);install.setDisable(true);
            status.setText("Completing locally under the common machine (version "+versionF+")…");
            var task=new Task<Reply>(){@Override protected Reply call()throws Exception{
                try(var c=Database.client(db)){return completeOnce(c,versionF,prefixF);}
            }};
            currentTask.set(task);
            task.setOnSucceeded(evt->{
                currentTask.compareAndSet(task,null);
                if(epoch!=requestEpoch.get()){
                    status.setText("Cancelled — stale result ignored.");send.setDisable(false);stop.setDisable(true);install.setDisable(false);return;
                }
                var reply=task.getValue();
                stop.setDisable(true);
                if(reply.status().equals(Mechanics.STATUS_SUPPORTED)){
                    try(var c=Database.client(db)){
                        ChatStore.appendAssistant(c,convId.get(),reply.replyText(),prefixF,Mechanics.STATUS_SUPPORTED,
                            versionF,requestId,reply.production(),reply.firings(),reply.elapsedMs(),reply.truncated(),"",BOUNDS.seed());
                        ChatStore.resolveUser(c,userMsgF,Mechanics.STATUS_SUPPORTED,null);
                    }catch(Exception ex){status.setText("Error persisting reply: "+ex.getMessage());send.setDisable(false);install.setDisable(false);return;}
                    reloadTranscript.run();
                    derivation.setText("Reply derived by production "+reply.productionName()+" ("+reply.production()
                        +"), reconstructed byte-for-byte from its derivation · "+reply.firings()+" firings · "
                        +reply.elapsedMs()+" ms"+(reply.truncated()?" · bounded/truncated":"")
                        +" · completion.result telemetry recorded");
                    status.setText("SUPPORTED — reply derived under version "+reply.version()
                        +" · "+reply.firings()+" firings · "+reply.elapsedMs()+" ms"
                        +(reply.truncated()?" · bounded/truncated":""));
                    input.clear();
                }else{
                    try(var c=Database.client(db)){
                        ChatStore.resolveUser(c,userMsgF,reply.status(),reply.diagnostic());
                    }catch(Exception ex){/* best-effort */reloadTranscript.run();}
                    derivation.setText("");
                    status.setText(reply.status()+" — no supported reply ("+reply.diagnostic()+") · contribution persisted · completion.result telemetry recorded");
                }
                send.setDisable(false);install.setDisable(false);
            });
            task.setOnCancelled(x->{
                // §7.1.4: the real JavaFX cancelled callback (not only failure handling). The in-flight
                // query was interrupted and the user contribution is durably persisted as CANCELLED.
                currentTask.compareAndSet(task,null);
                try(var c=Database.client(db)){
                    ChatStore.resolveUser(c,userMsgF,Mechanics.STATUS_CANCELLED,"cancelled by user");
                }catch(Exception ignored){}
                status.setText("Cancelled — no reply produced; contribution persisted as CANCELLED.");
                derivation.setText("");
                send.setDisable(false);stop.setDisable(true);install.setDisable(false);
                reloadTranscript.run();
            });
            task.setOnFailed(x->{
                currentTask.compareAndSet(task,null);
                boolean stale=epoch!=requestEpoch.get();
                try(var c=Database.client(db)){
                    ChatStore.resolveUser(c,userMsgF,stale?Mechanics.STATUS_CANCELLED:"FAILED",
                        stale?"stale result after switch/clear":String.valueOf(task.getException()));
                }catch(Exception ignored){}
                status.setText(stale?"Stale result ignored after conversation switch/clear; contribution persisted."
                    :"Chat failed: "+task.getException()+" · contribution persisted.");
                derivation.setText("");
                send.setDisable(false);stop.setDisable(true);install.setDisable(false);
                reloadTranscript.run();
            });
            executor.execute(task);
        };
        stop.setOnAction(e->{
            // invalidate the in-flight request (stale-result guard) and cancel the bounded query
            requestEpoch.incrementAndGet();
            status.setText("Cancelling…");
            var cur=currentTask.get();
            if(cur!=null)cur.cancel(true);
            currentTask.set(null);
            send.setDisable(false);stop.setDisable(true);install.setDisable(false);
        });

        send.setOnAction(e->sendAction.run());
        input.setOnKeyPressed(e->{
            if(e.getCode()==KeyCode.ENTER&&!e.isShiftDown()){e.consume();sendAction.run();}
        });
        newConv.setOnAction(e->{
            requestEpoch.incrementAndGet();
            try(var c=Database.client(db)){
                long id=ChatStore.createConversation(c,follow.isSelected()&&!learnerIds.isEmpty()?learnerIds.get(0):null,
                    null,follow.isSelected());
                convId.set(id);
                reloadConversations.run();
                reloadTranscript.run();
                status.setText("New conversation started.");
            }catch(Exception x){status.setText("Error creating conversation: "+x.getMessage());}
        });
        convBox.setOnAction(e->{
            String sel=convBox.getSelectionModel().getSelectedItem();
            if(sel==null||!sel.startsWith("Conv "))return;
            long id=Long.parseLong(sel.substring("Conv ".length(),sel.indexOf(" —")));
            convId.set(id);
            requestEpoch.incrementAndGet();
            reloadTranscript.run();
            try(var c=Database.client(db)){
                var conv=ChatStore.conversation(c,id);
                follow.setSelected(conv.followLatest());
                pin.setText(conv.pinnedVersion()==null?"":(""+conv.pinnedVersion()));
                // §7.1.4 persist selected learner consistently: if the conversation is learner-owned,
                // point the follow-latest learner selector at that learner.
                if(conv.learnerId()!=null){
                    for(int i=0;i<learnerIds.size();i++){
                        if(learnerIds.get(i)==conv.learnerId()){learnerBox.getSelectionModel().select(i);break;}
                    }
                }
            }catch(Exception x){/* best-effort */reloadTranscript.run();}
        });
        clear.setOnAction(e->{
            requestEpoch.incrementAndGet();
            if(convId.get()>=0){
                try(var c=Database.client(db)){
                    for(var m:ChatStore.messages(c,convId.get())){
                        Sql.update(c,"DELETE FROM chat_messages WHERE id=?",m.id());
                    }
                    Sql.update(c,"DELETE FROM conversations WHERE id=?",convId.get());
                    convId.set(-1);
                }catch(Exception x){status.setText("Error clearing: "+x.getMessage());return;}
                reloadConversations.run();
            }
            transcript.clear();derivation.setText("");
            status.setText("Conversation cleared.");
        });
        // user-authorized feedback capture: apply to the latest assistant contribution in the open
        // conversation, tied to the selected follow-latest learner when present.
        java.util.function.Consumer<String> applyFeedback=vote->{
            if(convId.get()<0){feedbackStatus.setText("Open a conversation to record feedback.");return;}
            Long learner=(follow.isSelected()&&!learnerIds.isEmpty())?learnerIds.get(learnerBox.getSelectionModel().getSelectedIndex()):null;
            try(var c=Database.client(db)){
                long latest=Sql.number(c,"SELECT COALESCE((SELECT id FROM chat_messages WHERE conversation_id=? AND role='ASSISTANT' ORDER BY ord DESC LIMIT 1),0)",convId.get());
                if(latest==0){feedbackStatus.setText("No assistant reply yet to judge.");return;}
                ChatStore.recordFeedback(c,latest,learner==null?0:learner,vote,feedbackNote.getText()==null?null:feedbackNote.getText().strip());
                feedbackStatus.setText("Recorded "+vote+" on the latest reply"+(learner!=null?" for learner "+learner:"")+" · durable external evidence.");
                feedbackNote.clear();
            }catch(Exception x){feedbackStatus.setText("Feedback failed: "+x.getMessage());}
        };
        fbGood.setOnAction(e->applyFeedback.accept("GOOD"));
        fbBad.setOnAction(e->applyFeedback.accept("BAD"));
        fbFix.setOnAction(e->applyFeedback.accept("CORRECTION"));
        install.setOnAction(e->{
            // clearly-labeled laboratory demonstration only — never required for normal use
            requestEpoch.incrementAndGet();
            send.setDisable(true);stop.setDisable(true);install.setDisable(true);
            status.setText("Installing the hand-authored chat fixture grammar (laboratory demo)…");
            var task=new Task<ChatFixture.Chat>(){@Override protected ChatFixture.Chat call()throws Exception{
                try(var c=Database.client(db)){return ChatFixture.install(c);}
            }};
            task.setOnSucceeded(x->{
                var chat=task.getValue();
                follow.setSelected(false);pin.setText(""+chat.version());
                status.setText("Lab chat fixture grammar version "+chat.version()+" ready (demo). Select a learner or pin a version for the normal workflow.");
                send.setDisable(false);install.setDisable(false);
            });
            task.setOnFailed(x->{status.setText("Fixture install failed: "+task.getException());send.setDisable(false);install.setDisable(false);});
            executor.execute(task);
        });

        VBox.setVgrow(transcript,Priority.ALWAYS);
        var top=new VBox(8,
            new HBox(8,new Label("Conversation:"),convBox,newConv),
            new HBox(8,new Label("Learner:"),learnerBox,follow,new Label("Pin:"),pin),
            new HBox(8,install,clear));
        var feedbackRow=new HBox(8,new Label("Feedback:"),fbGood,fbBad,fbFix,feedbackNote);
        var feedbackBox=new VBox(4,feedbackRow,feedbackStatus);
        return new VBox(10,top,transcript,derivation,feedbackBox,new HBox(8,input,new VBox(4,send,stop)),status);
    }
}