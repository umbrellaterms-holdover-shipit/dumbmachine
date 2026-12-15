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
        if(sevenZip().isEmpty())return source;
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
    private static void compress(Path input,Path output)throws Exception{
        String exe=sevenZip().orElseThrow(()->new IOException("7-Zip not found"));
        var process=new ProcessBuilder(exe,"a","-t7z","-mx=7","-mmt=2","-md=16m","-y",output.toAbsolutePath().toString(),input.getFileName().toString())
            .directory(input.getParent().toFile()).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        try{
            if(!process.waitFor(120,TimeUnit.SECONDS))throw new IOException("7-Zip compression timed out");
            if(process.exitValue()!=0||!Files.isRegularFile(output))throw new IOException("7-Zip compression failed");
        }finally{if(process.isAlive())process.destroyForcibly();}
    }
}
