package dumbmachine;

import dumbmachine.settings.*;
import java.nio.file.*;
import java.util.*;

public final class ModelSettingsTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-model-test-");
        try{
            Path local=dir.resolve("Dumbmachine/model.properties"),ana=dir.resolve("AnaCat/model.properties");
            Files.createDirectories(ana.getParent());Files.writeString(ana,"key=fixture-ana-key\nmodel=provider/example\n");
            var inherited=ModelSettings.read(local,ana);
            check(inherited.authorTokens()==8192&&inherited.oracleTokens()==1024&&inherited.authorEffort().equals("low"),"Inherited defaults");
            check(inherited.authorModel().equals("provider/example")&&inherited.oracleModel().equals("provider/example"),"AnaCat model fallback");
            check(ModelSettings.credential(local,ana,"").equals("fixture-ana-key"),"AnaCat credential fallback");
            check(ModelSettings.credential(local,ana,"fixture-env-key").equals("fixture-env-key"),"Environment fallback priority");
            var saved=new ModelSettings("fixture-local-key","~deepseek/deepseek-v4-flash-latest","openrouter/free",16384,256,"medium","none",900,1200);
            saved.write(local);
            check(ModelSettings.read(local,ana).equals(saved),"Settings round trip");
            check(ModelSettings.reasoningJson("default").isEmpty()&&ModelSettings.reasoningJson("none").contains("\"none\""),"Reasoning serialization");
            check(ModelSettings.credential(local,ana,"fixture-env-key").equals("fixture-local-key"),"Explicit local key priority");
            check(!saved.toString().contains("fixture-local-key"),"Key leaked in diagnostics");
            new ModelSettings("",saved.authorModel(),saved.oracleModel()).write(local);
            check(ModelSettings.credential(local,ana,"").isEmpty(),"Cleared key reappeared from AnaCat");
            check(ModelSettings.credential(local,ana,"fixture-env-key").equals("fixture-env-key"),"Environment unavailable after clearing key");
            check(Files.readString(ana).contains("fixture-ana-key"),"AnaCat was modified");
            var catalog=ModelCatalog.parse("""
                {"data":[{"id":"provider/zeta"},{"id":"provider/alpha:free"},{"id":"provider/zeta"},{"id":"invalid route"},{"id":"~provider/model-latest"}]}
                """);
            check(catalog.size()==3&&catalog.contains("provider/alpha:free"),"Catalog filtering/deduplication");
            check(ModelSettings.compatibleModel("openrouter/free")&&ModelSettings.compatibleModel("openrouter/auto")&&!ModelSettings.compatibleModel("wrong"),"Routes");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: local model settings, AnaCat fallback, key redaction and catalog parsing");
    }
}
