package dumbmachine.improvement;

import dumbmachine.evaluation.Benchmark;
import dumbmachine.oracle.Json;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Objects;

/** Score settled from durable laboratory results. Never consulted by Promotion. */
public final class AuthorGame {
    public static final int EXHAUSTION_PENALTY=-25;
    // Unlimited sessions can outgrow the existing 64k-character author context.
    // Leave space for the corpus, current grammar and experimental evidence.
    private static final int LEDGER_CHAR_LIMIT=24000;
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
    private record LedgerRow(String text,long points){}
    private static String signed(long points){return String.format(Locale.ROOT,"%+d",points);}
    private static void appendLedger(Connection c,long session,StringBuilder out)throws SQLException{
        var rows=new ArrayDeque<LedgerRow>();
        int chars=0;
        long turns=0,sessionPoints=0,omitted=0,omittedPoints=0;
        try(var p=Sql.prepare(c,"""
            SELECT cy.ordinal,cy.game_points,cy.outcome,a.input_tokens,a.output_tokens,s.author_tokens,
                   CASE WHEN a.id IS NULL THEN 0 ELSE COALESCE(a.cost_micros,s.author_reserve) END
                   + COALESCE((SELECT SUM(COALESCE(o.actual_micros,o.reserved_micros))
                       FROM oracle_attempts o WHERE o.experiment_id IN
                       (cy.active_experiment,b.experiment_id,t.experiment_id)),0),
                   cy.detail,a.error
            FROM improvement_cycles cy
            JOIN improvement_sessions s ON s.id=cy.session_id
            LEFT JOIN author_runs a ON a.id=cy.author_run
            LEFT JOIN benchmark_runs b ON b.id=cy.parent_benchmark
            LEFT JOIN benchmark_runs t ON t.id=cy.trial_benchmark
            WHERE cy.session_id=? AND cy.outcome IS NOT NULL
            ORDER BY cy.ordinal
            """,session);var r=p.executeQuery()){
            while(r.next()){
                long delta=r.getLong(2);
                String points=r.wasNull()?"unscored":signed(delta);
                String detail=Objects.toString(r.getString(8),"").replaceAll("\\s+"," ").strip();
                if(detail.length()>120)detail=detail.substring(0,117)+"...";
                String reason=exhausted(r.getString(9))?"token budget exhausted":detail;
                String line=r.getInt(1)+" | "+points+" | "+r.getString(3)+" | "+
                    Objects.toString(r.getObject(4),"?")+" | "+Objects.toString(r.getObject(5),"?")+"/"+r.getInt(6)+" | "+
                    String.format(Locale.ROOT,"$%.6f",r.getLong(7)/1e6)+" | "+Json.quote(reason)+"\n";
                rows.addLast(new LedgerRow(line,delta));chars+=line.length();turns++;sessionPoints+=delta;
                while(chars>LEDGER_CHAR_LIMIT){
                    var old=rows.removeFirst();chars-=old.text().length();omitted++;omittedPoints+=old.points();
                }
            }
        }
        out.append("SESSION TURN LEDGER (").append(turns).append(" completed; session score ")
            .append(signed(sessionPoints)).append(" points)\n");
        if(turns==0){out.append("No completed turns in this session.\n");return;}
        out.append("Turn | Points | Outcome | Author input tokens | Author completion tokens / limit | Total accounted turn cost | Finding\n");
        if(omitted>0)out.append(omitted).append(" earlier turns summarized to fit context (")
            .append(signed(omittedPoints)).append(" points); full history is retained by the laboratory.\n");
        for(var row:rows)out.append(row.text());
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
        appendLedger(c,session,out);
        return out.append("This round: aim to finish reasoning within about ").append(Math.max(1,maxTokens/3)).append(" tokens (one third of ").append(maxTokens).append("). Leave room for the complete JSON.\n\n").toString();
    }
}
