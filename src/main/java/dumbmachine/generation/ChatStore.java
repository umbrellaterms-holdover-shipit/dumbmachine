package dumbmachine.generation;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/** Gate F2 — durable conversations for the real Chat view. Persists every user contribution even when
 *  a reply is unavailable, fails or is cancelled, and accepted generated contributions separately with
 *  the exact context, pinned version, request id, seed/bounds, status, production and timing used at
 *  the time. Additive-only; the conversation and its messages round-trip after reopening. All writes
 *  are idempotent under the {@code UNIQUE(conversation_id, ord)} key so repeated sends never duplicate
 *  a turn. The transcript is reconstructed as the exact boundary-delimited material
 *  ({@code USER: …\nASSISTANT: …\n}) from stored contribution texts. */
public final class ChatStore {
    private ChatStore(){}

    public record Conversation(long id,Long learnerId,String label,boolean followLatest,Long pinnedVersion,String updatedAt){}
    public record Message(long id,long conversationId,String role,long ord,String text,String context,String status,
                          Long version,String requestId,Long production,Integer firings,Long elapsedMs,
                          boolean truncated,String diagnostic){}

    public static long createConversation(Connection c,Long learnerId,Long pinnedVersion,boolean followLatest)throws SQLException{
        return Sql.insert(c,"INSERT INTO conversations(learner_id,label,follow_latest,pinned_version) VALUES(?,?,?,?) RETURNING id",
            learnerId,"Conversation",followLatest?1:0,pinnedVersion);
    }

    public static List<Conversation> conversations(Connection c)throws SQLException{
        var out=new ArrayList<Conversation>();
        try(var p=Sql.prepare(c,"SELECT id,learner_id,label,follow_latest,pinned_version,updated_at FROM conversations ORDER BY id");
            var rows=p.executeQuery()){
            while(rows.next()){
                out.add(new Conversation(rows.getLong(1),rows.getLong(2)==0?null:rows.getLong(2),rows.getString(3),
                    rows.getInt(4)!=0,rows.getLong(5)==0?null:rows.getLong(5),rows.getString(6)));
            }
        }
        return out;
    }

    public static Conversation conversation(Connection c,long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT id,learner_id,label,follow_latest,pinned_version,updated_at FROM conversations WHERE id=?",id);
            var rows=p.executeQuery()){
            if(!rows.next())throw new IllegalArgumentException("No conversation "+id);
            return new Conversation(rows.getLong(1),rows.getLong(2)==0?null:rows.getLong(2),rows.getString(3),
                rows.getInt(4)!=0,rows.getLong(5)==0?null:rows.getLong(5),rows.getString(6));
        }
    }

    public static void setFollowLatest(Connection c,long id,Long learnerId,boolean follow,Long pinned)throws SQLException{
        Sql.update(c,"UPDATE conversations SET follow_latest=?,pinned_version=?,learner_id=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
            follow?1:0,pinned,learnerId,id);
    }

    public static void touch(Connection c,long id)throws SQLException{
        Sql.update(c,"UPDATE conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=?",id);
    }

    private static long nextOrd(Connection c,long convId)throws SQLException{
        return Sql.number(c,"SELECT COALESCE(MAX(ord),-1)+1 FROM chat_messages WHERE conversation_id=?",convId);
    }

    /** Persist a user contribution immediately (before any completion). Idempotent by request id (spec
     *  §7.1.4): a retried send carrying the same {@code requestId} returns the already-persisted USER
     *  message instead of duplicating a turn; a genuinely new message (or a caller that has no stable id)
     *  allocates the next ord. Returns the message id. */
    public static long appendUser(Connection c,long convId,String text,String requestId)throws SQLException{
        if(requestId!=null&&!requestId.isBlank()){
            long existing=Sql.number(c,"SELECT COALESCE((SELECT id FROM chat_messages WHERE conversation_id=? AND request_id=? AND role='USER' LIMIT 1),0)",convId,requestId);
            if(existing!=0)return existing;
        }
        long ord=nextOrd(c,convId);
        return Sql.insert(c,"INSERT INTO chat_messages(conversation_id,role,ord,text,status,request_id,truncated) VALUES(?,?,?,?,'PENDING',?,0) RETURNING id",
            convId,"USER",ord,text,requestId);
    }

    /** Persist the accepted generated contribution separately with full provenance. */
    public static long appendAssistant(Connection c,long convId,String text,String context,String status,Long version,
                                       String requestId,Long production,Integer firings,Long elapsedMs,
                                       boolean truncated,String diagnostic,long seed)throws SQLException{
        long ord=nextOrd(c,convId);
        long id=Sql.insert(c,"INSERT INTO chat_messages(conversation_id,role,ord,text,context,status,version,request_id,production,firings,elapsed_ms,truncated,diagnostic,seed) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id",
            convId,"ASSISTANT",ord,text,context,status,version,requestId,production,firings,elapsedMs,truncated?1:0,diagnostic,seed);
        touch(c,convId);
        return id;
    }

    /** Resolve a previously-persisted USER contribution to its final status when no reply is produced. */
    public static void resolveUser(Connection c,long messageId,String status,String diagnostic)throws SQLException{
        Sql.update(c,"UPDATE chat_messages SET status=?,diagnostic=?,truncated=0 WHERE id=?",status,diagnostic,messageId);
        long conv=Sql.number(c,"SELECT conversation_id FROM chat_messages WHERE id=?",messageId);
        touch(c,conv);
    }

    public static List<Message> messages(Connection c,long convId)throws SQLException{
        var out=new ArrayList<Message>();
        try(var p=Sql.prepare(c,"SELECT id,conversation_id,role,ord,text,context,status,version,request_id,production,firings,elapsed_ms,truncated,diagnostic FROM chat_messages WHERE conversation_id=? ORDER BY ord",convId);
            var rows=p.executeQuery()){
            while(rows.next()){
                out.add(new Message(rows.getLong(1),rows.getLong(2),rows.getString(3),rows.getLong(4),rows.getString(5),
                    rows.getString(6),rows.getString(7),
                    rows.getLong(8)==0?null:rows.getLong(8),rows.getString(9),
                    rows.getLong(10)==0?null:rows.getLong(10),
                    rows.getInt(11)==0?null:rows.getInt(11),rows.getLong(12)==0?null:rows.getLong(12),
                    rows.getInt(13)!=0,rows.getString(14)));
            }
        }
        return out;
    }

    /** Eligible live user contributions for online learning (spec §4/H): distinct, newest-first user texts
     *  from real Chat conversations, optionally restricted to an owning learner. **Every** contribution is an
     *  observation — supported, unknown (NONE), cancelled, failed or blocked — never a validated membership.
     *  The {@code status!='NONE'} filter is deliberately absent (spec §7.1): an unsupported input is exactly
     *  the evidence the learner needs. TEST/holdout material is never returned. Always returns at most
     *  {@code limit} distinct contributions. */
    public static List<String> liveContributions(Connection c,long learnerId,int limit)throws SQLException{
        var out=new ArrayList<String>();
        if(limit<=0)return out;
        var seen=new java.util.HashSet<String>();
        String sql=learnerId==0
            ?"SELECT cm.text FROM chat_messages cm WHERE cm.role='USER' ORDER BY cm.id DESC LIMIT ?"
            :"SELECT cm.text FROM chat_messages cm JOIN conversations cv ON cv.id=cm.conversation_id WHERE cm.role='USER' AND cv.learner_id=? ORDER BY cm.id DESC LIMIT ?";
        try(var p=learnerId==0?Sql.prepare(c,sql,limit):Sql.prepare(c,sql,learnerId,limit);var rows=p.executeQuery()){
            while(rows.next()){
                String text=rows.getString(1);
                if(text==null||text.isBlank()||text.length()>4096||!seen.add(text))continue;
                if(dumbmachine.evaluation.Benchmark.heldoutMaterial(c,text))continue;
                out.add(text);
                if(out.size()>=limit)break;
            }
        }
        return out;
    }

    private record LiveSource(long chatMessageId,long conversationId,String text){}

    /** The LIVE corpus source that materializes eligible live contributions for a learner, created
     *  idempotently (kind 'LIVE', TRAIN, digest stable per learner). */
    private static long liveSource(Connection c,long learnerId)throws SQLException{
        String digest="live-learner-"+learnerId;
        long id=Sql.number(c,"SELECT COALESCE((SELECT id FROM corpus_sources WHERE digest=?),0)",digest);
        if(id!=0)return id;
        return Sql.insert(c,"INSERT INTO corpus_sources(name,digest,split,kind) VALUES(?,?,?,?) RETURNING id",
            "Live Chat (learner "+learnerId+")",digest,"TRAIN","LIVE");
    }

    /** Materialize eligible live user contributions as exact, referenceable TRAIN conversation messages
     *  (spec §4/H, §7.1). Each eligible contribution becomes an {@code archive_messages} row whose
     *  {@code text} is the EXACT stored contribution (Unicode/whitespace/case/boundaries preserved, never
     *  normalized), under a learner-scoped LIVE corpus source, with a provenance occurrence recording the
     *  source chat message and conversation ids. A proposal may reference it as an immutable
     *  {@code {"message": <archiveMessageId>}} span. Idempotent by chat message id (a contribution already
     *  materialized is never duplicated, even across restart). TEST/holdout material is never acquired.
     *  Returns the archive message ids, ordered by chat message id. Materializing observed text is NOT
     *  validation: the oracle decides membership on an experiment, never automatically. */
    public static List<Long> materializeLiveAsMessages(Connection c,long learnerId,int limit)throws SQLException{
        var out=new ArrayList<Long>();
        if(learnerId<=0||limit<=0)return out;
        long source=liveSource(c,learnerId);
        // eligible contributions: ALL statuses (incl NONE), newest-first, learner-scoped, heldout excluded
        var eligible=new ArrayList<LiveSource>();
        try(var p=Sql.prepare(c,"SELECT cm.id,cv.id,cm.text FROM chat_messages cm JOIN conversations cv ON cv.id=cm.conversation_id WHERE cm.role='USER' AND cv.learner_id=? ORDER BY cm.id DESC LIMIT ?",learnerId,Math.max(64,limit*4));var r=p.executeQuery()){
            while(r.next()){
                String text=r.getString(3);
                if(text==null||text.isBlank()||text.length()>4096)continue;
                if(dumbmachine.evaluation.Benchmark.heldoutMaterial(c,text))continue;
                eligible.add(new LiveSource(r.getLong(1),r.getLong(2),text));
            }
        }
        java.util.Collections.reverse(eligible); // oldest-first for stable ordinals
        for(var s:eligible){
            if(out.size()>=limit)break;
            // already materialized? provenance occurrence keyed by the source chat message id.
            if(Sql.number(c,"SELECT COUNT(*) FROM archive_message_occurrences WHERE source_id=? AND external_message_key=?",source,Long.toString(s.chatMessageId()))!=0)continue;
            String digest=sha(s.text());
            long message=Sql.number(c,"SELECT COALESCE((SELECT id FROM archive_messages WHERE role='user' AND digest=?),0)",digest);
            if(message==0)
                message=Sql.insert(c,"INSERT INTO archive_messages(role,digest,split,text) VALUES('user',?,?,?) RETURNING id",digest,"TRAIN",s.text());
            long ordinal=Sql.number(c,"SELECT COALESCE(MAX(ordinal),0)+1 FROM archive_message_occurrences WHERE source_id=?",source);
            Sql.update(c,"INSERT INTO archive_message_occurrences(source_id,ordinal,message_id,entry_name,conversation_key,external_message_key) VALUES(?,?,?,?,?,?)",
                source,ordinal,message,"live",Long.toString(s.conversationId()),Long.toString(s.chatMessageId()));
            if(!out.contains(message))out.add(message);
        }
        return out;
    }

    /** The archive message ids currently materialized into the learner's LIVE source (for AuthorContext to
     *  present as referenceable spans). */
    public static List<Long> liveMessageIds(Connection c,long learnerId)throws SQLException{
        var out=new ArrayList<Long>();
        if(learnerId<=0)return out;
        try(var p=Sql.prepare(c,"SELECT ao.message_id FROM archive_message_occurrences ao JOIN corpus_sources cs ON cs.id=ao.source_id WHERE cs.kind='LIVE' AND cs.split='TRAIN' AND cs.name=? ORDER BY ao.message_id", "Live Chat (learner "+learnerId+")");var r=p.executeQuery()){
            while(r.next())out.add(r.getLong(1));
        }
        return out;
    }

    private static String sha(String text){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }

    /** Reconstruct the exact boundary-delimited transcript material from stored contribution texts. */
    /** User-authorized feedback capture (spec §7.1.4): an OPTIONAL explicit user judgment on a specific
     *  assistant contribution, stored durably and separately from observed user text and machine output.
     *  {@code vote} is one of GOOD/BAD/CORRECTION; {@code learnerId} (may be 0) ties the judgment to the
     *  learner whose evidence cycles may consume it. Idempotent per assistant message: re-recording
     *  replaces the prior judgment rather than appending a duplicate. */
    public static void recordFeedback(Connection c,long chatMessageId,long learnerId,String vote,String note)throws SQLException{
        if(chatMessageId<=0)throw new IllegalArgumentException("Feedback requires an assistant message id");
        if(vote==null||!(vote.equals("GOOD")||vote.equals("BAD")||vote.equals("CORRECTION")))
            throw new IllegalArgumentException("Feedback vote must be GOOD, BAD or CORRECTION");
        String role=Sql.string(c,"SELECT role FROM chat_messages WHERE id=?",chatMessageId);
        if(!role.equals("ASSISTANT"))throw new IllegalArgumentException("Feedback applies to an assistant contribution only");
        Sql.transaction(c,()->{
            Sql.update(c,"DELETE FROM chat_feedback WHERE chat_message_id=?",chatMessageId);
            Sql.insert(c,"INSERT INTO chat_feedback(chat_message_id,learner_id,vote,note) VALUES(?,?,?,?) RETURNING id",
                chatMessageId,learnerId==0?null:learnerId,vote,note);
            return null;
        });
    }

    /** Durable user judgments for a learner, newest first, bounded — available as external evidence that
     *  online learning can consume (spec §7.1.4). Returns [assistant text, vote, note] rows. */
    public static List<String[]> feedbackEvidence(Connection c,long learnerId,int limit)throws SQLException{
        var out=new ArrayList<String[]>();
        if(limit<=0)return out;
        String sql=learnerId==0
            ?"SELECT cm.text,f.vote,f.note FROM chat_feedback f JOIN chat_messages cm ON cm.id=f.chat_message_id ORDER BY f.id DESC LIMIT ?"
            :"SELECT cm.text,f.vote,f.note FROM chat_feedback f JOIN chat_messages cm ON cm.id=f.chat_message_id WHERE f.learner_id=? ORDER BY f.id DESC LIMIT ?";
        try(var p=learnerId==0?Sql.prepare(c,sql,limit):Sql.prepare(c,sql,learnerId,limit);var rows=p.executeQuery()){
            while(rows.next())out.add(new String[]{rows.getString(1),rows.getString(2),rows.getString(3)});
        }
        return out;
    }

    public static String transcriptMaterial(Connection c,long convId)throws SQLException{
        var sb=new StringBuilder();
        for(var m:messages(c,convId)){
            if(m.role().equals("USER"))sb.append("USER: ").append(m.text()).append('\n');
            else sb.append("ASSISTANT: ").append(m.text()).append('\n');
        }
        return sb.toString();
    }

    /** Build the completion prefix for a new user text from a bounded suffix of PRIOR complete turns,
     *  always ending after an ASSISTANT boundary so the missing reply is the only gap. The just-typed
     *  current message is never included (it is passed as {@code text}); the newest user contribution is
     *  always present and the context stays within the completion prefix cap for long conversations. */
    public static String suffixPrefix(Connection c,long convId,String text,int maxTurns)throws SQLException{
        var messages=messages(c,convId);
        var sb=new StringBuilder();
        int turns=0;
        for(int i=messages.size()-1;i>=0;i--){
            // stop once we hold maxTurns complete turns (a complete turn ends after an ASSISTANT and
            // starts with its USER); never leave a dangling ASSISTANT without its preceding USER.
            boolean completeBoundary=turns>=maxTurns&&sb.toString().startsWith("USER: ");
            if(completeBoundary)break;
            var m=messages.get(i);
            sb.insert(0,m.role().equals("USER")?("USER: "+m.text()+"\n"):("ASSISTANT: "+m.text()+"\n"));
            if(m.role().equals("ASSISTANT"))turns++;
        }
        if(sb.length()>3500){
            String s=sb.toString();
            int cut=Math.max(0,s.lastIndexOf("\nASSISTANT: ",Math.max(0,s.length()-1000)));
            if(cut>0)s=s.substring(cut+1);
            sb.setLength(0);sb.append(s);
        }
        return sb.append("USER: ").append(text).toString();
    }
}