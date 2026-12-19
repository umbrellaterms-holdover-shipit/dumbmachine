package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.corpus.TranscriptImporter;
import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Gate F — integrated Chat (spec §7): the hand-authored chat fixture grammar loaded through the
 *  common fragment/color/rule machine, two recognized inputs under the SAME seed demonstrably
 *  changing the applicable production and the response-slot color, grammatical multi-turn replies
 *  from actual common completion (never a predefined answer map), byte-for-byte reconstruction of
 *  every reply from its production derivation, truthful unknown-input diagnostics, and no provider
 *  requests and no writes from the chat queries. */
public final class GateFChatTest {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final Mechanics.Bounds BOUNDS=new Mechanics.Bounds(8,4000,200,64,Duration.ofSeconds(15),42);

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-f-");
        try{
            Path conv=dir.resolve("conv.txt");
            Files.writeString(conv,"USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n");
            long qUser,sUser,qAssist,sAssist,turn,session;
            try(var c=Database.open(dir.resolve("chat.db"))){
                // the fixture is hand-authored and clearly labeled; a real corpus import coexists
                // (the fixture itself needs no provider and no learned data)
                new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")>0,"transcript import failed");
                var chat=ChatFixture.install(c);
                qUser=chat.questionUser();sUser=chat.statementUser();qAssist=chat.questionAssistant();
                sAssist=chat.statementAssistant();turn=chat.turn();session=chat.session();
                long v=chat.version();
                check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",v)==1,"fixture version not sealed");
                check(qUser!=sUser&&qAssist!=sAssist&&turn!=session,"fixture colors not distinct");
                long fragments0=Sql.number(c,"SELECT COUNT(*) FROM fragments");
                long derivations0=Sql.number(c,"SELECT COUNT(*) FROM derivations");
                var mechanics=new Mechanics(c);

                // ---- two recognized inputs under the same seed change production and slot COLOR ----
                String turn1="USER: hi\nASSISTANT: understood \"hi\"\n";
                var recHi=mechanics.recognize(new Mechanics.RecognizeRequest(v,"USER: hi\nASSISTANT: understood \"hi\"\n",0,0,BOUNDS));
                var recBye=mechanics.recognize(new Mechanics.RecognizeRequest(v,"USER: bye\nASSISTANT: understood \"bye\"\n",0,0,BOUNDS));
                check(recHi.status().equals(Mechanics.STATUS_VERIFIED)&&recBye.status().equals(Mechanics.STATUS_VERIFIED),
                    "recognized inputs not verified: "+recHi.status()+"/"+recBye.status());
                var hiTurn=parse(recHi.fullCoverage(),turn);
                var byeTurn=parse(recBye.fullCoverage(),turn);
                check(hiTurn.production()!=byeTurn.production(),"recognized inputs must apply different productions");
                check(hiTurn.children().get(0).color()==qUser&&hiTurn.children().get(1).color()==qAssist,
                    "hi applies the question response-slot colors");
                check(byeTurn.children().get(0).color()==sUser&&byeTurn.children().get(1).color()==sAssist,
                    "bye applies the statement response-slot colors");
                check(hiTurn.children().get(0).color()!=byeTurn.children().get(0).color()
                    &&hiTurn.children().get(1).color()!=byeTurn.children().get(1).color(),
                    "response-slot color must change with the recognized input");

                // ---- real common completion, same seed, per-input replies ----
                String replyHi="USER: hi\nASSISTANT: understood \"hi\"\n";
                String replyBye="USER: bye\nASSISTANT: understood \"bye\"\n";
                var cHi=mechanics.complete(new Mechanics.CompleteRequest(v,"USER: hi\nASSISTANT: ",0,0,BOUNDS));
                var cBye=mechanics.complete(new Mechanics.CompleteRequest(v,"USER: bye\nASSISTANT: ",0,0,BOUNDS));
                check(cHi.status().equals(Mechanics.STATUS_SUPPORTED)&&cBye.status().equals(Mechanics.STATUS_SUPPORTED),
                    "supported inputs did not complete: "+cHi.status()+"/"+cBye.status());
                check(!cHi.completions().isEmpty()&&!cBye.completions().isEmpty(),"no completions for supported inputs");
                var a=cHi.completions().get(0);var b=cBye.completions().get(0);
                check(a.material().equals(replyHi)&&b.material().equals(replyBye),
                    "replies not the grammatical common completions: ["+a.material().replace("\n","\\n")+"] / ["+b.material().replace("\n","\\n")+"]");
                check(cHi.completions().stream().noneMatch(o->o.material().equals("USER: hi\nASSISTANT: understood \"bye\"\n"))
                    &&cBye.completions().stream().noneMatch(o->o.material().equals("USER: bye\nASSISTANT: understood \"hi\"\n")),
                    "the other class's reply must never complete from this input (not a predefined mapping)");
                check(Mechanics.reconstructMaterial(c,a.derivation()).equals(a.material())
                    &&Mechanics.reconstructMaterial(c,b.derivation()).equals(b.material()),
                    "reply must reconstruct byte-for-byte from its derivation");
                check(a.production()==hiTurn.production()&&b.production()==byeTurn.production(),
                    "non-predefined mapping: production must be the recognized input's rule");
                // response-slot color of the derived replies matches the recognized class
                check(childColor(a.derivation(),1)==qAssist&&childColor(b.derivation(),1)==sAssist,
                    "reply slot color must follow the recognized input class");

                // ---- repeated multi-turn: boundaries and context retained ----
                long sessionRule=Sql.number(c,"SELECT id FROM productions WHERE name='chat_session'");
                long qTurnRule=Sql.number(c,"SELECT id FROM productions WHERE name='chat_q_turn'");
                long sTurnRule=Sql.number(c,"SELECT id FROM productions WHERE name='chat_s_turn'");
                var multi=mechanics.complete(new Mechanics.CompleteRequest(v,turn1+"USER: bye",0,0,BOUNDS));
                check(multi.status().equals(Mechanics.STATUS_SUPPORTED),"multi-turn did not complete: "+multi.status());
                String sessionMaterial=turn1+"USER: bye\nASSISTANT: understood \"bye\"\n";
                check(multi.completions().get(0).material().equals(sessionMaterial),
                    "multi-turn reply must continue exactly after the first turn's boundary");
                var derived=multi.completions().get(0).derivation();
                check(derived.production()==sessionRule&&derived.children().size()==2
                    &&derived.children().get(0).production()==qTurnRule&&derived.children().get(1).production()==sTurnRule
                    &&derived.children().get(0).material().equals(turn1),
                    "session derivation must carry both turns with the first as a child: production="+derived.production()
                    +" (want session rule "+sessionRule+") children="+derived.children().stream().map(x->x.production()+":"+x.material().replace("\n","\\n")).toList());
                check(Mechanics.reconstructMaterial(c,derived).equals(sessionMaterial),"session must reconstruct");
                // the terse continuation (only the gap) is produced by the same completion op
                var cont=mechanics.complete(new Mechanics.CompleteRequest(v,"USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye",0,0,BOUNDS));
                check(cont.completions().get(0).material().equals(sessionMaterial),"continuation mismatch");

                // ---- unknown input gets a truthful diagnostic, never a canned answer ----
                var none=mechanics.complete(new Mechanics.CompleteRequest(v,"USER: qzx\nASSISTANT: ",0,0,BOUNDS));
                check(none.status().equals(Mechanics.STATUS_NONE)&&!none.truncated(),
                    "unseen word must be NONE (bounded maybe but not insufficiently bounded): "+none.status());
                var diag=mechanics.recognize(new Mechanics.RecognizeRequest(v,"USER: qzx\nASSISTANT: ",0,0,BOUNDS));
                check(!diag.status().equals(Mechanics.STATUS_VERIFIED)&&diag.fullCoverage().isEmpty(),
                    "unknown turn must not be verified");
                check(diag.status().equals(Mechanics.STATUS_HYPOTHESIS)||diag.status().equals(Mechanics.STATUS_IMPOSSIBLE),
                    "unknown turn must be a hypothesis or impossible, not automatic membership: "+diag.status());

                // ---- no provider requests, no writes from chat queries, deterministic seed ----
                check(Sql.number(c,"SELECT COUNT(*) FROM derivations")==derivations0,"chat queries wrote derivations");
                check(Sql.number(c,"SELECT COUNT(*) FROM fragments")==fragments0,"chat queries wrote fragments");
                var again=mechanics.complete(new Mechanics.CompleteRequest(v,"USER: hi\nASSISTANT: ",0,0,BOUNDS));
                check(again.completions().get(0).material().equals(replyHi)&&again.firings()==cHi.firings(),
                    "same seed must give the identical completion");
            }
            System.out.println("PASS: chat fixture, same-seed slot-color change, multi-turn context, derivation-exact replies, honest unknown diagnostics");
        }finally{try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}
    }

    private static Mechanics.Parse parse(List<Mechanics.Parse> parses,long color){
        for(var p:parses)if(p.color()==color)return p;
        throw new AssertionError("no parse of color "+color);
    }
    private static long childColor(Mechanics.Parse parse,int index){
        return parse.children().get(index).color();
    }
}
