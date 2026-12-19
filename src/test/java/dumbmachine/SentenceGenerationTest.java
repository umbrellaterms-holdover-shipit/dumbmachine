package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.*;
import dumbmachine.oracle.Criteria;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Phase 6 acceptance (offline, in-memory, fixture grammar with learned punctuation, real native
 *  worker, no paid inference): the sentence path admits ONLY complete corpus-derived compositions at
 *  the sentence color ending in learned terminal punctuation, never bare seed fragments; carries
 *  observed/predicted slot basis honestly; reports honest shortfall; and the versioned V2 sentence /
 *  fragment rubrics are distinct and cache-isolated. */
public final class SentenceGenerationTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-sentence-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"The red dogs run.\nThe blue cats sleep.\nThe green birds fly.\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);

                var g=new dumbmachine.production.GrammarStore(c);
                long adj=g.color("s-adj","adjective"),noun=g.color("s-noun","noun"),
                    verb=g.color("s-verb","verb"),sent=g.color("s-sentence","complete sentence");
                var f=new Fragments(c);
                var memberships=List.of(
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("red",true)),adj,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"),
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("blue",true)),adj,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"),
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("dogs",true)),noun,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"),
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("cats",true)),noun,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"),
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("run",true)),verb,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"),
                    new dumbmachine.production.GrammarStore.Membership(f.atom(new dumbmachine.corpus.Tokenizer.Token("sleep",true)),verb,dumbmachine.production.GrammarStore.State.VALID,dumbmachine.production.GrammarStore.Basis.OBSERVED,1,"fixture"));
                // Sentence production: "The " + adj + noun + verb + "." (learned terminal punctuation as literal material).
                var sentenceRule=CompositionRule.parse(7001,"sentence",CompositionRule.source("sentence",
                    List.of(new CompositionRule.Literal("The "),new CompositionRule.Slot(adj),new CompositionRule.Slot(noun),
                        new CompositionRule.Slot(verb),new CompositionRule.Literal(".")),sent));
                long version=g.fork(g.root(),"Sentence fixture",List.of(new dumbmachine.production.GrammarStore.Rule(sentenceRule.name(),sentenceRule.encode(),"fixture")),List.of(),memberships);
                var ps=new dumbmachine.population.PopulationStore(c);
                ps.setHead(ps.defaultLearner().id(),version);

                // ---- SentenceColor detection: terminal punctuation material, capitalization required ----
                var sg=new SentenceGenerator(c);
                var sc=sg.sentenceColor(version).orElseThrow(()->new AssertionError("no sentence color detected"));
                check(sc.color()==sent,"sentence color should be "+sent+" got "+sc.color());
                check(sc.terminalMaterials().stream().anyMatch(m->m.equals(".")),"terminal punctuation material '.' missing: "+sc.terminalMaterials());
                check(sc.capitalize(),"sentence grammar begins uppercase, capitalization should be required");
                check(sg.minSentenceTokens(version)>=4,"minTokens floor should be the smallest complete sentence length, got "+sg.minSentenceTokens(version));

                // ---- Sentence path: complete compositions only, no bare seeds, basis carried ----
                var result=sg.generate(new SentenceGenerator.Request(version,42,64,20,Duration.ofSeconds(30)));
                check(!result.outputs().isEmpty(),"sentence path produced nothing for a working fixture grammar");
                for(var o:result.outputs()){
                    check(o.surface().endsWith("."),"output lacks learned terminal punctuation: '"+o.surface()+"'");
                    check(o.surface().startsWith("The "),"output not capitalized as the grammar requires: '"+o.surface()+"'");
                    check(o.derivation()!=0,"bare seed fragment admitted as a sentence: '"+o.surface()+"'");
                }
                check(result.outputs().stream().allMatch(o->o.predictedSlots()>=0&&o.observedSlots()>=0),"basis counts must be non-negative");

                // ---- Honest shortfall when the grammar is too small ----
                var tiny=sg.generate(new SentenceGenerator.Request(version,42,64,500,Duration.ofSeconds(30)));
                check(tiny.outputs().size()<500,"fixture grammar cannot produce 500 distinct sentences");
                check(tiny.status().contains("HONEST SHORTFALL")||tiny.status().contains("none")||tiny.status().contains("No complete"),"honest shortfall disclosure missing: "+tiny.status());

                // ---- Versioned rubrics are distinct and cache-isolated ----
                check(Criteria.known(Criteria.V2_SENTENCE)&&Criteria.known(Criteria.V2_FRAGMENT),"V2 rubrics must be registered");
                check(!Criteria.V2_SENTENCE.equals(Criteria.V2_FRAGMENT),"sentence and fragment rubrics must be distinct identities");
                check(!Criteria.prompt(Criteria.V2_SENTENCE).equals(Criteria.prompt(Criteria.V2_FRAGMENT)),"sentence and fragment prompts must differ");
                check(Criteria.prompt(Criteria.V2_SENTENCE).toLowerCase().contains("complete"),"complete-sentence rubric must demand completeness");
                check(Criteria.prompt(Criteria.V2_SENTENCE).toLowerCase().contains("punctuation"),"complete-sentence rubric must demand orthography/punctuation");
                check(Criteria.prompt(Criteria.V2_FRAGMENT).toLowerCase().contains("not required"),"fragment rubric must NOT demand completeness (should state completeness is not required)");

                System.out.println("PASS: sentence-path admission (learned terminal punctuation, capitalization, no bare seeds), slot basis, honest shortfall, versioned isolated rubrics");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}