package dumbmachine.ui;

import dumbmachine.settings.ModelSettings;

import dumbmachine.evaluation.Benchmark;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Database;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

public final class PerformanceView {
    private PerformanceView(){}
    @FunctionalInterface private interface Work<T>{T run()throws Exception;}
    public static VBox open(Executor worker,Path db){
        var version=new TextField("1");version.setPrefColumnCount(5);
        var seed=new TextField("42");seed.setPrefColumnCount(5);
        var excluded=new TextField();excluded.setPromptText("Optional rule ID");excluded.setPrefColumnCount(8);
        var pool=new TextField("64");var depth=new TextField("4");var min=new TextField("2");var max=new TextField("24");
        var firings=new TextField("1000");var outputs=new TextField("200");var sample=new TextField("30");var timeout=new TextField("45");
        var model=new ModelPicker(ModelSettings.current().oracleModel(),true);
        var spend=new TextField("30000");var reserve=new TextField("1000");
        var prepare=new Button("Prepare benchmark");var refresh=new Button("Refresh measurements");
        var status=new Label("Local generation only. Run the saved random validation sample in Experiments to obtain judgments.");status.setWrapText(true);
        var grid=new GridPane();grid.setHgap(8);grid.setVgap(6);
        String[] names={"Version","Seed","Exclude rule","Pool","Depth","Min tokens","Max tokens","Firing cap","Output cap","Sample size","Timeout s","Budget µ$","Reserve µ$"};
        TextField[] inputs={version,seed,excluded,pool,depth,min,max,firings,outputs,sample,timeout,spend,reserve};
        for(int i=0;i<inputs.length;i++){
            inputs[i].setPrefColumnCount(7);
            grid.add(new Label(names[i]),(i%3)*2,i/3);
            grid.add(inputs[i],(i%3)*2+1,i/3);
        }
        var table=new TableView<Benchmark.Measurement>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        column(table,"Run",x->Long.toString(x.id()));
        column(table,"Version",x->Long.toString(x.version()));
        column(table,"Omitted rule",x->Objects.toString(x.excludedRule(),"—"));
        column(table,"Outputs",x->Long.toString(x.unique()));
        column(table,"Novel",x->Long.toString(x.novel()));
        column(table,"Validity",x->percent(x.validity()));
        column(table,"Judged",x->(x.valid()+x.invalid())+"/"+x.sampled());
        column(table,"Intermediate fragments",x->x.intermediateFragments()==0&&x.reusedIntermediates()==0?"—":(x.intermediateFragments()+" (+"+x.reusedIntermediates()+" reused)"));
        column(table,"Valid novel/KiB",x->decimal(x.efficiency()));
        var detail=new TextArea();detail.setEditable(false);detail.setWrapText(true);
        var x=new NumberAxis();x.setLabel("log10(1 + eligible distinct surfaces)");
        var y=new NumberAxis(0,100,20);y.setLabel("Sample validity (%)");
        var scatter=new ScatterChart<Number,Number>(x,y);scatter.setTitle("Productivity–validity frontier");scatter.setAnimated(false);
        var granX=new NumberAxis();granX.setLabel("Mean seed fragment tokens");
        var granY=new NumberAxis();granY.setLabel("Estimated valid novel surfaces / payload KiB");
        var granularity=new ScatterChart<Number,Number>(granX,granY);granularity.setTitle("Fragmentation efficiency");granularity.setAnimated(false);
        var costX=new NumberAxis();costX.setLabel("Cumulative reported cost ($), run only");
        var costY=new NumberAxis();costY.setLabel("Observed valid novel surfaces in sample");
        var economics=new ScatterChart<Number,Number>(costX,costY);economics.setTitle("Validation economics (known costs only)");economics.setAnimated(false);
        var chartNote=new Label("Select a run to compare only identical seed, generation budgets and oracle identity. Unresolved samples are not plotted.");chartNote.setWrapText(true);
        var charts=new TabPane(new Tab("Frontier",scatter),new Tab("Granularity",granularity),new Tab("Economics",economics));
        charts.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        var views=new TabPane(new Tab("Measurements",new SplitPane(table,detail)),new Tab("Graphs",new VBox(6,chartNote,charts)));
        views.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(charts,Priority.ALWAYS);VBox.setVgrow(views,Priority.ALWAYS);
        var box=new VBox(8,grid,new HBox(8,model,prepare,refresh),status,views);
        HBox.setHgrow(model,Priority.ALWAYS);
        class Controller{
            boolean busy;
            List<Benchmark.Measurement> data=List.of();
            <T> void execute(String message,Work<T> work,Consumer<T> done){
                if(busy)return;busy=true;prepare.setDisable(true);refresh.setDisable(true);status.setText(message);
                var task=new Task<T>(){@Override protected T call()throws Exception{return work.run();}};
                task.setOnSucceeded(e->{busy=false;prepare.setDisable(false);refresh.setDisable(false);done.accept(task.getValue());});
                task.setOnFailed(e->{busy=false;prepare.setDisable(false);refresh.setDisable(false);status.setText("Failed: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void reload(Long selected){
                execute("Reading persisted measurements…",()->{try(var c=Database.client(db)){return new Benchmark(c).recent(100);}},rows->{
                    data=rows;table.getItems().setAll(rows);
                    if(selected!=null)rows.stream().filter(r->r.id()==selected).findFirst().ifPresent(r->table.getSelectionModel().select(r));
                    if(table.getSelectionModel().getSelectedItem()==null&&!rows.isEmpty())table.getSelectionModel().select(0);
                    render(table.getSelectionModel().getSelectedItem());
                    status.setText(rows.size()+" saved benchmarks. New validation requests require Run / resume in Experiments.");
                });
            }
            void render(Benchmark.Measurement selected){
                scatter.getData().clear();granularity.getData().clear();economics.getData().clear();
                if(selected==null){detail.clear();return;}
                var matches=data.stream().filter(r->r.profile().equals(selected.profile())&&r.oracleVersion().equals(selected.oracleVersion())).toList();
                var normal=new XYChart.Series<Number,Number>();normal.setName("Full grammar");
                var ablation=new XYChart.Series<Number,Number>();ablation.setName("Rule ablation");
                var fragments=new XYChart.Series<Number,Number>();fragments.setName("Full grammar");
                var cost=new XYChart.Series<Number,Number>();cost.setName("Measured sample");
                for(var r:matches){
                    if(r.fullyBinary()){
                        var target=r.excludedRule()==null?normal:ablation;
                        target.getData().add(new XYChart.Data<>(Math.log10(1+r.eligible()),100*r.validity()));
                        if(r.excludedRule()==null&&r.efficiency()!=null)fragments.getData().add(new XYChart.Data<>(r.meanSeedTokens(),r.efficiency()));
                    }
                    if(r.accountedMicros()==r.knownMicros()&&r.attempts()>0)cost.getData().add(new XYChart.Data<>(r.knownMicros()/1e6,r.sampleValidNovel()));
                }
                scatter.getData().add(normal);scatter.getData().add(ablation);
                granularity.getData().add(fragments);economics.getData().add(cost);
                StringBuilder s=new StringBuilder();
                s.append("Run ").append(selected.id()).append(" | version ").append(selected.version()).append(" | oracle ").append(selected.oracleVersion()).append('\n');
                s.append(selected.profile()).append("\nValidation experiment: ").append(Objects.toString(selected.experiment(),"none")).append('\n');
                s.append("Distinct composed surfaces: ").append(selected.unique()).append(selected.bounded()?" (search truncated)":" (bounded search)").append('\n');
                s.append("Eligible: ").append(selected.eligible()).append(" | absent from TRAIN: ").append(selected.novel()).append(" (").append(percent(selected.novelty())).append(")\n");
                s.append("Frozen sample: ").append(selected.sampled()).append(" | valid ").append(selected.valid()).append(" | invalid ").append(selected.invalid()).append(" | uncertain ").append(selected.uncertain()).append(" | unknown ").append(selected.unknown()).append('\n');
                if(selected.fullyBinary()){
                    double[] ci=Benchmark.interval(selected.valid(),selected.sampled());
                    s.append("Validity: ").append(percent(selected.validity())).append(" | approximate 95% interval ").append(percent(ci[0])).append("–").append(percent(ci[1])).append('\n');
                    s.append("Estimated valid novel surfaces in observed eligible pool: ").append(decimal(selected.estimatedValidNovel())).append('\n');
                }else s.append("Validity estimate withheld until all sample labels are binary.\n");
                s.append("Payload proxy: ").append(selected.payloadBytes()).append(" bytes | seed fragments ").append(selected.seedFragments()).append(" | mean tokens ").append(decimal(selected.meanSeedTokens())).append('\n');
                s.append("Intermediate fragment productivity (new criterion, reported separately from completed-sentence productivity): ").append(selected.intermediateFragments()).append(" distinct composed fragments, ").append(selected.reusedIntermediates()).append(" reused as inputs by later compositions").append(selected.intermediateFragments()==0&&selected.reusedIntermediates()==0?" (fixture runs before schema v16 measured none; not evidence of absence)":"").append('\n');
                s.append("Valid novel / payload KiB: ").append(decimal(selected.efficiency())).append('\n');
                s.append("Firings ").append(selected.firings()).append(" | constructed derivations ").append(selected.derivations()).append(" | elapsed ms ").append(selected.elapsedMs()).append(" | surfaces/sec ").append(decimal(selected.throughput())).append('\n');
                s.append("Exact TEST surface hits: ").append(selected.heldoutHits()).append("/").append(selected.heldoutTotal()).append(" (bounded output intersection, not recognition recall)\n");
                s.append("Validation attempts ").append(selected.attempts()).append(" | known µ$ ").append(selected.knownMicros()).append(" | accounted µ$ ").append(selected.accountedMicros()).append('\n');
                if(selected.excludedRule()!=null){
                    matches.stream().filter(r->r.excludedRule()==null&&r.version()==selected.version()).findFirst().ifPresentOrElse(base->{
                        s.append("\nAblation of rule ").append(selected.excludedRule()).append(" vs full run ").append(base.id()).append(": ").append(selected.unique()-base.unique()).append(" observed distinct surfaces");
                        if(base.estimatedValidNovel()!=null&&selected.estimatedValidNovel()!=null)s.append("; ").append(decimal(selected.estimatedValidNovel()-base.estimatedValidNovel())).append(" estimated valid novel change");
                        s.append(". Matched budgets do not imply exhaustive marginal contribution.\n");
                    },()->s.append("\nNo matching full-grammar benchmark for this ablation.\n"));
                }
                s.append("\nSampling is uniform over observed distinct eligible outputs, not over all grammatical sentences. Payload is a representation proxy, not database disk size. Synthetic oracle is a fixture, not real language evidence.");
                detail.setText(s.toString());
            }
        }
        var controller=new Controller();
        table.getSelectionModel().selectedItemProperty().addListener((o,a,n)->controller.render(n));
        refresh.setOnAction(e->controller.reload(table.getSelectionModel().getSelectedItem()==null?null:table.getSelectionModel().getSelectedItem().id()));
        prepare.setOnAction(e->{
            final Benchmark.Config config;
            try{
                String m=model.value();if(!ModelSettings.compatibleModel(m))throw new IllegalArgumentException("Choose a valid oracle route");
                boolean fake=m.equals(new FakeOracle().version());
                var oracle=new OracleQueue.Config(fake?m:OpenRouterOracle.versionFor(m),0,Long.parseLong(spend.getText().strip()),fake?0:Long.parseLong(reserve.getText().strip()),"RANDOM",4);
                config=new Benchmark.Config(Long.parseLong(version.getText().strip()),excluded.getText().isBlank()?null:Long.parseLong(excluded.getText().strip()),Long.parseLong(seed.getText().strip()),Integer.parseInt(pool.getText().strip()),Integer.parseInt(depth.getText().strip()),Integer.parseInt(min.getText().strip()),Integer.parseInt(max.getText().strip()),Integer.parseInt(firings.getText().strip()),Integer.parseInt(outputs.getText().strip()),Integer.parseInt(sample.getText().strip()),Duration.ofSeconds(Long.parseLong(timeout.getText().strip())),oracle);
            }catch(RuntimeException failure){status.setText("Invalid settings: "+failure.getMessage());return;}
            controller.execute("Generating fixed-budget benchmark locally…",()->{try(var c=Database.client(db)){return new Benchmark(c).prepare(config);}},controller::reload);
        });
        controller.reload(null);return box;
    }
    private static void column(TableView<Benchmark.Measurement> table,String title,Function<Benchmark.Measurement,String> format){
        var col=new TableColumn<Benchmark.Measurement,String>(title);
        col.setCellValueFactory(r->new ReadOnlyStringWrapper(format.apply(r.getValue())));table.getColumns().add(col);
    }
    private static String decimal(Double x){return x==null?"—":String.format(Locale.ROOT,"%.2f",x);}
    private static String percent(Double x){return x==null?"—":String.format(Locale.ROOT,"%.1f%%",100*x);}
}
