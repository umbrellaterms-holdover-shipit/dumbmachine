package dumbmachine.ui;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.corpus.ArchiveImporter;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.Executor;

/** Bounded read-only inspectors and corpus import. All database work runs off the FX thread. */
public final class LibraryViews {
    private final Executor executor;
    private final Window owner;
    private final Path db;
    private static final int PAGE_SIZE=250;
    private record View(String sql,List<String> columns){}
    private static final Map<String,View> VIEWS=Map.of(
        "Corpus",new View("SELECT id,name,split,(SELECT COUNT(*) FROM source_sentences WHERE source_id=cs.id) FROM corpus_sources cs ORDER BY id DESC",List.of("ID","Source","Split","Utterances")),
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

    public LibraryViews(Executor executor,Window owner,Path db){this.executor=executor;this.owner=owner;this.db=db;}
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
                        try(var c=Database.open(db);var p=Sql.prepare(c,selected.sql()+" LIMIT ? OFFSET ?",PAGE_SIZE+1,start);var r=p.executeQuery()){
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
        }
        var controller=new Controller();
        previous.setOnAction(e->{controller.offset=Math.max(0,controller.offset-PAGE_SIZE);controller.load();});
        next.setOnAction(e->{controller.offset+=PAGE_SIZE;controller.load();});
        refresh.setOnAction(e->controller.load());
        if(name.equals("Corpus")){
            var split=new ComboBox<CorpusImporter.Split>(FXCollections.observableArrayList(CorpusImporter.Split.values()));
            split.setValue(CorpusImporter.Split.TRAIN);
            var importButton=new Button("Import text / archive ZIPs");
            var importStatus=new Label("Text: one utterance per line. ZIP: visible user/assistant messages, split into utterances. TEST and DEV do not populate vocabulary.");
            importStatus.setWrapText(true);
            var sources=new Button("Sources");sources.setOnAction(e->controller.switchView(initial));
            var sentences=new Button("Training sentences");sentences.setOnAction(e->controller.switchView(SENTENCES));
            var archives=new Button("Archive messages");archives.setOnAction(e->controller.switchView(ARCHIVES));
            toolbar.getChildren().addAll(sources,sentences,archives);
            importButton.setOnAction(e->{
                var chooser=new FileChooser();chooser.setTitle("Import corpus or conversation archives");
                chooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Corpus files","*.txt","*.zip"),new FileChooser.ExtensionFilter("All files","*.*"));
                var selected=chooser.showOpenMultipleDialog(owner);
                if(selected==null||selected.isEmpty()||split.getValue()==null)return;
                var partition=split.getValue();
                importButton.setDisable(true);split.setDisable(true);
                var task=new Task<String>(){
                    @Override protected String call()throws Exception{
                        var summary=new ArrayList<String>();int index=0;
                        try(Connection c=Database.open(db)){
                            for(var file:selected){
                                index++;
                                String prefix="["+index+"/"+selected.size()+"] "+file.getName();
                                updateMessage(prefix+" — reading…");
                                dumbmachine.telemetry.SessionTelemetry.event("corpus.import.start",Map.of("file",file.getName(),"bytes",file.length(),"split",partition.name()));
                                try{
                                    if(file.getName().toLowerCase(Locale.ROOT).endsWith(".zip")){
                                        var result=new ArchiveImporter(c).importFile(file.toPath(),partition,p->updateMessage(prefix+" — "+p.messages()+" messages; "+p.duplicates()+" duplicate messages; "+p.newSentences()+" new utterances"));
                                        var p=result.progress();
                                        summary.add(file.getName()+": "+(result.alreadyImported()?"already imported":p.messages()+" messages, "+p.duplicates()+" duplicates, "+p.newSentences()+" new utterances"));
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
                task.setOnSucceeded(done->{
                    importStatus.textProperty().unbind();importStatus.setText(task.getValue());
                    importButton.setDisable(false);split.setDisable(false);controller.load();
                });
                task.setOnFailed(failed->{importStatus.textProperty().unbind();importStatus.setText("Import failed: "+task.getException());importButton.setDisable(false);split.setDisable(false);controller.load();});
                executor.execute(task);
            });
            box.getChildren().add(0,new VBox(8,new HBox(8,new Label("Split"),split,importButton),importStatus));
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
