package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Trusted native integration fixture, executed only in a disposable process. Runs the classic
 *  binary composition AND the extended classification case (plan Section 3.2, checklist item 4):
 *  a CLASSIFY rule with a {@code suffix} predicate plus a {@code has-color} dependency on an
 *  already-derived color, and a COMPOSE rule consuming the derived color — through the real
 *  quarantined worker protocol. */
public final class SmokeWorker {
    public static void main(String[] args) throws Exception {
        Environment clips = new Environment();
        // This JVM owns exactly one native environment. OS process teardown reclaims it.
        // CLIPSJNI destroy() can throw while deleting its internal BaseRouter.
        // Do not let teardown obscure a rule or assertion failure.
        {
            clips.build("(deftemplate fragment (slot id) (slot color))");
            clips.build("(deftemplate candidate (slot left) (slot right) (slot color))");
            clips.build("""
                (defrule combine-smoke
                    (fragment (id ?a) (color yellow))
                    (fragment (id ?b) (color blue))
                    =>
                    (assert (candidate (left ?a) (right ?b) (color green))))
                """);
            clips.reset();
            clips.assertString("(fragment (id f1) (color yellow))");
            clips.assertString("(fragment (id f2) (color blue))");
            long fired = clips.run(10);
            String result = clips.eval("(any-factp ((?c candidate)) (and (eq ?c:left f1) (eq ?c:right f2) (eq ?c:color green)))").toString();
            if (fired != 1 || !"TRUE".equals(result)) {
                throw new IllegalStateException("Expected one green composition; fired=" + fired + ", result=" + result);
            }
        }
        {
            // Colors: 1=verb, 2=action, 3=sentence. "jumping" ends in "ing" => verb;
            // verb-derived fragments are actions; an action + "!" composes to a sentence.
            CompositionRule verb=CompositionRule.parse(1,"suffix-ing",
                CompositionRule.classifySource("suffix-ing",new CompositionRule.Suffix("ing"),1));
            CompositionRule action=CompositionRule.parse(2,"action-verb",
                CompositionRule.classifySource("action-verb",new CompositionRule.HasColor(1),2));
            CompositionRule exclaim=CompositionRule.parse(3,"exclaim",
                CompositionRule.source("exclaim",List.of(new CompositionRule.Slot(2),new CompositionRule.Literal("!")),3));
            var cr=CompositionRunner.classify(List.of(verb,action,exclaim),List.of(),
                Map.of(10L,"jumping"),50,Duration.ofSeconds(10));
            boolean verbDerived=cr.derived().stream().anyMatch(d->d.handle()==10&&d.color()==1&&d.basis()==CompositionRunner.Basis.RULE);
            boolean actionDerived=cr.derived().stream().anyMatch(d->d.handle()==10&&d.color()==2&&d.basis()==CompositionRunner.Basis.RULE);
            boolean composed=cr.round().candidates().stream().anyMatch(c->c.color()==3&&c.slots().equals(List.of(10L)));
            if(!verbDerived||!actionDerived||!composed){
                throw new IllegalStateException("Classification smoke failed: derived="+cr.derived()+", candidates="+cr.round().candidates());
            }
        }
        System.out.println("CLIPS_SMOKE_OK");
    }
}
