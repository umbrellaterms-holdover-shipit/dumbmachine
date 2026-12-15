package dumbmachine.clips;

import net.sf.clipsrules.jni.Environment;

/** Trusted native integration fixture, executed only in a disposable process. */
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
        System.out.println("CLIPS_SMOKE_OK");
    }
}
