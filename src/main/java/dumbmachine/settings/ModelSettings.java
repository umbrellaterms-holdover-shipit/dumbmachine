package dumbmachine.settings;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Properties;

/** Application-wide local settings, modeled on AnaCat. No credential goes in SQLite or telemetry. */
public record ModelSettings(String key,String authorModel,String oracleModel){
    public static final String DEFAULT_MODEL="~deepseek/deepseek-v4-flash-latest";
    public ModelSettings{
        key=key==null?"":key.strip();
        authorModel=authorModel==null||authorModel.isBlank()?DEFAULT_MODEL:authorModel.strip();
        oracleModel=oracleModel==null||oracleModel.isBlank()?DEFAULT_MODEL:oracleModel.strip();
        if(key.length()>4096||key.indexOf('\n')>=0||key.indexOf('\r')>=0)throw new IllegalArgumentException("Invalid API key");
        if(!compatibleModel(authorModel)||!compatibleModel(oracleModel))throw new IllegalArgumentException("Choose valid OpenRouter model routes");
    }
    public static boolean compatibleModel(String model){
        return model!=null&&model.matches("~?[A-Za-z0-9._-]+/[A-Za-z0-9._-]+(?::[A-Za-z0-9._-]+)?");
    }
    public static Path path(){return Path.of(System.getProperty("user.home"),"Documents","Dumbmachine","Settings","model.properties");}
    public static Path anaCatPath(){return Path.of(System.getProperty("user.home"),"Documents","AnaCat","Settings","model.properties");}
    public static ModelSettings defaults(){return new ModelSettings("",DEFAULT_MODEL,DEFAULT_MODEL);}
    private static Properties properties(Path file)throws IOException{
        if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>32768)throw new IOException("Invalid model settings file");
        var p=new Properties();try(var reader=Files.newBufferedReader(file,StandardCharsets.UTF_8)){p.load(reader);}
        return p;
    }
    public static ModelSettings read(Path file,Path anaCat)throws IOException{
        if(Files.exists(file,LinkOption.NOFOLLOW_LINKS)){
            var p=properties(file);return new ModelSettings(p.getProperty("key",""),p.getProperty("authorModel",DEFAULT_MODEL),p.getProperty("oracleModel",DEFAULT_MODEL));
        }
        if(Files.isRegularFile(anaCat,LinkOption.NOFOLLOW_LINKS)){
            var p=properties(anaCat);String model=p.getProperty("model",DEFAULT_MODEL);
            if(!compatibleModel(model))model=DEFAULT_MODEL;
            return new ModelSettings("",model,model);
        }
        return defaults();
    }
    public static ModelSettings current(){
        try{return read(path(),anaCatPath());}catch(IOException|IllegalArgumentException ex){return defaults();}
    }
    /** Local key, environment, then read-only AnaCat fallback. An explicit saved empty key disables AnaCat fallback. */
    public static String credential(Path file,Path anaCat,String env)throws IOException{
        var settings=read(file,anaCat);
        if(!settings.key().isBlank())return settings.key();
        if(env!=null&&!env.isBlank())return env.strip();
        if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS)&&Files.isRegularFile(anaCat,LinkOption.NOFOLLOW_LINKS))
            return properties(anaCat).getProperty("key","").strip();
        return "";
    }
    public static String credential(){
        try{return credential(path(),anaCatPath(),System.getenv("OPENROUTER_API_KEY"));}catch(IOException|IllegalArgumentException ex){return "";}
    }
    public static String keySource(){
        try{
            var s=read(path(),anaCatPath());
            if(!s.key().isBlank())return "Dumbmachine local settings";
            String env=System.getenv("OPENROUTER_API_KEY");
            if(env!=null&&!env.isBlank())return "OPENROUTER_API_KEY environment";
            if(!credential().isBlank())return "AnaCat local settings (read-only fallback)";
            return "No API key configured";
        }catch(IOException|IllegalArgumentException ex){return "Settings unavailable; inspect Settings";}
    }
    public void write(Path file)throws IOException{
        Path dir=file.toAbsolutePath().getParent();Files.createDirectories(dir);
        Path temp=Files.getFileStore(dir).supportsFileAttributeView("posix")
            ?Files.createTempFile(dir,"model-",".tmp",PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))
            :Files.createTempFile(dir,"model-",".tmp");
        try{
            var p=new Properties();p.setProperty("key",key);p.setProperty("authorModel",authorModel);p.setProperty("oracleModel",oracleModel);
            try(var writer=Files.newBufferedWriter(temp,StandardCharsets.UTF_8)){p.store(writer,"Dumbmachine local model settings");}
            try{Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temp);}
    }
    @Override public String toString(){return "ModelSettings[authorModel="+authorModel+", oracleModel="+oracleModel+", keyConfigured="+!key.isBlank()+"]";}
}
