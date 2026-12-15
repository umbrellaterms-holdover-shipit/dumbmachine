package dumbmachine;

import dumbmachine.corpus.*;
import dumbmachine.persistence.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.*;
import java.util.zip.*;

public final class ArchiveTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void zip(Path path,Map<String,String> entries)throws Exception{
        try(var out=new ZipOutputStream(Files.newOutputStream(path))){
            for(var e:entries.entrySet()){
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue().getBytes(StandardCharsets.UTF_8));out.closeEntry();
            }
        }
    }
    public static void main(String[] args)throws Exception{
        var dir=Files.createTempDirectory("dm-archive-test-");
        try{
            var raw=dir.resolve("conversations.zip");
            var indexed=dir.resolve("indexed.zip");
            var held=dir.resolve("test.zip");
            var malformed=dir.resolve("broken.zip");
            zip(raw,Map.of("conversations-000.json","""
                [{"id":"c1","mapping":{
                  "a":{"message":{"id":"old-a","author":{"role":"user"},"content":{"content_type":"text","parts":["Hello world. Another sentence!"]}}},
                  "b":{"message":{"id":"old-b","author":{"role":"assistant"},"content":{"content_type":"text","parts":["A reply.\\n\u0060\u0060\u0060java\\nsecretCode\\n\u0060\u0060\u0060\\nMore prose."]}}},
                  "c":{"message":{"id":"hidden","author":{"role":"assistant"},"content":{"content_type":"thoughts","parts":["hiddenReason"]}}},
                  "d":{"message":{"id":"hidden2","author":{"role":"assistant"},"metadata":{"is_visually_hidden_from_conversation":true},"content":{"content_type":"text","parts":["hiddenText"]}}},
                  "e":{"message":{"id":"image","author":{"role":"user"},"content":{"content_type":"multimodal_text","parts":[{"asset_pointer":"notLanguage"},"Visible caption."]}}},
                  "f":{"message":null}
                }}]
                ""","irrelevant/terms.jsonl","not even JSON"));
            zip(indexed,Map.of("old/new_conversation_indexes/canonical_corpus/messages.jsonl","""
                {"message_id":"new-a","conversation_id":"new-c","role":"user","text":"Hello world. Another sentence!"}
                {"message_id":"new-b","conversation_id":"new-c","role":"assistant","text":"A different reply."}
                {"message_id":"tool","role":"tool","text":"hiddenTool"}
                ""","old/terms/term_index.jsonl","not JSON"));
            zip(held,Map.of("canonical_corpus/messages.jsonl","""
                {"message_id":"hold","role":"user","text":"Holdoutsecret only."}
                """));
            zip(malformed,Map.of("conversations-001.json","[{\"mapping\":{}}"));
            try(var c=Database.memory()){
                var imp=new ArchiveImporter(c);
                var first=imp.importFile(raw,CorpusImporter.Split.TRAIN,p->{});
                check(first.progress().messages()==3,"Visible message filtering");
                check(first.progress().newSentences()==5,"Sentence segmentation");
                check(Sql.number(c,"SELECT COUNT(*) FROM tokens WHERE surface IN ('hiddenReason','hiddenText','secretCode','notLanguage')")==0,"Non-prose leakage");
                var second=imp.importFile(indexed,CorpusImporter.Split.TRAIN,p->{});
                check(second.progress().messages()==2&&second.progress().duplicates()==1,"Cross-format deduplication");
                check(second.progress().newSentences()==1,"New indexed utterances");
                check(Sql.number(c,"SELECT COUNT(*) FROM archive_messages")==4,"Message identities");
                check(Sql.number(c,"SELECT COUNT(*) FROM archive_message_occurrences")==5,"Occurrence provenance");
                check(Sql.number(c,"SELECT COUNT(*) FROM sentences")==6,"Utterance dedup");
                check(imp.importFile(raw,CorpusImporter.Split.TRAIN,p->{}).alreadyImported(),"ZIP reimport");
                new CorpusImporter(c).importFile(held,CorpusImporter.Split.TEST);
                check(Sql.number(c,"SELECT COUNT(*) FROM tokens WHERE surface='Holdoutsecret'")==0,"Holdout vocabulary leakage");
                long before=Sql.number(c,"SELECT COUNT(*) FROM corpus_sources");
                var overlap=dir.resolve("overlap.zip");
                zip(overlap,Map.of("canonical_corpus/messages.jsonl","{\"role\":\"user\",\"text\":\"Hello world. Another sentence!\"}\n"));
                try{imp.importFile(overlap,CorpusImporter.Split.DEV,p->{});throw new AssertionError("Cross-split overlap accepted");}catch(SQLException expected){}
                try{imp.importFile(malformed,CorpusImporter.Split.TRAIN,p->{});throw new AssertionError("Malformed ZIP accepted");}catch(SQLException expected){}
                check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources")==before,"Failed import did not roll back");
            }
        }finally{
            try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}
        }
        System.out.println("PASS: both archive formats, provenance, deduplication, text filtering and holdout rollback");
    }
}
