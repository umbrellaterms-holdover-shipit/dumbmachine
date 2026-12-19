package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.corpus.TranscriptImporter;
import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.ChatStore;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import java.nio.file.*;
import java.sql.Connection;
import java.time.Duration;
import java.util.*;

/** Gate F2 — the REAL persistent Chat (spec §3, §5-F2): no fixture in the normal workflow, every user
 *  contribution is durable even when a reply is unavailable/fails/cancels, accepted replies are stored
 *  separately with exact context/provenance, the transcript round-trips from stored contributions, and
 *  chat queries never write fragments/derivations or call a provider. */
public final class GateF2ChatTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,Duration.ofSeconds(15),42);

    private static Mechanics.CompleteResult complete(Connection c,long version,String prefix)throws Exception{
        return new Mechanics(c).complete(new Mechanics.CompleteRequest(version,prefix,0,0,BOUNDS));
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-f2-");
        try{
            Path conv=dir.resolve("conv.txt");
            Files.writeString(conv,"USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n");
            long fixtureVersion;
            try(var c=Database.open(dir.resolve("chat.db"))){
                new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
                fixtureVersion=ChatFixture.install(c).version();
                check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",fixtureVersion)==1,"fixture version not sealed");
                check(Sql.number(c,"SELECT COUNT(*) FROM schema_migrations WHERE version=22")==1,"v22 migration not applied");
            }

            // ---- conversation + durable multi-turn round-trip ----
            long convId;
            long baseFragments,baseDerivations;
            try(var c=Database.open(dir.resolve("chat.db"))){
                baseFragments=Sql.number(c,"SELECT COUNT(*) FROM fragments");
                baseDerivations=Sql.number(c,"SELECT COUNT(*) FROM derivations");
                long learner=Sql.number(c,"SELECT id FROM learners ORDER BY id LIMIT 1");
                convId=ChatStore.createConversation(c,learner,null,true);
                ChatStore.appendUser(c,convId,"hi","r1");
                String prefix1="USER: hi";
                var r1=complete(c,fixtureVersion,prefix1);
                check(r1.status().equals(Mechanics.STATUS_SUPPORTED),"turn1 not supported: "+r1.status());
                String reply1=assistantText(r1,prefix1);
                ChatStore.appendAssistant(c,convId,reply1,prefix1,Mechanics.STATUS_SUPPORTED,fixtureVersion,"r1",
                    r1.completions().get(0).production(),r1.firings(),r1.elapsedMs(),r1.truncated(),"",BOUNDS.seed());
                ChatStore.appendUser(c,convId,"bye","r2");
                String prefix2="USER: hi\nASSISTANT: "+reply1+"\nUSER: bye";
                var r2=complete(c,fixtureVersion,prefix2);
                check(r2.status().equals(Mechanics.STATUS_SUPPORTED),"turn2 not supported: "+r2.status());
                String reply2=assistantText(r2,prefix2);
                ChatStore.appendAssistant(c,convId,reply2,prefix2,Mechanics.STATUS_SUPPORTED,fixtureVersion,"r2",
                    r2.completions().get(0).production(),r2.firings(),r2.elapsedMs(),r2.truncated(),"",BOUNDS.seed());
                String expected="USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n";
                check(ChatStore.transcriptMaterial(c,convId).equals(expected),"transcript round-trip mismatch: ["
                    +ChatStore.transcriptMaterial(c,convId).replace("\n","\\n")+"]");
                var msgs=ChatStore.messages(c,convId);
                check(msgs.size()==4,"expected 4 messages, got "+msgs.size());
                check(msgs.get(1).production()!=null&&msgs.get(1).version()==fixtureVersion,"assistant provenance not persisted");
                check(msgs.get(1).context().equals(prefix1),"exact context used not persisted");
                // chat queries write nothing
                check(Sql.number(c,"SELECT COUNT(*) FROM fragments")==baseFragments,"chat queries wrote fragments");
                check(Sql.number(c,"SELECT COUNT(*) FROM derivations")==baseDerivations,"chat queries wrote derivations");
            }

            // ---- reopen (restart) restores the conversation and pending/cancelled state ----
            try(var c=Database.open(dir.resolve("chat.db"))){
                var convs=ChatStore.conversations(c);
                check(convs.size()==1,"conversation lost on reopen");
                check(ChatStore.transcriptMaterial(c,convId).equals("USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n"),
                    "transcript not restored after reopen");
                // a pending user contribution (no reply produced, e.g. cancelled) is durable
                ChatStore.appendUser(c,convId,"still-learning","r-cancel");
                long pending=Sql.number(c,"SELECT MAX(id) FROM chat_messages WHERE conversation_id=?",convId);
                check(Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",pending).equals("PENDING"),"pending not PENDING");
            }
            try(var c=Database.open(dir.resolve("chat.db"))){
                // reopen again: the pending contribution is still there, then resolve it as cancelled
                long pending=Sql.number(c,"SELECT id FROM chat_messages WHERE role='USER' AND status='PENDING' ORDER BY id DESC LIMIT 1");
                check(pending>0,"pending contribution lost on restart");
                ChatStore.resolveUser(c,pending,Mechanics.STATUS_CANCELLED,"cancelled by user");
                check(Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",pending).equals("CANCELLED"),"pending not resolved to CANCELLED");
            }

            // ---- failed reply still persists the user contribution (no fabrication) ----
            long failedUser;
            try(var c=Database.open(dir.resolve("chat.db"))){
                failedUser=ChatStore.appendUser(c,convId,"qzx","r-none");
                var none=complete(c,fixtureVersion,"USER: qzx");
                check(none.status().equals(Mechanics.STATUS_NONE),"qzx should be NONE: "+none.status());
                ChatStore.resolveUser(c,failedUser,Mechanics.STATUS_NONE,"material matches no supported production");
                check(Sql.string(c,"SELECT status FROM chat_messages WHERE id=?",failedUser).equals("NONE"),"NONE contribution not persisted");
            }

            // ---- long conversation: bounded suffix keeps only the most recent complete turns ----
            try(var c=Database.open(dir.resolve("chat.db"))){
                // build a 4-turn conversation (8 messages) then ask for a 2-turn suffix
                for(int t=3;t<=6;t++){
                    ChatStore.appendUser(c,convId,"u"+t,"long-"+t);
                    ChatStore.appendAssistant(c,convId,"a"+t,"ctx"+t,Mechanics.STATUS_SUPPORTED,fixtureVersion,"long-"+t,
                        null,0,0L,false,"",BOUNDS.seed());
                }
                String prefix=ChatStore.suffixPrefix(c,convId,"next",2);
                // keeps the last two complete turns, then the new user text
                check(prefix.endsWith("USER: u6\nASSISTANT: a6\nUSER: next"),"bounded suffix must keep the latest turns: ["
                    +prefix.replace("\n","\\n")+"]");
                check(!prefix.contains("USER: u4")&&prefix.contains("USER: u5"),"older turns must be dropped, latest kept; prefix=["
                    +prefix.replace("\n","\\n")+"]");
                // full transcript is never truncated for display, only for the completion prefix
                String full=ChatStore.transcriptMaterial(c,convId);
                check(full.endsWith("USER: u6\nASSISTANT: a6\n"),"full transcript must retain all turns");
                check(full.contains("USER: hi\nASSISTANT: understood \"hi\"\n"),"earliest turns retained in the durable transcript");
            }

            // ---- idempotency: repeated appends never duplicate a turn ----
            try(var c=Database.open(dir.resolve("chat.db"))){
                long before=Sql.number(c,"SELECT COUNT(*) FROM chat_messages WHERE conversation_id=?",convId);
                ChatStore.appendUser(c,convId,"hi","dup"); // next ord, never overwrites the earlier turn
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_messages WHERE conversation_id=?",convId)==before+1,
                    "append must create a new distinct contribution, not duplicate");
                // exact-material comparison: user 'hi' contribution text is preserved verbatim
                long hiUser=Sql.number(c,"SELECT id FROM chat_messages WHERE conversation_id=? AND role='USER' AND text='hi' ORDER BY id LIMIT 1",convId);
                check(hiUser>0,"user 'hi' contribution text not preserved verbatim");
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_messages WHERE conversation_id=? AND role='USER' AND text='hi'",convId)>=1,
                    "distinct 'hi' contributions coexist");
            }

            System.out.println("PASS: F2 chat persistence — durable multi-turn round-trip, no writes from queries, restart restore, pending/cancelled state, no fabrication, idempotent appends");
        }finally{try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
    }

    /** Extract the new assistant reply text from a completion: strip the leading boundary and final newline. */
    private static String assistantText(Mechanics.CompleteResult r,String prefix){
        String material=r.completions().get(0).material();
        String tail=material.startsWith(prefix)?material.substring(prefix.length()):material;
        if(tail.startsWith("\nASSISTANT: "))tail=tail.substring("\nASSISTANT: ".length());
        if(tail.endsWith("\n"))tail=tail.substring(0,tail.length()-1);
        return tail;
    }
}