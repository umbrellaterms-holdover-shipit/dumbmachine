package dumbmachine.improvement;

import dumbmachine.evaluation.Benchmark;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.Locale;

/** Score settled from durable laboratory results. Never consulted by Promotion. */
public final class AuthorGame {
    public static final int EXHAUSTION_PENALTY=-25;
    private static final String HISTORY="WITH RECURSIVE lineage(id) AS (SELECT ? UNION SELECT s.previous_session_id FROM improvement_sessions s JOIN lineage l ON s.id=l.id WHERE s.previous_session_id IS NOT NULL) ";
    private AuthorGame(){}

    public static boolean exhausted(String error){
        // The provider returned a terminal response with finish_reason=length.
        // This exact diagnostic is already durable in older author runs.
        return "Author reply finish=length".equals(error);
    }
    public static int points(Connection c,Improvement.Cycle cycle,Promotion.Decision decision)throws SQLException{
        if(cycle.author()!=null&&exhausted(Sql.string(c,"SELECT error FROM author_runs WHERE id=?",cycle.author())))
            return EXHAUSTION_PENALTY;
        if(cycle.base()==null||cycle.trial()==null)return 0;
        var bench=new Benchmark(c);
        var parent=bench.read(cycle.base());var trial=bench.read(cycle.trial());
        int points=parent.unknown()==0&&trial.unknown()==0?5:0;
        // Only fresh definitive observations actually acquired by this cycle count.
        long fresh=Sql.number(c,"SELECT COUNT(DISTINCT a.query_id) FROM oracle_attempts a JOIN observations o ON o.query_id=a.query_id WHERE a.state='COMPLETE' AND o.judgment IN ('VALID','INVALID') AND a.experiment_id IN (?,?,?)",cycle.active(),parent.experiment(),trial.experiment());
        points+=Math.min(10,fresh);
        if(decision.outcome().equals("PROMOTED")){
            Double before=parent.efficiency(),after=trial.efficiency();
            if(after!=null&&after>0){
                if(before==null||before<=0)points+=100;
                else if(after>before)points+=(int)Math.min(1000,Math.round(100*Math.log(after/before)/Math.log(2)));
            }
        }
        return points;
    }
    public static long total(Connection c,long session)throws SQLException{
        return Sql.number(c,HISTORY+"SELECT COALESCE(SUM(cy.game_points),0) FROM improvement_cycles cy JOIN lineage l ON l.id=cy.session_id",session);
    }
    /** Included in the existing author request, even when a new quick session follows the last. */
    public static String feedback(Connection c,long session,int maxTokens,long accounted)throws SQLException{
        var out=new StringBuilder("RESEARCH GAME\n");
        out.append("Score: ").append(total(c,session)).append(" points. Current session accounted spend: $")
            .append(String.format(Locale.ROOT,"%.6f",accounted/1e6)).append(".\n");
        try(var p=Sql.prepare(c,HISTORY+"SELECT cy.game_points,cy.outcome,a.error,a.output_tokens,s.author_tokens FROM improvement_cycles cy JOIN lineage l ON l.id=cy.session_id JOIN improvement_sessions s ON s.id=cy.session_id LEFT JOIN author_runs a ON a.id=cy.author_run WHERE cy.outcome IS NOT NULL AND cy.game_points IS NOT NULL ORDER BY cy.id DESC LIMIT 1",session);var r=p.executeQuery()){
            if(r.next()){
                out.append("Previous scored round: ").append(String.format(Locale.ROOT,"%+d",r.getInt(1))).append(" points. ");
                if(exhausted(r.getString(3))){
                    out.append("PENALTY: your previous response exhausted its token budget (");
                    out.append(r.getObject(4)==null?"usage unavailable":r.getInt(4)+" completion tokens").append(" / ").append(r.getInt(5)).append(" allowed). No experiment could run. The charge is recorded. Choose a smaller hypothesis and finish your JSON promptly.\n");
                }else out.append("Outcome: ").append(r.getString(2)).append(".\n");
            }
        }
        return out.append("This round: aim to finish reasoning within about ").append(Math.max(1,maxTokens/3)).append(" tokens (one third of ").append(maxTokens).append("). Leave room for the complete JSON.\n\n").toString();
    }
}
