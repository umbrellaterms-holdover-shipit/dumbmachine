package dumbmachine.ui;

import dumbmachine.corpus.CorpusImporter;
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
        "Corpus",new View("SELECT id,name,split,(SELECT COUNT(*) FROM source_sentences WHERE source_id=cs.id) FROM corpus_sources cs ORDER BY id DESC",List.of("ID","Source","Split","Lines")),
        "Vocabulary / Colors",new View("SELECT t.id,t.surface,t.kind,COALESCE(f.id,0) FROM tokens t LEFT JOIN fragments f ON f.token_id=t.id ORDER BY t.id",List.of("ID","Token","Kind","Fragment ID")),
        "Fragments",new View("SELECT id,surface,token_count,depth,structural_key FROM fragments ORDER BY id",List.of("ID","Surface","Tokens","Depth","Structure")),
        "Productions / Versions",new View("SELECT g.id,g.label,g.sealed,(SELECT COUNT(*) FROM version_productions WHERE version_id=g.id),(SELECT COUNT(*) FROM version_memberships WHERE version_id=g.id) FROM grammar_versions g ORDER BY g.id DESC",List.of("ID","Version","Sealed","Rules","Memberships")),
        "Active Learning",new View("SELECT e.id,e.game,e.state,e.budget,(SELECT COUNT(*) FROM experiment_candidates WHERE experiment_id=e.id) FROM experiments e ORDER BY e.id DESC",List.of("ID","Game","State","Budget","Candidates")),
        "Experiments",new View("SELECT q.id,q.kind,q.candidate,q.criterion,COALESCE(o.judgment,'UNKNOWN') FROM queries q LEFT JOIN observations o ON o.query_id=q.id ORDER BY q.id DESC",List.of("Query ID","Kind","Candidate","Criterion","Judgment"))
    );
    private static final View COLORS=new View("SELECT id,name,description FROM colors ORDER BY id",List.of("ID","Color","Description"));
    private static final View SENTENCES=new View("SELECT id,surface FROM sentences WHERE split='TRAIN' ORDER BY id",List.of("ID","Training sentence"));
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
            var importButton=new Button("Import UTF-8 corpus");
            var importStatus=new Label("One utterance per nonblank line. TEST and DEV do not populate vocabulary.");
            importStatus.setWrapText(true);
            var sources=new Button("Sources");sources.setOnAction(e->controller.switchView(initial));
            var sentences=new Button("Training sentences");sentences.setOnAction(e->controller.switchView(SENTENCES));
            toolbar.getChildren().addAll(sources,sentences);
            importButton.setOnAction(e->{
                var chooser=new FileChooser();chooser.setTitle("Import corpus");
                var selected=chooser.showOpenDialog(owner);
                if(selected==null||split.getValue()==null)return;
                var partition=split.getValue();
                importButton.setDisable(true);split.setDisable(true);
                importStatus.setText("Importing "+selected.getName()+"…");
                var task=new Task<CorpusImporter.Result>(){
                    @Override protected CorpusImporter.Result call()throws Exception{
                        try(Connection c=Database.open(db)){return new CorpusImporter(c).importFile(selected.toPath(),partition);}
                    }
                };
                task.setOnSucceeded(done->{
                    var result=task.getValue();
                    importStatus.setText(result.alreadyImported()?"Source already imported":("Imported "+result.lines()+" lines; "+result.newSentences()+" new sentences."));
                    importButton.setDisable(false);split.setDisable(false);controller.load();
                });
                task.setOnFailed(failed->{importStatus.setText("Import failed: "+task.getException());importButton.setDisable(false);split.setDisable(false);});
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
