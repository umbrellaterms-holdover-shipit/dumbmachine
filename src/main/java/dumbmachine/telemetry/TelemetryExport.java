package dumbmachine.telemetry;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Compress just the current process journal, never historical database contents. */
public final class TelemetryExport {
    private TelemetryExport(){}
    public static Path exportCurrent()throws Exception{
        Path source=SessionTelemetry.path();if(source==null)throw new IOException("No session journal");
        if(sevenZip().isEmpty()&&windowsTar().isEmpty())return source;
        Path dir=source.getParent(),work=Files.createTempDirectory(dir,".pack-");
        Path input=work.resolve(source.getFileName()),packed=work.resolve("session.7z");
        Path target=dir.resolve(source.getFileName().toString().replaceFirst("\\.jsonl$",".7z"));
        try{
            SessionTelemetry.snapshot(input);compress(input,packed);
            Files.move(packed,target,StandardCopyOption.REPLACE_EXISTING);
            return target;
        }finally{Files.deleteIfExists(input);Files.deleteIfExists(packed);Files.deleteIfExists(work);}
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
