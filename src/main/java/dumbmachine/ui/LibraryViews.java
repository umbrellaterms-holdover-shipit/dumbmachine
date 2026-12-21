package dumbmachine.ui;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.corpus.ArchiveImporter;
import dumbmachine.corpus.FolderImporter;
import dumbmachine.corpus.SourceFiles;
import dumbmachine.corpus.TranscriptImporter;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.Executor;

/** Bounded read-only inspectors and corpus import. All database work runs off the FX thread. */
public final class LibraryViews {
    private final Executor executor;   // STARTUP_RELIABILITY: read-only UI reads (bounded reads pool)
    private final Executor writes;     // STARTUP_RELIABILITY: imports/long user tasks (serialized)
    private final Window owner;
    private final Path db;
    private static final int PAGE_SIZE=250;
    private record View(String sql,List<String> columns){}
    private static final Map<String,View> VIEWS=Map.of(
        "Corpus",new View("SELECT id,name,kind,split,(SELECT COUNT(*) FROM source_sentences WHERE source_id=cs.id) FROM corpus_sources cs ORDER BY id DESC",List.of("ID","Source","Kind","Split","Utterances")),
        "Vocabulary / Colors",new View("SELECT t.id,t.surface,t.kind,COALESCE(f.id,0) FROM tokens t LEFT JOIN fragments f ON f.token_id=t.id ORDER BY t.id",List.of("ID","Token","Kind","Fragment ID")),
        "Fragments",new View("SELECT id,surface,token_count,depth,structural_key FROM fragments ORDER BY id",List.of("ID","Surface","Tokens","Depth","Structure")),
        "Productions / Versions",new View("SELECT g.id,g.label,g.sealed,(SELECT COUNT(*) FROM version_productions WHERE version_id=g.id),(SELECT COUNT(*) FROM version_memberships WHERE version_id=g.id) FROM grammar_versions g ORDER BY g.id DESC",List.of("ID","Version","Sealed","Rules","Memberships")),
        "Active Learning",new View("SELECT e.id,e.game,e.state,e.budget,(SELECT COUNT(*) FROM experiment_candidates WHERE experiment_id=e.id) FROM experiments e ORDER BY e.id DESC",List.of("ID","Game","State","Budget","Candidates")),
        "Experiments",new View("SELECT q.id,q.kind,q.candidate,q.criterion,COALESCE(o.judgment,'UNKNOWN') FROM queries q LEFT JOIN observations o ON o.query_id=q.id ORDER BY q.id DESC",List.of("Query ID","Kind","Candidate","Criterion","Judgment"))
    );
    private static final View COLORS=new View("SELECT id,name,description FROM colors ORDER BY id",List.of("ID","Color","Description"));
    private static final View SENTENCES=new View("SELECT id,surface FROM sentences WHERE split='TRAIN' ORDER BY id",List.of("ID","Training sentence"));
    private static final View ARCHIVES=new View("SELECT cs.id,cs.name,cs.split,am.role,COUNT(*),COUNT(DISTINCT am.id) FROM archive_message_occurrences a JOIN corpus_sources cs ON cs.id=a.source_id JOIN archive_messages am ON am.id=a.message_id GROUP BY cs.id,cs.name,cs.split,am.role ORDER BY cs.id DESC,am.role",List.of("Source ID","Source","Split","Role","Messages","Distinct messages"));
    private static final View RULES=new View("SELECT id,name,clips_text,provenance FROM productions ORDER BY id DESC",List.of("ID","Name","CLIPS","Provenance"));
    // Gate B: lossless source snapshots (exact bytes + encoding) and ordered transcript contributions.
    private static final View FILES=new View("SELECT sf.id,cs.name,sf.rel_path,sf.size,sf.encoding,substr(sf.digest,1,16) FROM source_files sf JOIN corpus_sources cs ON cs.id=sf.source_id ORDER BY sf.id DESC",List.of("File ID","Source","Path","Bytes","Encoding","Digest"));
    private static final View TRANSCRIPTS=new View("SELECT ao.message_id,ao.ordinal,am.role,am.text FROM archive_message_occurrences ao JOIN archive_messages am ON am.id=ao.message_id JOIN corpus_sources cs ON cs.id=ao.source_id WHERE cs.kind='TRANSCRIPT' ORDER BY ao.source_id,ao.ordinal",List.of("Message ID","Ordinal","Role","Exact text"));

    public LibraryViews(Executor reads,Executor writes,Window owner,Path db){this.executor=reads;this.writes=writes;this.owner=owner;this.db=db;}
    public boolean supports(String name){return VIEWS.containsKey(name);}

    public VBox open(String name){
        View initial=VIEWS.get(name);
        var table=new TableView<List<String>>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var status=new Label("Loading…");
        status.setWrapText(true);
        var previous=new Button("Previous");
        var next=new Button("Next");
        var refresh=new Button("Refresh");
        var page=new Label();
        var toolbar=new HBox(8,previous,next,refresh,page);
        var box=new VBox(12,toolbar,status,table);
        VBox.setVgrow(table,Priority.ALWAYS);
        class Controller {
            View view=initial;
            int offset=0;
            boolean busy=false;
            void columns(){
                table.getColumns().clear();
                for(int i=0;i<view.columns().size();i++){
                    final int index=i;
                    var column=new TableColumn<List<String>,String>(view.columns().get(i));
                    column.setCellValueFactory(row->new ReadOnlyStringWrapper(row.getValue().get(index)));
                    table.getColumns().add(column);
                }
            }
            void load(){
                if(busy)return;
                busy=true;
                previous.setDisable(true);next.setDisable(true);refresh.setDisable(true);
                int start=offset;View selected=view;
                var task=new Task<List<List<String>>>(){
                    @Override protected List<List<String>> call() throws Exception{
                        List<List<String>> rows=new ArrayList<>();
                        try(var c=Database.client(db);var p=Sql.prepare(c,selected.sql()+" LIMIT ? OFFSET ?",PAGE_SIZE+1,start);var r=p.executeQuery()){
                            while(r.next()){
                                List<String> row=new ArrayList<>();
                                for(int i=1;i<=selected.columns().size();i++)row.add(Objects.toString(r.getObject(i),""));
                                rows.add(List.copyOf(row));
                            }
                        }
                        return rows;
                    }
                };
                task.setOnSucceeded(e->{
                    var rows=task.getValue();
                    boolean more=rows.size()>PAGE_SIZE;
                    table.setItems(FXCollections.observableArrayList(rows.subList(0,Math.min(rows.size(),PAGE_SIZE))));
                    page.setText("Page "+(start/PAGE_SIZE+1));
                    status.setText(rows.isEmpty()?"No records":("Showing "+(start+1)+"–"+(start+table.getItems().size())));
                    busy=false;previous.setDisable(start==0);next.setDisable(!more);refresh.setDisable(false);
                });
                task.setOnFailed(e->{status.setText("Read failed: "+task.getException());busy=false;previous.setDisable(start==0);next.setDisable(true);refresh.setDisable(false);});
                executor.execute(task);
            }
            void switchView(View nextView){if(busy)return;view=nextView;offset=0;columns();load();}
            /** Preview a source snapshot's exact decoded content; capped so huge files stay responsive. */
            void openPreview(long fileId,String relPath){
                var area=new TextArea();
                area.setEditable(false);area.setWrapText(false);
                area.setPrefSize(960,620);
                var dialog=new Dialog<ButtonType>();
                dialog.setTitle("Snapshot preview — "+relPath);
                dialog.getDialogPane().setContent(area);
                dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
                area.setText("Loading…");
                var task=new Task<String>(){
                    @Override protected String call()throws Exception{
                        try(var c=Database.client(db)){
                            var sourceFiles=new SourceFiles(c);
                            var file=sourceFiles.file(fileId);
                            byte[] all=sourceFiles.bytes(fileId);
                            var decoded=SourceFiles.decode(all);
                            String text=decoded.text();
                            if(text.length()>200000)text=text.substring(0,200000)+"\n… [preview truncated]";
                            return "Encoding: "+decoded.label()+" | bytes: "+all.length+" | digest: "+file.digest()+"\n"+
                                "──────────────────────────────────────────────\n"+text;
                        }
                    }
                };
                task.setOnSucceeded(e->area.setText(task.getValue()));
                task.setOnFailed(e->area.setText("Preview failed: "+task.getException()));
                executor.execute(task);
                dialog.show();
            }
        }
        var controller=new Controller();
        // Double-click a snapshot row to preview its exact decoded content (loaded off the FX thread).
        table.setOnMouseClicked(event->{
            if(controller.view!=FILES||event.getClickCount()<2)return;
            var row=table.getSelectionModel().getSelectedItem();
            if(row==null||row.isEmpty())return;
            try{
                long fileId=Long.parseLong(row.get(0));
                controller.openPreview(fileId,row.get(2));
            }catch(NumberFormatException ignore){}
        });
        previous.setOnAction(e->{controller.offset=Math.max(0,controller.offset-PAGE_SIZE);controller.load();});
        next.setOnAction(e->{controller.offset+=PAGE_SIZE;controller.load();});
        refresh.setOnAction(e->controller.load());
        if(name.equals("Corpus")){
            var split=new ComboBox<CorpusImporter.Split>(FXCollections.observableArrayList(CorpusImporter.Split.values()));
            split.setValue(CorpusImporter.Split.TRAIN);
            var transcriptMode=new CheckBox("Transcript (USER:/ASSISTANT: delimited)");
            var importButton=new Button("Import text / archive ZIPs");
            var folderButton=new Button("Import source folder…");
            var importStatus=new Label("Text: one utterance per line. ZIP: visible user/assistant messages, split into utterances. Transcript: USER:/ASSISTANT: contributions kept in file order. TEST and DEV do not populate vocabulary.");
            importStatus.setWrapText(true);
            var sources=new Button("Sources");sources.setOnAction(e->controller.switchView(initial));
            var sentences=new Button("Training sentences");sentences.setOnAction(e->controller.switchView(SENTENCES));
            var archives=new Button("Archive messages");archives.setOnAction(e->controller.switchView(ARCHIVES));
            var snapshots=new Button("File snapshots");snapshots.setOnAction(e->controller.switchView(FILES));
            var transcripts=new Button("Transcripts");transcripts.setOnAction(e->controller.switchView(TRANSCRIPTS));
            snapshots.setTooltip(new Tooltip("Lossless source snapshots: exact bytes + encoding + digest. Double-click a row to preview."));
            toolbar.getChildren().addAll(sources,sentences,archives,snapshots,transcripts);
            Runnable finish=()->{
                importStatus.textProperty().unbind();
                importButton.setDisable(false);folderButton.setDisable(false);split.setDisable(false);transcriptMode.setDisable(false);
                controller.load();
            };
            importButton.setOnAction(e->{
                var chooser=new FileChooser();chooser.setTitle("Import corpus or conversation archives");
                chooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Corpus files","*.txt","*.zip"),new FileChooser.ExtensionFilter("All files","*.*"));
                var selected=chooser.showOpenMultipleDialog(owner);
                if(selected==null||selected.isEmpty()||split.getValue()==null)return;
                var partition=split.getValue();
                boolean asTranscript=transcriptMode.isSelected();
                importButton.setDisable(true);folderButton.setDisable(true);split.setDisable(true);transcriptMode.setDisable(true);
                var task=new Task<String>(){
                    @Override protected String call()throws Exception{
                        var summary=new ArrayList<String>();int index=0;
                        try(Connection c=Database.client(db)){
                            for(var file:selected){
                                index++;
                                String prefix="["+index+"/"+selected.size()+"] "+file.getName();
                                updateMessage(prefix+" — reading…");
                                dumbmachine.telemetry.SessionTelemetry.event("corpus.import.start",Map.of("file",file.getName(),"bytes",file.length(),"split",partition.name(),"mode",asTranscript?"transcript":"lines"));
                                try{
                                    String lower=file.getName().toLowerCase(Locale.ROOT);
                                    if(lower.endsWith(".zip")){
                                        var result=new ArchiveImporter(c).importFile(file.toPath(),partition,p->updateMessage(prefix+" — "+p.messages()+" messages; "+p.duplicates()+" duplicate messages; "+p.newSentences()+" new utterances"));
                                        var p=result.progress();
                                        summary.add(file.getName()+": "+(result.alreadyImported()?"already imported":p.messages()+" messages, "+p.duplicates()+" duplicates, "+p.newSentences()+" new utterances"));
                                    }else if(asTranscript){
                                        var result=new TranscriptImporter(c).importFile(file.toPath(),partition,p->updateMessage(prefix+" — "+p.messages()+" messages; "+p.duplicates()+" duplicate messages; "+p.newSentences()+" new utterances"));
                                        var p=result.progress();
                                        summary.add(file.getName()+": "+(result.alreadyImported()?"already imported":p.messages()+" contributions, "+p.duplicates()+" duplicates, "+p.newSentences()+" new utterances"));
                                    }else{
                                        var result=new CorpusImporter(c).importFile(file.toPath(),partition);
                                        summary.add(file.getName()+": "+(result.alreadyImported()?"already imported":result.lines()+" lines, "+result.newSentences()+" new utterances"));
                                    }
                                }catch(Exception failure){
                                    summary.add(file.getName()+": failed — "+failure.getMessage());
                                    dumbmachine.telemetry.SessionTelemetry.error("corpus.import",failure);
                                    if(Thread.currentThread().isInterrupted())break;
                                }
                            }
                        }
                        dumbmachine.telemetry.SessionTelemetry.event("corpus.import.end",Map.of("split",partition.name(),"summary",summary));
                        return String.join("\n",summary);
                    }
                };
                importStatus.textProperty().bind(task.messageProperty());
                task.setOnSucceeded(done->{importStatus.setText(task.getValue());finish.run();});
                task.setOnFailed(failed->{importStatus.setText("Import failed: "+task.getException());finish.run();});
                writes.execute(task);
            });
            folderButton.setOnAction(e->{
                var chooser=new DirectoryChooser();chooser.setTitle("Import a source folder as a lossless snapshot");
                var dir=chooser.showDialog(owner);
                if(dir==null)return;
                folderButton.setDisable(true);importButton.setDisable(true);split.setDisable(true);transcriptMode.setDisable(true);
                var task=new Task<String>(){
                    @Override protected String call()throws Exception{
                        try(Connection c=Database.client(db)){
                            updateMessage("Walking folder and hashing files…");
                            var result=new FolderImporter(c).importFolder(dir.toPath(),p->updateMessage("Imported "+p.files()+" files ("+p.bytes()+" bytes); skipped "+p.secretsSkipped()+" secret, "+p.otherSkipped()+" other"));
                            var p=result.progress();
                            dumbmachine.telemetry.SessionTelemetry.event("corpus.folder.import",Map.of("folder",dir.getName(),"files",String.valueOf(p.files()),"bytes",String.valueOf(p.bytes()),"secretsSkipped",String.valueOf(p.secretsSkipped()),"otherSkipped",String.valueOf(p.otherSkipped())));
                            var out=new StringBuilder(result.alreadyImported()?"Source already imported (identical snapshot: "
                                :"Snapshot imported (lossless): ")
                                .append(p.files()).append(" files, ").append(p.bytes()).append(" bytes")
                                .append(", encoding detected per file");
                            if(p.secretsSkipped()>0)out.append("; ").append(p.secretsSkipped()).append(" secret file(s) skipped");
                            if(p.otherSkipped()>0)out.append("; ").append(p.otherSkipped()).append(" other entry/entries skipped");
                            if(p.truncated())out.append(" [TRUNCATED at size/count limits]");
                            return out.toString();
                        }
                    }
                };
                importStatus.textProperty().bind(task.messageProperty());
                task.setOnSucceeded(done->{importStatus.setText(task.getValue());finish.run();});
                task.setOnFailed(failed->{importStatus.setText("Folder import failed: "+task.getException());finish.run();});
                writes.execute(task);
            });
            box.getChildren().add(0,new VBox(8,new HBox(8,new Label("Split"),split,importButton,folderButton),transcriptMode,importStatus));
        }else if(name.equals("Vocabulary / Colors")){
            var vocabulary=new Button("Tokens");vocabulary.setOnAction(e->controller.switchView(initial));
            var colors=new Button("Colors");colors.setOnAction(e->controller.switchView(COLORS));
            toolbar.getChildren().addAll(vocabulary,colors);
        }else if(name.equals("Productions / Versions")){
            var versions=new Button("Versions");versions.setOnAction(e->controller.switchView(initial));
            var rules=new Button("Rules");rules.setOnAction(e->controller.switchView(RULES));
            toolbar.getChildren().addAll(versions,rules);
        }
        controller.columns();controller.load();
        return box;
    }
}
