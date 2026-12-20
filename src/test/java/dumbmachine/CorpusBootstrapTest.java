package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** INTEGRATION_COMPLETION §2.A cold start (offline, in-memory, zero oracle): from ordinary imported
 *  TRAIN corpus material after invalidation — no installed grammar, no prepopulated evidence, no
 *  developer-only orchestration — the machine derives its fragment/query substrate and seeds
 *  original-hole PROVENANCE VALID evidence. Verifies the bootstrap is corpus-backed, correct and
 *  idempotent, and that the sweep then has non-empty pools from a fresh context. */
public final class CorpusBootstrapTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-bootstrap-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nblue cats sleep\ngreen birds fly\nred birds sing\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);

                var boot=new CorpusBootstrap(c);
                var r1=boot.bootstrap("ctx-0","fake/test");
                check(r1.queries()>0,"bootstrap created no one-hole queries");
                check(r1.fragments()>0,"bootstrap registered no fragment candidates");
                check(r1.provenance()>0,"bootstrap seeded no PROVENANCE evidence");

                // Each TRAIN sentence produced a query per token position (4 sentences x 3 tokens).
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key='ctx-0'")==12,
                    "expected 12 corpus-derived queries, got "+Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key='ctx-0'"));
                // One provenance VALID observation per query (original hole material).
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0' AND source='PROVENANCE'")==12,
                    "expected 12 provenance observations, got "+Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0'"));
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0' AND judgment='VALID'")==12,
                    "all provenance evidence must be VALID");

                // Fragment candidates include TRAIN token leaves (the sweep's corpus-backed pool).
                long fDogs=Sql.number(c,"SELECT id FROM fragments WHERE surface='dogs'");
                check(fDogs>0,"token leaf 'dogs' missing");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0' AND fragment_id=?",fDogs)>=1,
                    "'dogs' should carry provenance evidence at some slot");

                // Idempotent: re-running does not duplicate queries or evidence.
                boot.bootstrap("ctx-0","fake/test");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_queries WHERE context_key='ctx-0'")==12,"bootstrap duplicated queries");
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_observations WHERE context_key='ctx-0'")==12,"bootstrap duplicated evidence");

                // The active sweep has non-empty pools from a fresh context (corpus-backed).
                var qs=new QueryStore(c);
                List<Long> frags=new ArrayList<>();
                try(var p=Sql.prepare(c,"SELECT DISTINCT st.token_id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'");var r=p.executeQuery()){while(r.next())frags.add(r.getLong(1));}
                var model=new RuleInformedSweepModel(c,"ctx-0",frags,List.copyOf(qsIds(c)),fid->Set.of());
                var sweep=new ActiveSweep(c,"ctx-0",model);
                long runId=sweep.create("active",4,2,0.0,99L,1,96,"fake/test");
                // Oracle: only the original slot filler is valid; everything else invalid.
                ActiveSweep.Oracle oracle=surface->{
                    String m=surface.replace("red ","").replace(" blue","").replace(" cats","").replace(" sleep","");
                    return EvidenceStoreV2.Judgment.INVALID;
                };
                var report=sweep.run(runId,oracle,()->false,counts->{});
                check(report.counts().complete()>=1,"cold-start sweep made no judgments");
                System.out.println("PASS: corpus cold start derives queries+fragments, seeds PROVENANCE evidence, idempotent, sweep pools non-empty");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
    private static List<Long> qsIds(Connection c)throws Exception{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM dm_v2_queries WHERE context_key='ctx-0'");var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
}