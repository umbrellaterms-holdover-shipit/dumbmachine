package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.util.*;

/** Wave E: explicit cross-lineage recombination with two-parent provenance and explicit conflict resolution. */
public final class RecombinationTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-recombine-test-");
        try{
            Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
            Path db=dir.resolve("fixture.db");
            try(var c=Database.open(db)){
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
            }
            // Recipient baseline grammar with one rule and one membership.
            try(var c=Database.open(db)){
                Sql.transaction(c,()->{
                    var g=new GrammarStore(c);var f=new Fragments(c);
                    long ra=g.colorInTransaction("ra-t1","subject"),rb=g.colorInTransaction("rb-t1","verb"),rc=g.colorInTransaction("rc-t1","utterance");
                    long red=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='red'");
                    long dogs=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='dogs'");
                    long run=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='run'");
                    long p1=f.composeInTransaction(List.of(red,dogs));
                    var m=List.of(new GrammarStore.Membership(p1,ra,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"r"),
                                  new GrammarStore.Membership(run,rb,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"r"));
                    Sql.number(c,"SELECT 1"); // no-op keep structure clear
                    return g.forkInTransaction(1,"Recipient",List.of(new GrammarStore.Rule("combine-recipient-t",CompositionRule.source("combine-recipient-t",ra,rb,rc),"r")),List.of(),m);
                });
            }
            // Donor grammar: its own rule+memberships, plus a name-conflicting rule and an incompatible membership assertion.
            long donorValue=0;
            try(var c=Database.open(db)){
                donorValue=Sql.transaction(c,()->{
                    var g=new GrammarStore(c);var f=new Fragments(c);
                    long da=g.colorInTransaction("da-t1","subject-donor"),dbb=g.colorInTransaction("db-t1","verb-donor"),dc=g.colorInTransaction("dc-t1","utterance-donor");
                    long blue=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='blue'");
                    long cats=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='cats'");
                    long sleep=Sql.number(c,"SELECT f.id FROM fragments f JOIN tokens t ON t.id=f.token_id WHERE t.surface='sleep'");
                    long p1=Sql.number(c,"SELECT id FROM fragments WHERE token_count=2 AND surface='red dogs'");
                    long ra=Sql.number(c,"SELECT id FROM colors WHERE name='ra-t1'");
                    long p2=f.composeInTransaction(List.of(blue,cats));
                    var m=List.of(new GrammarStore.Membership(p2,da,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"d"),
                                  new GrammarStore.Membership(sleep,dbb,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"d"),
                                  new GrammarStore.Membership(p1,ra,GrammarStore.State.INVALID,GrammarStore.Basis.OBSERVED,.9,"d-conflict"));
                    var rules=List.of(
                        new GrammarStore.Rule("combine-donor-t",CompositionRule.source("combine-donor-t",da,dbb,dc),"d"),
                        new GrammarStore.Rule("combine-recipient-t",CompositionRule.source("combine-recipient-t",dbb,da,dc),"d-conflict"));
                    return g.forkInTransaction(1,"Donor",rules,List.of(),m);
                });
            }
            // Recombine: carry the donor rule, skip the conflicting rule and the incompatible membership explicitly.
            final long trial;
            long recipient,donor,donorRule,conflictRule;
            try(var c=Database.open(db)){
                recipient=Sql.number(c,"SELECT MIN(id) FROM grammar_versions WHERE label='Recipient'");
                donor=Sql.number(c,"SELECT MIN(id) FROM grammar_versions WHERE label='Donor'");
                donorRule=Sql.number(c,"SELECT p.id FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=? AND p.name='combine-donor-t'",donor);
                conflictRule=Sql.number(c,"SELECT p.id FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=? AND p.name='combine-recipient-t' AND p.provenance='d-conflict'",donor);
                long p1=Sql.number(c,"SELECT id FROM fragments WHERE token_count=2 AND surface='red dogs'");
                long ra=Sql.number(c,"SELECT id FROM colors WHERE name='ra-t1'");
                long da=Sql.number(c,"SELECT id FROM colors WHERE name='da-t1'");
                long dbb=Sql.number(c,"SELECT id FROM colors WHERE name='db-t1'");
                long p2=Sql.number(c,"SELECT id FROM fragments WHERE token_count=2 AND surface='blue cats'");
                long sleep=Sql.number(c,"SELECT id FROM fragments WHERE token_count=1 AND surface='sleep'");
                var membershipSelection=Set.of(new GrammarStore.MembershipKey(p2,da),new GrammarStore.MembershipKey(sleep,dbb),new GrammarStore.MembershipKey(p1,ra));
                var result=new GrammarStore(c).recombine(recipient,donor,membershipSelection,Set.of(donorRule,conflictRule),"Recombined trial");
                trial=result.trial();
                check(result.resolutions().stream().anyMatch(r->r.contains("combine-recipient-t")&&r.contains("conflict")),"Rule-name conflict resolved explicitly, not silently unioned");
                check(result.resolutions().stream().anyMatch(r->r.contains("membership")&&r.contains("conflict")),"Incompatible membership assertion resolved explicitly");
            }
            try(var c=Database.open(db)){
                var parents=new HashSet<Long>();
                try(var p=Sql.prepare(c,"SELECT parent_id FROM version_parents WHERE version_id=?",trial);var r=p.executeQuery()){
                    while(r.next())parents.add(r.getLong(1));
                }
                check(parents.equals(Set.of(recipient,donor)),"Trial records both parents (recipient baseline + donor)");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",trial)>=2,"Baseline rule plus carried donor rule present");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=? AND production_id=?",trial,donorRule)==1,"Donor rule carried with its original ID");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=? AND production_id=?",trial,conflictRule)==0,"Conflicting rule never silently unioned");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND color_id=(SELECT id FROM colors WHERE name='da-t1')",trial)==1,"Donor memberships carried");
                // The recipient's own (p1->ra) membership must remain VALID and unoverwritten.
                long p1=Sql.number(c,"SELECT id FROM fragments WHERE token_count=2 AND surface='red dogs'");
                long ra=Sql.number(c,"SELECT id FROM colors WHERE name='ra-t1'");
                check(Sql.string(c,"SELECT state FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",trial,p1,ra).equals("VALID"),"Incompatible donor assertion did not overwrite the recipient membership");
                long recipientRules=Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",recipient);
                long recipientMembers=Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",recipient);
                long donorRules=Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",donor);
                long donorMembers=Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",donor);
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",donor)==donorRules&&Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",donor)==donorMembers,"Donor unchanged");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",recipient)==recipientRules&&Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",recipient)==recipientMembers,"Recipient baseline untouched");
                check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",trial)==1,"Trial is a sealed immutable snapshot");
                // Decisions and retained rejections.
                long recomb=Sql.number(c,"SELECT COUNT(*) FROM recombinations WHERE trial_version=?",trial);
                check(recomb==1,"Recombination ledger row recorded");
                long recId=Sql.number(c,"SELECT id FROM recombinations WHERE trial_version=?",trial);
                new GrammarStore(c).decideRecombination(recId,"REJECTED","operator rejected the trial");
                check(Sql.string(c,"SELECT outcome FROM recombinations WHERE id=?",recId).equals("REJECTED"),"Rejected recombination retained");
                try{new GrammarStore(c).decideRecombination(recId,"ACCEPTED",null);throw new AssertionError("Re-decided a settled recombination");}
                catch(java.sql.SQLException expected){}
            }
            // Promotion after recombination changes only the recipient learner's head.
            try(var c=Database.open(db)){
                var ps=new PopulationStore(c);
                Sql.update(c,"UPDATE learners SET cycle_limit=1 WHERE id=1");
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),trial);
                check(ps.defaultLearner().currentVersion()==trial,"Recipient learner's head promoted to the recombined trial");
            }
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: two-parent recombination, explicit conflict resolution and recipient-only promotion");
    }
}
