package dumbmachine;

import dumbmachine.persistence.*;
import dumbmachine.generation.*;
import dumbmachine.clips.CompositionRule;
import java.time.Duration;
import java.util.*;

public final class GenerationTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            var demo=DemoGrammar.install(c);
            var g=new Generator(c);
            var req=new Generator.Request(demo.version(),42,64,3,3,3,500,100,demo.sentenceColor(),List.of(),Map.of(),Duration.ofSeconds(30));
            var result=g.generate(req);
            check(result.outputs().size()==8,"Expected eight distinct sentences, got "+result.outputs());
            check(result.outputs().stream().allMatch(x->x.derivation()!=null&&x.tokens().size()==3),"Derivation missing");
            check(Sql.number(c,"SELECT COUNT(*) FROM derivation_children")>=24,"Lineage missing");
            // P1: intermediate-fragment productivity is tracked separately from completed surfaces.
            check(result.intermediateFragments()>0,"No intermediate composed fragments recorded");
            check(result.reusedIntermediates()>0,"Verb-object-style reusable intermediate structures not measured: "+result.reusedIntermediates());
            var directed=g.generate(new Generator.Request(demo.version(),42,64,3,3,3,500,100,demo.sentenceColor(),List.of("dogs","run"),Map.of(1,"red"),Duration.ofSeconds(30)));
            check(directed.outputs().size()==1&&directed.outputs().get(0).surface().equals("red dogs run"),"Directed constraints");
            check(g.generate(new Generator.Request(demo.version(),42,64,3,3,3,500,100,demo.sentenceColor(),List.of("dogs","dogs"),Map.of(),Duration.ofSeconds(30))).outputs().isEmpty(),"Repeated required word incorrectly satisfied");
            check(g.generate(req).outputs().stream().map(Generator.Output::surface).toList().equals(result.outputs().stream().map(Generator.Output::surface).toList()),"Seed repeatability");
            try{CompositionRule.parse(1,"bad","(defrule bad => (system \"dir\"))");throw new AssertionError("Unsafe rule accepted");}catch(IllegalArgumentException expected){}
        }
        System.out.println("PASS: real CLIPS composition, directed constraints, derivations and rule restriction");
    }
}
