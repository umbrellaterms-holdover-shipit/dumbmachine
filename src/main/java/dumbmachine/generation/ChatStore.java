package dumbmachine.generation;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.fragments.Fragments;
import dumbmachine.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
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

    /** Persist a user contribution immediately (before any completion). Idempotent by ord. Returns the message id. */
    public static long appendUser(Connection c,long convId,String text,String requestId)throws SQLException{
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
     *  from real Chat conversations, optionally restricted to a owning learner. Unknown/partial recognition
     *  hypotheses (cancelled/failed/NONE replies) are included exactly like supported ones — their text is
     *  the observed evidence the learner may investigate on a later bounded cycle. TEST/holdout material is
     *  never returned. Always returns at most {@code limit} contributions. */
    public static List<String> liveContributions(Connection c,long learnerId,int limit)throws SQLException{
        var out=new ArrayList<String>();
        if(limit<=0)return out;
        var seen=new java.util.HashSet<String>();
        String sql=learnerId==0
            ?"SELECT cm.text FROM chat_messages cm WHERE cm.role='USER' AND cm.status!='NONE' ORDER BY cm.id DESC LIMIT ?"
            :"SELECT cm.text FROM chat_messages cm JOIN conversations cv ON cv.id=cm.conversation_id WHERE cm.role='USER' AND cm.status!='NONE' AND cv.learner_id=? ORDER BY cm.id DESC LIMIT ?";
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

    /** Materialize eligible live user contributions as TRAIN corpus sentences (spec §4/H) so the author can
     *  reference their exact spans and propose productions/memberships over them, and so the learner can
     *  acquire a judgment about them on a later bounded cycle. Idempotent by surface; a contribution already
     *  present as a TRAIN sentence is reused, and a surface that exists under TEST is never re-purposed into
     *  TRAIN. Returns the sentence ids (deduplicated, bounded by {@code limit}). Materializing observed text
     *  is NOT validation: the oracle decides membership on an experiment, never automatically. */
    public static List<Long> materializeLiveAsTrain(Connection c,long learnerId,int limit)throws SQLException{
        var out=new ArrayList<Long>();
        var fragments=new Fragments(c);
        for(String text:liveContributions(c,learnerId,limit)){
            String surface=Tokenizer.normalize(text);
            if(surface.isEmpty()||surface.length()>4096)continue;
            long existing=Sql.number(c,"SELECT COALESCE((SELECT id FROM sentences WHERE surface=?),0)",surface);
            if(existing!=0){
                if(Sql.string(c,"SELECT split FROM sentences WHERE id=?",existing).equals("TRAIN")&&!out.contains(existing))out.add(existing);
                continue;
            }
            long id=Sql.insert(c,"INSERT INTO sentences(surface,split) VALUES(?,?) RETURNING id",surface,"TRAIN");
            int i=0;
            for(var token:Tokenizer.tokenize(surface)){
                long atom=fragments.atomInTransaction(token);
                long tid=Sql.number(c,"SELECT token_id FROM fragments WHERE id=?",atom);
                Sql.update(c,"INSERT INTO sentence_tokens VALUES(?,?,?)",id,i++,tid);
            }
            out.add(id);
        }
        return out;
    }

    /** Reconstruct the exact boundary-delimited transcript material from stored contribution texts. */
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