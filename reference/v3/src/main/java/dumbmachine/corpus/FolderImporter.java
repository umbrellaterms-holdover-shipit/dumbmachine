package dumbmachine.corpus;

import dumbmachine.persistence.Sql;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.*;
import java.sql.*;
import java.util.*;
import java.util.function.Consumer;

/** Lossless import of a local source-folder snapshot: exact bytes per file, detected encoding,
 *  reversible line segmentation, secret-file exclusion, VCS/build-dir skipping and bounded size.
 *  Source folders are snapshot material, not English sentences; vocabulary seeding does not apply. */
public final class FolderImporter {
    public record Progress(long files,long bytes,long secretsSkipped,long otherSkipped,boolean truncated){}
    public record Result(long sourceId,Progress progress,boolean alreadyImported){}
    private static final long FILE_MAX=16L*1024*1024, TOTAL_MAX=256L*1024*1024;
    private static final int COUNT_MAX=10000;
    private static final Set<String> SKIP_DIRS=Set.of(".git",".svn",".hg","node_modules","target","out","build",
        "__pycache__",".idea",".gradle",".vscode");

    private final Connection c;
    public FolderImporter(Connection c){this.c=c;}

    public Result importFolder(Path root,Consumer<Progress> progress)throws IOException,SQLException{
        if(!Files.isDirectory(root))throw new IOException("Not a folder: "+root);
        var files=new TreeMap<String,Path>(); // relPath -> path, sorted for a stable manifest
        var reasons=new LinkedHashMap<String,String>(); // relPath -> skip reason ('secret', 'limit', 'oversized', 'unreadable')
        walk(root,files,reasons);
        if(files.isEmpty()&&reasons.isEmpty())throw new IOException("No importable source files in "+root);
        String digest=manifest(root,files);
        return Sql.transaction(c,()->{
            Long existing=null;
            try(var p=Sql.prepare(c,"SELECT id FROM corpus_sources WHERE kind='FOLDER' AND digest=?",digest);var r=p.executeQuery()){
                if(r.next())existing=r.getLong(1);
            }
            if(existing!=null)return new Result(existing,new Progress(0,0,secretCount(reasons),reasons.size(),false),true);
            long sourceId=Sql.insert(c,"INSERT INTO corpus_sources(name,digest,split,kind) VALUES(?,?,'TRAIN','FOLDER') RETURNING id",
                root.getFileName().toString(),digest);
            long total=0;int filesImported=0;boolean truncated=false;
            var sourceFiles=new SourceFiles(c);
            for(var entry:files.entrySet()){
                Path path=entry.getValue();
                if(filesImported>=COUNT_MAX){reasons.put(entry.getKey(),"limit");truncated=true;continue;}
                long size;
                byte[] bytes;
                try{size=Files.size(path);}catch(IOException e){reasons.put(entry.getKey(),"unreadable");continue;}
                if(size>FILE_MAX){reasons.put(entry.getKey(),"oversized");continue;}
                if(total+size>TOTAL_MAX){truncated=true;break;}
                try{bytes=Files.readAllBytes(path);}catch(IOException e){reasons.put(entry.getKey(),"unreadable");continue;}
                total+=bytes.length;
                SourceFiles.Decoded decoded=SourceFiles.decode(bytes);
                long fileId=Sql.insert(c,"INSERT INTO source_files(source_id,rel_path,digest,size,encoding,bytes) VALUES(?,?,?,?,?,?) RETURNING id",
                    sourceId,entry.getKey(),SourceFiles.sha256(bytes),bytes.length,decoded.label(),bytes);
                registerSegments(sourceFiles,c,fileId,decoded);
                filesImported++;
                final long t=total;final int f=filesImported;final boolean tr=truncated;
                progress.accept(new Progress(f,t,secretCount(reasons),reasons.size(),tr));
            }
            if(filesImported==0)throw new SQLException("Folder import produced no importable files; rolled back");
            return new Result(sourceId,new Progress(filesImported,total,secretCount(reasons),reasons.size(),truncated),false);
        });
    }
    private static int secretCount(Map<String,String> reasons){return (int)reasons.values().stream().filter("secret"::equals).count();}

    private static void registerSegments(SourceFiles sourceFiles,Connection c,long fileId,SourceFiles.Decoded decoded)throws SQLException{
        if(!decoded.strict()){
            // Unknown/unsupported encoding: exact bytes are preserved; a single whole-file span keeps
            // segmentation reversible (rejoining the segment reconstructs every byte).
            if(decoded.text().isEmpty())return;
            long size=sourceFiles.file(fileId).size();
            sourceFiles.registerSpanInTransaction(fileId,0,size,decoded.text());
            return;
        }
        int bom=decoded.bom()?bomLength(decoded.label()):0;
        if(bom>0&&!decoded.text().isEmpty())
            sourceFiles.registerSpanInTransaction(fileId,0,bom,"\uFEFF");
        for(long[] range:SourceFiles.lineRanges(decoded.text(),decoded.charset())){
            long start=range[0]+bom,end=range[1]+bom;
            if(start==end)continue;
            String surface=sliceText(c,fileId,decoded.charset(),start,end);
            sourceFiles.registerSpanInTransaction(fileId,start,end,surface);
        }
    }
    private static String sliceText(Connection c,long fileId,Charset charset,long start,long end)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT bytes FROM source_files WHERE id=?",fileId);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Missing file row");
            byte[] all=r.getBytes(1);
            return new String(java.util.Arrays.copyOfRange(all,(int)start,(int)end),charset);
        }
    }
    private static int bomLength(String label){return label.endsWith("-BOM")?3:(label.contains("UTF-16")?2:0);}

    private static void walk(Path dir,Map<String,Path> files,Map<String,String> reasons)throws IOException{
        Files.walkFileTree(dir,new SimpleFileVisitor<>(){
            @Override public FileVisitResult preVisitDirectory(Path d,BasicFileAttributes attrs){
                String name=d.getFileName()==null?"":d.getFileName().toString();
                if(!dir.equals(d)&&SKIP_DIRS.contains(name.toLowerCase(Locale.ROOT)))
                    return FileVisitResult.SKIP_SUBTREE;
                return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path f,BasicFileAttributes attrs){
                String name=f.getFileName().toString();
                String rel=dir.relativize(f).toString().replace('\\','/');
                if(isSecret(name)){reasons.put(rel,"secret");return FileVisitResult.CONTINUE;}
                if(files.size()+reasons.size()>=COUNT_MAX){reasons.put(rel,"limit");return FileVisitResult.CONTINUE;}
                files.putIfAbsent(rel,f);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Exact-name and extension deny-list so credentials/keys are never snapshotted or previewed. */
    static boolean isSecret(String name){
        String n=name.toLowerCase(Locale.ROOT);
        return n.equals(".env")||n.startsWith(".env.")
            ||n.equals("id_rsa")||n.equals("id_dsa")||n.equals("id_ed25519")
            ||n.startsWith("id_rsa.")||n.startsWith("id_dsa.")||n.startsWith("id_ed25519.")
            ||n.equals("authorized_keys")||n.equals(".git-credentials")||n.equals(".npmrc")||n.equals(".pypirc")||n.equals("credentials.json")
            ||n.startsWith("secret")||n.startsWith("credential")||n.contains("password")||n.contains("apikey")||n.contains("api_key")
            ||n.endsWith(".pem")||n.endsWith(".key")||n.endsWith(".p12")||n.endsWith(".pfx")
            ||n.endsWith(".jks")||n.endsWith(".keystore")||n.endsWith(".der");
    }

    /** Stable folder digest over the sorted (relPath, per-file digest) manifest. */
    private static String manifest(Path root,Map<String,Path> files)throws IOException{
        try{
            var md=MessageDigest.getInstance("SHA-256");
            for(var entry:files.entrySet()){
                md.update(entry.getKey().getBytes(StandardCharsets.UTF_8));md.update((byte)0);
                md.update(SourceFiles.sha256(Files.readAllBytes(entry.getValue())).getBytes(StandardCharsets.US_ASCII));
            }
            return java.util.HexFormat.of().formatHex(md.digest());
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
}