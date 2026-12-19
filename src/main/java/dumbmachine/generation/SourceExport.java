package dumbmachine.generation;

import dumbmachine.persistence.Sql;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.regex.Pattern;

/** Exact source output for the common machine (spec §6, Gate E): a generated surface is exported
 *  only from its persisted derivation — position-keyed children rebuilt recursively to the exact
 *  literal-leaf material — never from a token join or a manifest. The exported bytes must equal the
 *  generated surface byte-for-byte, or the export fails instead of silently diverging. */
public final class SourceExport {
    private SourceExport(){}

    private static final Pattern CLASS_NAME=Pattern.compile(
        "\\b(?:public\\s+|protected\\s+|private\\s+)?(?:static\\s+|final\\s+|abstract\\s+|strictfp\\s+)?(?:class|interface|enum)\\s+([A-Za-z_$][A-Za-z0-9_$]*)");
    private static final Pattern SAFE_NAME=Pattern.compile("[A-Za-z_][A-Za-z0-9_.-]{0,119}");

    /** Byte-for-byte exact material of a persisted derivation: literal leaves are the literal
     *  fragments' surfaces (exact slice material), slot leaves recurse into their child
     *  derivation (the composed child's own material), in position order. */
    public static String reconstruct(Connection c,long derivation)throws SQLException{
        if(Sql.number(c,"SELECT COUNT(*) FROM derivations WHERE id=?",derivation)!=1)
            throw new SQLException("Unknown derivation "+derivation);
        var sb=new StringBuilder();
        try(var p=Sql.prepare(c,"SELECT child_fragment_id,child_derivation_id FROM derivation_children WHERE derivation_id=? ORDER BY position",derivation);var r=p.executeQuery()){
            while(r.next()){
                if(r.getObject(2)!=null)sb.append(reconstruct(c,r.getLong(2)));
                else sb.append(Sql.string(c,"SELECT surface FROM fragments WHERE id=?",r.getLong(1)));
            }
        }
        return sb.toString();
    }

    /** A safe default file name: the declared class/interface/enum name, else a fixed fallback. */
    public static String fileName(String surface){
        if(surface!=null){
            var m=CLASS_NAME.matcher(surface);
            if(m.find())return m.group(1)+".java";
        }
        return "GeneratedOutput.java";
    }

    /** Export the exact reconstructed bytes to {@code dir/fileName}. When a generated surface is
     *  supplied, the reconstructed material must equal it byte-for-byte. Rejects unsafe names. */
    public static Path write(Connection c,Path dir,String fileName,long derivation,String expectedSurface)throws IOException,SQLException{
        if(dir==null||fileName==null||!SAFE_NAME.matcher(fileName).matches()||fileName.endsWith("."))
            throw new IllegalArgumentException("Unsafe export file name: "+fileName);
        String material=reconstruct(c,derivation);
        if(expectedSurface!=null&&!material.equals(expectedSurface))
            throw new IllegalStateException("Derivation does not reproduce the generated surface");
        byte[] bytes=material.getBytes(StandardCharsets.UTF_8);
        if(bytes.length==0)throw new IllegalStateException("Refusing to export an empty source file");
        if(bytes.length>4*1024*1024)throw new IllegalStateException("Export exceeds the source output bound");
        Files.createDirectories(dir);
        Path target=dir.resolve(fileName).normalize();
        if(!target.startsWith(dir.normalize()))throw new IllegalArgumentException("Export escapes the chosen directory");
        Files.write(target,bytes);
        return target;
    }
}
