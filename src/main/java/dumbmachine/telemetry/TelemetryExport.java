package dumbmachine.telemetry;

import dumbmachine.persistence.Database;
import dumbmachine.settings.ModelSettings;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Bounded diagnostic snapshot. Never copies database files, credentials or the corpus itself. */
public final class TelemetryExport {
    private TelemetryExport(){}
    public static Path export(Path db,Path destination,boolean detailed)throws Exception{
        Path target=destination.toAbsolutePath(),dir=target.getParent();
        Files.createDirectories(dir);
        boolean compressed=target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".7z");
        if(!compressed&&!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jsonl"))throw new IllegalArgumentException("Use .7z or .jsonl");
        Path work=Files.createTempDirectory(dir,"telemetry-");
        Path temp=work.resolve("telemetry.jsonl");Path packed=work.resolve("telemetry.7z");
        try{
            try(var out=Files.newBufferedWriter(temp,StandardCharsets.UTF_8);var c=Database.open(db)){
                c.setAutoCommit(false);
                entry(out,"manifest",Map.of("schema",1,"detailed",detailed,"databaseSchema",Database.SCHEMA_VERSION,"note","Bounded recent records; no database, keys or corpus archive included. Detailed exports contain private model-visible text and generated examples."));
                String credential=ModelSettings.credential();
                table(c,out,"corpus-counts","SELECT split,COUNT(*) AS sentences FROM sentences GROUP BY split",100,credential);
                table(c,out,"versions","SELECT id,sealed,created_at,(SELECT COUNT(*) FROM version_productions WHERE version_id=g.id) AS rules,(SELECT COUNT(*) FROM version_memberships WHERE version_id=g.id) AS memberships FROM grammar_versions g ORDER BY id DESC",200,credential);
                table(c,out,"sessions","SELECT id,current_version,author_model,oracle_version,cycle_limit,author_tokens,author_reserve,active_requests,active_spend,sample_cap,benchmark_spend,oracle_reserve,total_cap,seed,corpus_offset,state,created_at FROM improvement_sessions ORDER BY id DESC",100,credential);
                table(c,out,"cycles","SELECT id,session_id,ordinal,parent_version,author_run,active_experiment,parent_benchmark,trial_benchmark,outcome FROM improvement_cycles ORDER BY id DESC",1000,credential);
                table(c,out,"author-runs","SELECT id,parent_version,model,state,trial_version,input_tokens,output_tokens,cost_micros,request_id,created_at,length(prompt) AS prompt_chars,length(response) AS response_chars FROM author_runs ORDER BY id DESC",200,credential);
                table(c,out,"author-errors","SELECT id,CASE WHEN error IN ('IllegalStateException','IllegalArgumentException','IOException','HttpTimeoutException','ConnectException','InterruptedException','NumberFormatException','NullPointerException','SQLException') OR error LIKE 'OpenRouter HTTP %' OR error LIKE 'Author reply %' OR error LIKE 'OpenRouter request timed out%' OR error LIKE 'Could not connect%' OR error LIKE 'Request interrupted%' THEN error ELSE CASE WHEN error IS NULL THEN NULL ELSE '[detail omitted; see detailed export]' END END AS error FROM author_runs ORDER BY id DESC",200,credential);
                table(c,out,"experiments","SELECT e.*,o.oracle_version,o.spend_limit,o.reserve_micros,o.selector,o.parallelism FROM experiments e LEFT JOIN oracle_configs o ON o.experiment_id=e.id ORDER BY e.id DESC",300,credential);
                table(c,out,"oracle-attempts","SELECT id,candidate_id,query_id,experiment_id,state,reserved_micros,actual_micros,created_at,finished_at,selection_score FROM oracle_attempts ORDER BY id DESC",5000,credential);
                table(c,out,"observations","SELECT id,query_id,judgment,input_tokens,output_tokens,cost_micros,elapsed_ms,created_at,request_id FROM observations ORDER BY id DESC",5000,credential);
                table(c,out,"benchmarks","SELECT * FROM benchmark_runs ORDER BY id DESC",200,credential);
                if(detailed){
                    table(c,out,"author-transcripts","SELECT id,substr(prompt,1,64000) AS prompt,substr(response,1,64000) AS response,error FROM author_runs ORDER BY id DESC",100,credential);
                    table(c,out,"session-details","SELECT id,detail FROM improvement_sessions ORDER BY id DESC",100,credential);
                    table(c,out,"cycle-details","SELECT id,detail FROM improvement_cycles ORDER BY id DESC",1000,credential);
                    table(c,out,"generated-examples","SELECT run_id,surface,novel,sampled FROM benchmark_surfaces WHERE heldout=0 ORDER BY run_id DESC,sampled DESC,surface LIMIT 3000",3000,credential);
                    table(c,out,"candidate-judgments","SELECT q.id,q.candidate,q.oracle_version,o.judgment,o.raw_answer FROM queries q LEFT JOIN observations o ON o.query_id=q.id WHERE NOT EXISTS(SELECT 1 FROM sentences s WHERE s.split='TEST' AND s.surface=q.candidate) ORDER BY q.id DESC",3000,credential);
                }
                c.rollback();
                SessionTelemetry.copyJournal(out,detailed);
            }
            if(compressed){compress(temp,packed);Files.move(packed,target,StandardCopyOption.REPLACE_EXISTING);}
            else Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);
            return target;
        }finally{Files.deleteIfExists(temp);Files.deleteIfExists(packed);Files.deleteIfExists(work);}
    }
    static void entry(BufferedWriter out,String name,Object data)throws IOException{
        out.write(SessionTelemetry.json(Map.of("section",name,"data",data)));out.newLine();
    }
    private static void table(Connection c,BufferedWriter out,String name,String sql,int limit,String credential)throws Exception{
        try(var p=c.prepareStatement(sql);var r=p.executeQuery()){
            var meta=r.getMetaData();int count=0;long bytes=0;
            while(count<limit&&r.next()){
                var row=new LinkedHashMap<String,Object>();
                for(int i=1;i<=meta.getColumnCount();i++){
                    Object value=r.getObject(i);
                    if(value instanceof String s){
                        String safe=SessionTelemetry.redact(s,credential);
                        value=safe.length()>64000?safe.substring(0,64000)+" [truncated]":safe;
                    }
                    row.put(meta.getColumnLabel(i),value);
                }
                String line=SessionTelemetry.json(Map.of("section",name,"data",row));
                int length=line.getBytes(StandardCharsets.UTF_8).length+1;
                if(bytes+length>8L*1024*1024)break;
                out.write(line);out.newLine();bytes+=length;count++;
            }
        }
    }
    /** Prefer installed 7-Zip, without adding a Java dependency or downloading anything. */
    public static Optional<String> sevenZip(){
        var candidates=new ArrayList<String>();
        for(String env:List.of("ProgramFiles","ProgramFiles(x86)","ProgramW6432")){
            String root=System.getenv(env);
            if(root!=null&&!root.isBlank())candidates.add(Path.of(root,"7-Zip","7z.exe").toString());
        }
        String path=System.getenv("PATH");
        if(path!=null)for(String dir:path.split(java.util.regex.Pattern.quote(File.pathSeparator))){
            if(dir.isBlank())continue;
            for(String name:List.of("7z.exe","7z","7zz","7za.exe","7za"))candidates.add(Path.of(dir,name).toString());
        }
        return candidates.stream().filter(x->Files.isRegularFile(Path.of(x))&&Files.isExecutable(Path.of(x))).findFirst();
    }
    private static void compress(Path input,Path output)throws Exception{
        String exe=sevenZip().orElseThrow(()->new IOException("7-Zip not found; choose JSONL"));
        var process=new ProcessBuilder(exe,"a","-t7z","-mx=7","-mmt=2","-md=16m","-y",output.toAbsolutePath().toString(),input.getFileName().toString())
            .directory(input.getParent().toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try{
            if(!process.waitFor(120,TimeUnit.SECONDS))throw new IOException("7-Zip compression timed out; choose JSONL");
            if(process.exitValue()!=0||!Files.isRegularFile(output))throw new IOException("7-Zip compression failed; choose JSONL");
        }finally{if(process.isAlive())process.destroyForcibly();}
    }
}
