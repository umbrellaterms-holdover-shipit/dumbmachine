package dumbmachine.telemetry;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Compress just the current process journal, never historical database contents. */
public final class TelemetryExport {
    private TelemetryExport(){}
    private static Path pending,lastPacked;
    public static synchronized Path exportCurrent()throws Exception{
        Path current=SessionTelemetry.path();if(current==null)throw new IOException("No session journal");
        if(sevenZip().isEmpty()&&windowsTar().isEmpty())return current;
        // Retry an earlier unsuccessful pack before sealing another part.
        if(pending==null)pending=SessionTelemetry.sealForPacking();
        if(pending==null){
            if(lastPacked!=null&&Files.isRegularFile(lastPacked))return lastPacked;
            throw new IOException("No new telemetry to pack");
        }
        Path source=pending;
        Path dir=source.getParent(),work=Files.createTempDirectory(dir,".pack-");
        Path packed=work.resolve("session.7z"),target=dir.resolve(source.getFileName().toString().replaceFirst("\\.jsonl$",".7z"));
        try{
            compress(source,packed);
            // Confirm the packed member can be read and matches the exact source bytes.
            verify(source,packed,work);
            Files.move(packed,target,StandardCopyOption.REPLACE_EXISTING);
            Files.delete(source);
            pending=null;lastPacked=target;
            return target;
        }finally{
            try(var paths=Files.walk(work)){
                for(Path file:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(file);
            }
        }
    }
    private static void verify(Path source,Path archive,Path work)throws Exception{
        Path check=work.resolve("verify");Files.createDirectory(check);
        var standalone=sevenZip();var nativeTar=windowsTar();
        IOException first=null;
        if(standalone.isPresent()){
            try{verifyWith(source,check,List.of(standalone.get(),"x","-y","-o"+check.toAbsolutePath(),archive.toAbsolutePath().toString()));return;}
            catch(IOException ex){first=ex;Files.deleteIfExists(check.resolve(source.getFileName()));}
        }
        if(nativeTar.isPresent()){
            try{verifyWith(source,check,List.of(nativeTar.get(),"-x","-f",archive.toAbsolutePath().toString(),"-C",check.toAbsolutePath().toString()));return;}
            catch(IOException ex){if(first!=null)ex.addSuppressed(first);throw ex;}
        }
        throw first!=null?first:new IOException("No archive verifier available");
    }
    private static void verifyWith(Path source,Path check,List<String> command)throws Exception{
        var process=new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try{
            if(!process.waitFor(120,TimeUnit.SECONDS)||process.exitValue()!=0)throw new IOException("Archive extraction verification failed");
            Path restored=check.resolve(source.getFileName());
            if(!Files.isRegularFile(restored)||Files.mismatch(source,restored)!=-1)throw new IOException("Archived telemetry does not match source");
        }finally{if(process.isAlive())process.destroyForcibly();}
    }
    public static Optional<String> sevenZip(){
        var candidates=new ArrayList<String>();
        for(String env:List.of("ProgramFiles","ProgramFiles(x86)","ProgramW6432")){
            String root=System.getenv(env);if(root!=null&&!root.isBlank())candidates.add(Path.of(root,"7-Zip","7z.exe").toString());
        }
        String path=System.getenv("PATH");
        if(path!=null)for(String dir:path.split(java.util.regex.Pattern.quote(File.pathSeparator))){
            if(dir.isBlank())continue;
            for(String name:List.of("7z.exe","7z","7zz","7za.exe","7za"))try{candidates.add(Path.of(dir,name).toString());}catch(InvalidPathException ignored){}
        }
        return candidates.stream().filter(x->Files.isRegularFile(Path.of(x))&&Files.isExecutable(Path.of(x))).findFirst();
    }
    /** Windows' inbox libarchive tar.exe supports 7zip output. Use the system binary, not an arbitrary PATH tar. */
    public static Optional<String> windowsTar(){
        if(!System.getProperty("os.name","").startsWith("Windows"))return Optional.empty();
        String root=System.getenv("SystemRoot");
        if(root==null||root.isBlank())return Optional.empty();
        Path exe=Path.of(root,"System32","tar.exe");
        return Files.isRegularFile(exe)?Optional.of(exe.toString()):Optional.empty();
    }
    private static void compress(Path input,Path output)throws Exception{
        var standalone=sevenZip();var nativeTar=windowsTar();
        IOException first=null;
        if(standalone.isPresent()){
            try{
                runCompressor(input,output,List.of(standalone.get(),"a","-t7z","-mx=7","-mmt=2","-md=16m","-y",output.toAbsolutePath().toString(),input.getFileName().toString()));
                return;
            }catch(IOException ex){first=ex;Files.deleteIfExists(output);}
        }
        if(nativeTar.isPresent()){
            try{
                runCompressor(input,output,List.of(nativeTar.get(),"-c","--format=7zip","-f",output.toAbsolutePath().toString(),input.getFileName().toString()));
                return;
            }catch(IOException ex){if(first!=null)ex.addSuppressed(first);throw ex;}
        }
        if(first!=null)throw first;
        throw new IOException("No 7z compressor available");
    }
    private static void runCompressor(Path input,Path output,List<String> command)throws Exception{
        var process=new ProcessBuilder(command)
            .directory(input.getParent().toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try{
            if(!process.waitFor(120,TimeUnit.SECONDS))throw new IOException("7-Zip compression timed out");
            if(process.exitValue()!=0||!Files.isRegularFile(output))throw new IOException("7z compression failed (exit "+process.exitValue()+")");
            try(var stream=Files.newInputStream(output)){
                if(!Arrays.equals(stream.readNBytes(6),new byte[]{0x37,0x7a,(byte)0xbc,(byte)0xaf,0x27,0x1c}))throw new IOException("Compressor did not produce a 7z archive");
            }
        }finally{if(process.isAlive())process.destroyForcibly();}
    }
}
