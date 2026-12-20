package dumbmachine.author;

import dumbmachine.clips.CompositionRule;
import dumbmachine.constraints.RuleTaskService;
import dumbmachine.learning.LearningCoordinator;
import dumbmachine.settings.ModelSettings;
import java.sql.Connection;

/** Production theory-author hook for the {@link LearningCoordinator}: calls the configured provider
 *  with the machine-defined brief (target color + evidence + capability surface only) and parses the
 *  returned canonical CLASSIFY rule. The theory author writes production rule code only — the response
 *  is recorded durably against the task's author run (budgeted, ledgered) before any parsing, so
 *  malformed or off-target rules fail honestly at scoring/promotion and never mutate a head. */
public final class CoordinatorAuthor implements LearningCoordinator.Author {
    private final Connection c;
    public CoordinatorAuthor(Connection c){this.c=c;}

    @Override
    public CompositionRule call(RuleTaskService.Brief brief)throws Exception{
        var s=ModelSettings.current();
        var author=new OpenRouterAuthor(s.authorModel(),ModelSettings.credential(),
            s.authorTokens(),s.authorEffort(),s.authorTimeoutSeconds());
        // Per-attempt budget enforcement: the first HTTP attempt rides this author call's existing
        // session reservation (held by the coordinator); every connect retry acquires an additional
        // durable slot from the SAME budget row — refused fail-closed when exhausted.
        author.setAttemptGate(new dumbmachine.learning.SessionBudget(c)::tryAcquireAttempt);
        var reply=author.propose(brief.render());
        // Record the provider response durably (the attempt identity was allocated at open time).
        new AuthorStore(c).complete(brief.authorRunId(),reply.content(),reply.input(),reply.output(),
            reply.cost(),reply.requestId());
        String content=reply.content().strip();
        int sep=content.indexOf("::");
        if(sep<0)throw new IllegalArgumentException("Author reply is not a canonical production rule");
        String name=content.substring(0,sep).strip();
        return CompositionRule.parse(brief.testId(),name,content);
    }
}