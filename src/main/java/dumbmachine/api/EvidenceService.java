package dumbmachine.api;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Event-based evidence: observations are authoritative source events, independent of interpretation.
 *  Criteria, judgments and conclusions are separate append-only records; corrections supersede an
 *  exact earlier ref without deleting it. Category of these does not overload the legacy one-answer
 *  per-query cache. */
public final class EvidenceService {
    private final Connection c;
    public EvidenceService(Connection c){this.c=c;}

    public record Flink(String namespace,String eventId){}
    public record Event(Flink eventRef,List<Ref> subjectRefs,String eventKind,String payloadSchemaRef,
                        Object payload,String observedAt,String contextRef,List<Flink> provenanceRefs){
        public Event{
            subjectRefs=subjectRefs==null?List.of():List.copyOf(subjectRefs);
            provenanceRefs=provenanceRefs==null?List.of():List.copyOf(provenanceRefs);
            if(eventRef==null||eventKind==null||eventKind.isBlank()||payloadSchemaRef==null||payloadSchemaRef.isBlank()||payload==null)
                throw new IllegalArgumentException("Event requires identity, kind, schema and payload");
        }
        public Map<String,Object> canonical(){
            var m=new LinkedHashMap<String,Object>();
            m.put("eventRef",Map.of("sourceNamespace",eventRef.namespace,"eventId",eventRef.eventId));
            m.put("eventKind",eventKind);
            m.put("payloadSchemaRef",payloadSchemaRef);
            m.put("payload",payload);
            return m;
        }
    }
    public record Criterion(String identity,int version,String name,String kind,String descriptor){
        public Criterion{
            if(!Set.of("BINARY","NUMERIC","ORDINAL","STRUCTURED","QUALITATIVE").contains(kind))
                throw new IllegalArgumentException("Invalid criterion kind");
        }
    }
    public record Judgment(String judgmentRef,List<Ref> subjectRefs,String criterionRef,String evaluatorRef,
                           List<Flink> observationRefs,Object outcome,String status,String contextRef,String evaluatedAt,String supersedesRef){
        public Judgment{
            subjectRefs=subjectRefs==null?List.of():List.copyOf(subjectRefs);
            observationRefs=observationRefs==null?List.of():List.copyOf(observationRefs);
        }
    }
    public record Conclusion(String conclusionRef,List<Ref> subjectRefs,String policyRef,List<Flink> judgmentRefs,
                            List<Flink> observationRefs,String evidenceAsOf,Object result,String limitations){
        public Conclusion{
            subjectRefs=subjectRefs==null?List.of():List.copyOf(subjectRefs);
            judgmentRefs=judgmentRefs==null?List.of():List.copyOf(judgmentRefs);
            observationRefs=observationRefs==null?List.of():List.copyOf(observationRefs);
        }
    }

    /** Idempotent intake: same source event id is a no-op; same id with a different payload is an integrity conflict. */
    public boolean recordEvent(Event event)throws SQLException{
        String hash=Contract.hashOf(event.canonical());
        String subjectRefs=Canonical.write(event.subjectRefs().stream().map(Ref::toMap).toList());
        String payload=Canonical.write(event.payload());
        String provenance=Canonical.write(event.provenanceRefs().stream().map(f->Map.of("namespace",f.namespace,"eventId",f.eventId)).toList());
        return Sql.transaction(c,()->{
            int inserted=Sql.update(c,"INSERT INTO evidence_events(event_source,event_id,subject_refs,event_kind,payload_schema_ref,payload,observed_at,provenance_refs,context_ref,supersedes_source,supersedes_event,content_hash) VALUES(?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(event_source,event_id) DO NOTHING",
                event.eventRef().namespace,event.eventRef().eventId,subjectRefs,event.eventKind(),event.payloadSchemaRef(),payload,
                event.observedAt(),provenance,event.contextRef(),null,null,hash);
            if(inserted==0){
                var existing=hash(event.eventRef().namespace,event.eventRef().eventId);
                if(!existing.equals(hash))throw new IllegalStateException("Event identity integrity conflict: "+event.eventRef().namespace+":"+event.eventRef().eventId);
                return false;
            }
            return true;
        });
    }
    private String hash(String source,String eventId)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT content_hash FROM evidence_events WHERE event_source=? AND event_id=?",source,eventId);var r=p.executeQuery()){
            return r.next()?r.getString(1):null;
        }
    }
    /** External evidence intake (contract submitObservation): idempotent; no allowance is consumed. */
    public boolean submitObservation(Event event)throws SQLException{return recordEvent(event);}

    public void addCriterion(Criterion criterion)throws SQLException{
        Sql.transaction(c,()->{
            Sql.update(c,"INSERT OR IGNORE INTO evaluation_criteria(identity,version,name,kind,descriptor) VALUES(?,?,?,?,?)",
                criterion.identity(),criterion.version(),criterion.name(),criterion.kind(),criterion.descriptor());
            return null;
        });
    }
    public List<Criterion> criteria()throws SQLException{
        var out=new ArrayList<Criterion>();
        try(var p=c.prepareStatement("SELECT identity,version,name,kind,descriptor FROM evaluation_criteria ORDER BY identity");var r=p.executeQuery()){
            while(r.next())out.add(new Criterion(r.getString(1),r.getInt(2),r.getString(3),r.getString(4),r.getString(5)));
        }
        return List.copyOf(out);
    }
    public void addJudgment(Judgment judgment)throws SQLException{
        if(judgment.judgmentRef().isBlank())throw new IllegalArgumentException("judgmentRef required");
        Sql.transaction(c,()->{
            Sql.update(c,"INSERT INTO evidence_judgments(judgment_ref,subject_refs,criterion_ref,evaluator_ref,observation_refs,outcome,status,context_ref,evaluated_at,supersedes_ref) VALUES(?,?,?,?,?,?,?,?,?,?) ON CONFLICT(judgment_ref) DO NOTHING",
                judgment.judgmentRef(),refsJson(judgment.subjectRefs()),judgment.criterionRef(),judgment.evaluatorRef(),
                flinksJson(judgment.observationRefs()),Canonical.write(judgment.outcome()),judgment.status(),judgment.contextRef(),
                judgment.evaluatedAt(),judgment.supersedesRef());
            return null;
        });
    }
    public List<Judgment> judgmentsFor(long grammarVersion,Ref subject)throws SQLException{
        var out=new ArrayList<Judgment>();
        String subjectJson=Canonical.write(subject.toMap());
        try(var p=Sql.prepare(c,"SELECT judgment_ref,subject_refs,criterion_ref,evaluator_ref,observation_refs,outcome,status,context_ref,evaluated_at,supersedes_ref FROM evidence_judgments WHERE subject_refs LIKE ? ORDER BY id", "%"+subjectJson+"%");var r=p.executeQuery()){
            while(r.next())out.add(new Judgment(r.getString(1),parseRefs(r.getString(2)),r.getString(3),r.getString(4),parseFlinks(r.getString(5)),dumbmachine.oracle.Json.parse(r.getString(6)),r.getString(7),r.getString(8),r.getString(9),r.getString(10)));
        }
        return List.copyOf(out);
    }
    public void addConclusion(Conclusion conclusion)throws SQLException{
        if(conclusion.conclusionRef().isBlank()||conclusion.policyRef().isBlank())throw new IllegalArgumentException("Conclusion requires ref and policy");
        Sql.transaction(c,()->{
            Sql.update(c,"INSERT INTO evidence_conclusions(conclusion_ref,subject_refs,policy_ref,judgment_refs,observation_refs,evidence_as_of,result,limitations) VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(conclusion_ref) DO NOTHING",
                conclusion.conclusionRef(),refsJson(conclusion.subjectRefs()),conclusion.policyRef(),flinksJson(conclusion.judgmentRefs()),
                flinksJson(conclusion.observationRefs()),conclusion.evidenceAsOf(),Canonical.write(conclusion.result()),conclusion.limitations());
            return null;
        });
    }
    public List<Conclusion> conclusionsFor(Ref subject)throws SQLException{
        var out=new ArrayList<Conclusion>();
        String subjectJson=Canonical.write(subject.toMap());
        try(var p=Sql.prepare(c,"SELECT conclusion_ref,subject_refs,policy_ref,judgment_refs,observation_refs,evidence_as_of,result,limitations FROM evidence_conclusions WHERE subject_refs LIKE ? ORDER BY id","%"+subjectJson+"%");var r=p.executeQuery()){
            while(r.next())out.add(new Conclusion(r.getString(1),parseRefs(r.getString(2)),r.getString(3),parseFlinks(r.getString(4)),parseFlinks(r.getString(5)),r.getString(6),dumbmachine.oracle.Json.parse(r.getString(7)),r.getString(8)));
        }
        return List.copyOf(out);
    }
    private static String refsJson(List<Ref> refs){return Canonical.write(refs.stream().map(Ref::toMap).toList());}
    private static String flinksJson(List<Flink> refs){return Canonical.write(refs.stream().map(f->Map.of("namespace",f.namespace,"eventId",f.eventId)).toList());}
    private static List<Ref> parseRefs(String json){
        var out=new ArrayList<Ref>();
        if(json==null||json.isBlank())return List.of();
        for(Object x:(List<?>)dumbmachine.oracle.Json.parse(json))if(x instanceof Map<?,?> m)out.add(Ref.parse(m));
        return out;
    }
    public static List<Flink> parseFlinks(String json){
        var out=new ArrayList<Flink>();
        if(json==null||json.isBlank())return List.of();
        for(Object x:(List<?>)dumbmachine.oracle.Json.parse(json))if(x instanceof Map<?,?> m)
            out.add(new Flink(dumbmachine.oracle.Json.text(m.get("namespace")),dumbmachine.oracle.Json.text(m.get("eventId"))));
        return out;
    }
}
