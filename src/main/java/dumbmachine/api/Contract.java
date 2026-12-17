package dumbmachine.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Shared contract constants and canonical content hashing. Identifiers are strings, never DB row ids. */
public final class Contract {
    public static final String VERSION="production/1.0";
    public static final int MAJOR_VERSION=1;
    public static final String DOMAIN_GRAMMAR_ENGLISH="dumbmachine/grammar-english";
    public static final String SCHEMA_TOKEN_SURFACE="dumbmachine/token-surface";
    public static final String SCHEMA_SCENE_CLAIMS="dumbmachine/scene-claims";
    public static final String SCHEMA_SOFTWARE_SOURCE="dumbmachine/software-source";
    public static final String NAMESPACE_ARTIFACTS="dumbmachine.artifact";
    public static final String NAMESPACE_SYSTEMS="dumbmachine.system";
    public static final String NAMESPACE_EVIDENCE="dumbmachine.evidence";
    private Contract(){}
    /** SHA-256 hex of canonical bytes. */
    public static String hash(String canonicalJson){
        try{
            var md=MessageDigest.getInstance("SHA-256");
            var bytes=md.digest(canonicalJson.getBytes(StandardCharsets.UTF_8));
            var out=new StringBuilder(bytes.length*2);
            for(byte b:bytes)out.append(String.format("%02x",b));
            return out.toString();
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    public static String hashOf(Object value){return hash(Canonical.write(value));}
    public static String randomId(String prefix){
        return prefix+"-"+java.util.UUID.randomUUID();
    }
    public static void requireVersion(String contractVersion){
        if(contractVersion==null||!contractVersion.startsWith("production/")||
           !contractVersion.startsWith("production/1"))
            throw new IllegalArgumentException("Unsupported contract version "+(contractVersion==null?"<none>":contractVersion));
    }
    /** Operation states and required transitions. */
    public static final class States{
        private States(){}
        public static final String QUEUED="QUEUED",RUNNING="RUNNING",PAUSED="PAUSED",COMPLETED="COMPLETED",
            REJECTED="REJECTED",BLOCKED="BLOCKED",CANCELLED="CANCELLED";
        public static final Set<String> ALL=Set.of(QUEUED,RUNNING,PAUSED,COMPLETED,REJECTED,BLOCKED,CANCELLED);
        public static final Set<String> TERMINAL=Set.of(COMPLETED,REJECTED,BLOCKED,CANCELLED);
    }
}
