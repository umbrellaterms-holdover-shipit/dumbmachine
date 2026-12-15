package dumbmachine;

import dumbmachine.corpus.*;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

public final class BenchmarkTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-benchmark-test-");
        try(var c=Database.memory()){
            Path train=dir.resolve("train.txt"),test=dir.resolve("test.txt");
            Files.writeString(train,"red dogs run\n");Files.writeString(test,"blue cats sleep\n");
            var importer=new CorpusImporter(c);importer.importFile(train,CorpusImporter.Split.TRAIN);importer.importFile(test,CorpusImporter.Split.TEST);
            var fake=new FakeOracle();
            var benchmark=new Benchmark(c);
            var demo=DemoGrammar.install(c);
            var oracle=new OracleQueue.Config(fake.version(),0,0,0,"RANDOM",2);
            var cfg=new Benchmark.Config(demo.version(),null,42,64,4,3,12,500,100,10,Duration.ofSeconds(30),oracle);
            var pool=List.of("red dogs run","blue cats sleep","blue dogs run","dogs red run");
            long id=benchmark.register(cfg,pool,12,9,100,false);
            var before=benchmark.read(id);
            check(before.unique()==4&&before.eligible()==3&&before.novel()==2,"Novelty or holdout count");
            check(before.heldoutHits()==1&&before.heldoutTotal()==1,"Holdout intersection");
            check(before.sampled()==3&&before.unknown()==3&&before.validity()==null,"No invented validity");
            check(Sql.number(c,"SELECT COUNT(*) FROM queries WHERE candidate='blue cats sleep'")==0,"Held-out surface sent to acquisition");
            new OracleQueue(c).run(before.experiment(),fake,()->false,p->{});
            var after=benchmark.read(id);
            check(after.fullyBinary()&&after.valid()==2&&after.invalid()==1,"Labels");
            check(Math.abs(after.validity()-2.0/3)<1e-9&&Math.abs(after.estimatedValidNovel()-1)<1e-9,"Validity/novel productivity");
            check(after.attempts()==3&&after.efficiency()!=null,"Cost/size metrics");
            long rule=Sql.number(c,"SELECT MIN(production_id) FROM version_productions WHERE version_id=?",demo.version());
            var ablated=new Benchmark.Config(demo.version(),rule,42,64,4,3,12,500,100,10,Duration.ofSeconds(30),oracle);
            var ab=benchmark.read(benchmark.register(ablated,List.of("red dogs run"),2,1,20,false));
            check(ab.unique()==1&&ab.payloadBytes()<after.payloadBytes(),"Ablation size");
            check(ab.valid()==1&&ab.attempts()==0,"Cached fixed sample");
            var small=new Benchmark.Config(demo.version(),null,42,64,4,3,12,500,100,1,Duration.ofSeconds(30),oracle);
            long one=benchmark.register(small,pool,12,9,100,false),two=benchmark.register(small,pool,12,9,100,false);
            check(Sql.string(c,"SELECT surface FROM benchmark_surfaces WHERE run_id=? AND sampled=1",one).equals(Sql.string(c,"SELECT surface FROM benchmark_surfaces WHERE run_id=? AND sampled=1",two)),"Frozen sample reproducibility");
            check(benchmark.interval(0,10)[0]<1e-9&&benchmark.interval(10,10)[1]>.999,"Interval bounds");
            check(benchmark.recent(10).size()==4,"History");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: benchmark sampling, holdout isolation, novelty, cache, ablation and metrics");
    }
}
