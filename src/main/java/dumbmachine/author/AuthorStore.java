package dumbmachine.author;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.SourceFiles;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import java.sql.*;
import java.util.*;
import java.util.regex.*;

public final class AuthorStore {
    private final Connection c;
    public AuthorStore(Connection c){this.c=c;}
    public record Run(long id,long parent,String model,String state,String prompt,String response,Long trial,String error,Long cost){}
    public long begin(long parent,String model,String prompt)throws SQLException{
        if(model.isBlank()||prompt.length()>64000||Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",parent)!=1)throw new IllegalArgumentException("Invalid author request");
        return Sql.insert(c,"INSERT INTO author_runs(parent_version,model,state,prompt) VALUES(?,?,'IN_FLIGHT',?) RETURNING id",parent,model,prompt);
    }
    /** Persist the prompt after the durable attempt identity was allocated (namespace exp-r<id>- is unique). */
    public void setPrompt(long id,String prompt)throws SQLException{
        if(prompt==null||prompt.length()>64000)throw new IllegalArgumentException("Oversized prompt");
        if(Sql.update(c,"UPDATE author_runs SET prompt=? WHERE id=? AND state='IN_FLIGHT'",prompt,id)!=1)throw new SQLException("Run is not in flight");
    }
    public void complete(long id,String response,Integer input,Integer output,Long cost,String request)throws SQLException{
        if(response==null||response.length()>64000)throw new IllegalArgumentException("Oversized or missing response");
        if(Sql.update(c,"UPDATE author_runs SET state='READY',response=?,input_tokens=?,output_tokens=?,cost_micros=?,request_id=? WHERE id=? AND state='IN_FLIGHT'",response,input,output,cost,request,id)!=1)throw new SQLException("Run is not in flight");
    }
    public void fail(long id,String error)throws SQLException{
        Sql.update(c,"UPDATE author_runs SET state='FAILED',error=? WHERE id=? AND state='IN_FLIGHT'",error,id);
    }
    public void fail(long id,Exception failure)throws SQLException{
        String reason=dumbmachine.oracle.ProviderDiagnostics.describe(failure);
        if(failure instanceof dumbmachine.oracle.ProviderDiagnostics.Failure f){
            var usage=f.usage();
            Sql.update(c,"UPDATE author_runs SET state='FAILED',error=?,input_tokens=?,output_tokens=?,cost_micros=?,request_id=? WHERE id=? AND state='IN_FLIGHT'",reason,usage.input(),usage.output(),usage.cost(),usage.requestId(),id);
        }else fail(id,reason);
    }
    public void reject(long id)throws SQLException{
        if(Sql.update(c,"UPDATE author_runs SET state='REJECTED' WHERE id=? AND state IN ('READY','STAGED')",id)!=1)throw new SQLException("Run cannot be rejected");
    }
    public Run get(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,parent_version,model,state,prompt,response,trial_version,error,cost_micros FROM author_runs WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown author run");
            return new Run(r.getLong(1),r.getLong(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getObject(7)==null?null:r.getLong(7),r.getString(8),r.getObject(9)==null?null:r.getLong(9));
        }
    }
    public long stage(long id)throws SQLException{
        return Sql.transaction(c,()->{
            // Serialize stage/reject before reading the proposal.
            if(Sql.update(c,"UPDATE author_runs SET state='READY' WHERE id=? AND state='READY'",id)!=1)throw new SQLException("Run is not ready");
            var run=get(id);var p=Proposal.parse(run.response());
            var grammar=new GrammarStore(c);var fragments=new Fragments(c);
            var colors=new HashMap<String,Long>();var spans=new HashMap<String,Long>();
            for(var color:p.colors())colors.put(color.alias(),grammar.colorInTransaction(color.name(),color.description()));
            var sourceFiles=new SourceFiles(c);
            for(var span:p.spans()){
                long fragment;
                if(span.isSentence()){
                    List<Long> children=new ArrayList<>();
                    try(var q=Sql.prepare(c,"SELECT f.id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id JOIN fragments f ON f.token_id=st.token_id WHERE s.id=? AND s.split='TRAIN' AND st.position>=? AND st.position<? ORDER BY st.position",span.sentence(),span.start()-1,span.start()-1+span.length());var r=q.executeQuery()){
                        while(r.next())children.add(r.getLong(1));
                    }
                    if(children.size()!=span.length())throw new IllegalArgumentException("Unknown or out-of-range training span "+span.alias());
                    fragment=children.size()==1?children.get(0):fragments.composeInTransaction(children);
                }else if(span.isFile()){
                    // Exact source span: byte offsets into the stored file bytes; the decoded slice is
                    // the exact material. Registered in source_spans for provenance and reuse.
                    if(Sql.number(c,"SELECT COUNT(*) FROM source_files sf JOIN corpus_sources cs ON cs.id=sf.source_id WHERE sf.id=? AND cs.split='TRAIN'",span.file())!=1)
                        throw new IllegalArgumentException("Unknown training source file "+span.alias());
                    // Same decoding path as SourceFiles.registerSpanInTransaction, so the registered
                    // surface and the literal material are the exact canonical slice text.
                    String surface=new SourceFiles(c).sliceText(span.file(),span.startOffset(),span.endOffset());
                    if(surface.isEmpty())throw new IllegalArgumentException("Empty source span "+span.alias());
                    if(surface.length()>4096)throw new IllegalArgumentException("Source span too large for a fragment "+span.alias());
                    sourceFiles.registerSpanInTransaction(span.file(),span.startOffset(),span.endOffset(),surface);
                    fragment=fragments.literalInTransaction(surface);
                }else{
                    // Conversation contribution: the exact stored message text (role delimiters are
                    // authored separately as literal boundary material, never stored in the text).
                    String text=Sql.stringOrNull(c,"SELECT text FROM archive_messages WHERE id=? AND split='TRAIN'",span.message());
                    if(text==null)throw new IllegalArgumentException("Unknown training message span "+span.alias());
                    if(text.isEmpty())throw new IllegalArgumentException("Empty message span "+span.alias());
                    if(text.length()>4096)throw new IllegalArgumentException("Conversation span too large for a fragment "+span.alias());
                    fragment=fragments.literalInTransaction(text);
                }
                spans.put(span.alias(),fragment);
            }
            var changes=new ArrayList<GrammarStore.Membership>();
            for(var m:p.memberships()){
                long fragment=resolve(m.fragment(),spans),color=resolve(m.color(),colors);
                // Numeric fragment IDs may only refer to known parent members or explicitly selected TRAIN spans.
                if(!spans.containsValue(fragment)&&Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=?",run.parent(),fragment)==0)throw new IllegalArgumentException("Fragment is not in parent or selected training span");
                requireColor(color);
                changes.add(new GrammarStore.Membership(fragment,color,GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"author run "+id+" (untested conjecture)"));
            }
            var retractions=new ArrayList<GrammarStore.MembershipKey>();
            for(var pair:p.retract()){
                if(Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=? AND fragment_id=? AND color_id=?",run.parent(),pair.fragment(),pair.color())!=1)
                    throw new IllegalArgumentException("Cannot retract a membership outside the parent: "+pair);
                retractions.add(new GrammarStore.MembershipKey(pair.fragment(),pair.color()));
            }
            var rules=new ArrayList<GrammarStore.Rule>();var names=new HashSet<String>();var removed=new HashSet<>(p.remove());
            try(var q=Sql.prepare(c,"SELECT p.id,p.name,p.clips_text FROM productions p JOIN version_productions v ON v.production_id=p.id WHERE v.version_id=?",run.parent());var r=q.executeQuery()){
                while(r.next()){
                    long rid=r.getLong(1);
                    if(removed.remove(rid))continue;
                    try{
                        validateRule(false,rid,r.getString(2),r.getString(3));
                    }catch(IllegalArgumentException retired){
                        // Typed-era productions are retired with the rejected typed engine. A trial
                        // inheriting any is not executable, so authoring on such a parent requires an
                        // explicit conversion: remove the typed rule ids in this proposal.
                        throw new IllegalArgumentException("Parent version contains the retired typed-era production '"
                            +r.getString(2)+"'; add its id to \"remove\" to convert the version explicitly before authoring on it",retired);
                    }
                    if(!names.add(r.getString(2)))throw new IllegalArgumentException("Duplicate parent rule");
                }
            }
            if(!removed.isEmpty())throw new IllegalArgumentException("Cannot remove rule outside parent");
            for(var rule:p.rules()){
                if(!names.add(rule.name()))throw new IllegalArgumentException("Rule name already present: "+rule.name());
                String clips=resolveAliases(rule.clips(),colors);
                rules.add(new GrammarStore.Rule(rule.name(),validateRule(true,1,rule.name(),clips),"author run "+id));
            }
            if(names.size()>128)throw new IllegalArgumentException("Trial exceeds rule limit");
            long trial=grammar.forkInTransaction(run.parent(),"Author trial "+id,rules,p.remove(),changes,retractions);
            Sql.update(c,"UPDATE author_runs SET state='STAGED',trial_version=? WHERE id=?",trial,id);
            dumbmachine.telemetry.SessionTelemetry.event("author.staged",Map.of("run",id,"parent",run.parent(),"trial",trial,"colors",p.colors().size(),"spans",p.spans().size(),"memberships",changes.size(),"newRules",rules.size(),"removedRules",p.remove(),"retractedMemberships",p.retract().size()));
            return trial;
        });
    }
    /** A rule is the validated canonical production form (CompositionRule): an ordered sequence of
     *  colored slots and fixed literal material with an output color; the original binary
     *  combination is its exact special case. Typed-era productions are retired; new rules may not
     *  use the typed `item` form. Returns canonical serialized text; checks colors when new. */
    private String validateRule(boolean checkColors,long id,String name,String clips)throws SQLException{
        var parsed=dumbmachine.clips.CompositionRule.parse(id,name,clips);
        if(checkColors){for(long color:parsed.colors())requireColor(color);}
        return parsed.encode();
    }
    private void requireColor(long id)throws SQLException{
        if(Sql.number(c,"SELECT COUNT(*) FROM colors WHERE id=?",id)!=1)throw new IllegalArgumentException("Unknown color "+id);
    }
    private static long resolve(String ref,Map<String,Long> aliases){
        if(ref.matches("[1-9][0-9]*"))return Long.parseLong(ref);
        Long id=aliases.get(ref);if(id==null)throw new IllegalArgumentException("Unknown alias "+ref);return id;
    }
    private static String resolveAliases(String clips,Map<String,Long> colors){
        var matcher=Pattern.compile("@([A-Za-z][A-Za-z0-9_-]{0,47})").matcher(clips);
        var out=new StringBuffer();
        while(matcher.find())matcher.appendReplacement(out,Long.toString(resolve(matcher.group(1),colors)));
        matcher.appendTail(out);return out.toString();
    }
}
