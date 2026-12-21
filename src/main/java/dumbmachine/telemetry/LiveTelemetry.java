package dumbmachine.telemetry;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Shared structured live telemetry (REAL_CORPUS_ACCEPTANCE P0/P1): one process-wide, thread-safe
 * in-memory snapshot of WHAT the machine is doing right now, written by the learning stages and
 * read by BOTH the live UI (independent 1 s poller on its own executor) and the JSONL export —
 * never string-parsed from progress lines, never mock metrics.
 *
 * <p><b>Balanced stage spans.</b> {@code stageBegin/Progress/End} track the current stage with an
 * explicit outcome ({@code ok|failed|cancelled}); beginning a new stage auto-closes the previous
 * one, so spans stay balanced even across abrupt stage switches. Stage age, last-progress age and
 * a stall suspicion flag are derived, not asserted.
 *
 * <p><b>Typed counters.</b> Monotonic counters keyed by dotted names (bootstrap scanned/created/
 * skipped, sweep judged/valid/invalid, author opened/promoted/rejected/composed, cycle counts,
 * SQL statement/transaction totals, provider attempts). The snapshot copies them atomically-ish
 * (one consistent-enough read for a live label; exports use the JSONL events as the exact record).
 *
 * <p><b>Independent heartbeat.</b> {@link #start()} launches one daemon scheduler ticking at
 * 1 s: it emits a {@code telemetry.heartbeat} JSONL event (stage ages, stall suspicion, bounded
 * runtime figures) and refreshes the snapshot ages — completely independent of the coordinator's
 * worker executor, so a starved or blocked coordinator is itself visible in telemetry.
 */
public final class LiveTelemetry {
    private LiveTelemetry(){}

    public static final String OK="ok", FAILED="failed", CANCELLED="cancelled";

    /** Immutable view for the live UI. Ages are computed at snapshot() time. */
    public record Snapshot(String runId, String runState, long runStartNanos,
                           String stage, String stageDetail, long stageStartNanos, long stageLastProgressNanos,
                           long nowNanos, boolean stallSuspected, String stallDetail,
                           Map<String,Long> counters, List<String> recentStages) {
        public long stageAgeMs(){return stageStartNanos<=0?0:(nowNanos-stageStartNanos)/1_000_000;}
        public long lastProgressAgeMs(){return stageLastProgressNanos<=0?0:(nowNanos-stageLastProgressNanos)/1_000_000;}
        public long runElapsedMs(){return runStartNanos<=0?0:(nowNanos-runStartNanos)/1_000_000;}
    }

    private static final AtomicReference<String> RUN_ID=new AtomicReference<>("—");
    private static final AtomicReference<String> RUN_STATE=new AtomicReference<>("idle");
    private static final AtomicLong RUN_START=new AtomicLong();
    private static final AtomicReference<String> STAGE=new AtomicReference<>("—");
    private static final AtomicReference<String> STAGE_DETAIL=new AtomicReference<>("");
    private static final AtomicLong STAGE_START=new AtomicLong();
    private static final AtomicLong STAGE_PROGRESS=new AtomicLong();
    private static final ConcurrentMap<String,AtomicLong> COUNTERS=new ConcurrentHashMap<>();
    private static final ConcurrentMap<String,Long> STAGE_STARTED_MS=new ConcurrentHashMap<>();
    private static final BlockingDeque<String> RECENT=new LinkedBlockingDeque<>(12);
    /** Milliseconds of stage age without progress before the heartbeat flags a stall. */
    private static final long STALL_AFTER_MS=45_000;

    // ---- run lifecycle ----
    public static void runBegin(String runId,Map<String,?> settings){
        RUN_ID.set(runId);RUN_STATE.set("running");
        RUN_START.set(System.nanoTime());
        SessionTelemetry.event("run.begin",withRun(settings));
    }
    public static void runState(String state,String reason){
        RUN_STATE.set(state);
        SessionTelemetry.event("run.state",withRun(Map.of("state",state,"reason",Objects.toString(reason,""))));
    }
    public static void runEnd(String outcome,String reason){
        RUN_STATE.set(outcome);
        closeStage(outcome,"run "+outcome);
        SessionTelemetry.event("run.end",withRun(Map.of("outcome",outcome,"reason",Objects.toString(reason,""))));
        RUN_START.set(0);
        STAGE.set("—");STAGE_DETAIL.set("");STAGE_START.set(0);STAGE_PROGRESS.set(0);
    }

    // ---- balanced stage spans ----
    public static void stageBegin(String name,String detail){
        long now=System.nanoTime();
        closeStage(OK,"superseded by "+name);
        STAGE.set(name);STAGE_DETAIL.set(Objects.toString(detail,""));
        STAGE_START.set(now);STAGE_PROGRESS.set(now);
        STAGE_STARTED_MS.put(name,System.currentTimeMillis());
        SessionTelemetry.event("stage.begin",withRun(Map.of("stage",name,"detail",Objects.toString(detail,""))));
    }
    public static void stageProgress(String name,String detail){
        long now=System.nanoTime();
        if(!name.equals(STAGE.get())){stageBegin(name,detail);return;}
        STAGE_DETAIL.set(Objects.toString(detail,""));
        STAGE_PROGRESS.set(now);
        SessionTelemetry.event("stage.progress",withRun(Map.of("stage",name,"detail",Objects.toString(detail,""),
            "stageAgeMs",stageAgeMs())));
    }
    public static void stageEnd(String outcome,String detail){
        closeStage(outcome,detail);
    }
    private static void closeStage(String outcome,String detail){
        String name=STAGE.get();
        if(name==null||name.equals("—"))return;
        long start=STAGE_STARTED_MS.getOrDefault(name,0L);
        long durationMs=start<=0?0:System.currentTimeMillis()-start;
        SessionTelemetry.event("stage.end",withRun(Map.of("stage",name,"outcome",outcome,
            "detail",Objects.toString(detail,""),"durationMs",durationMs)));
        String line=name+" "+outcome+" · "+(durationMs/1000)+"s"+(detail==null||detail.isBlank()?"":" · "+detail);
        while(!RECENT.offerLast(line)){RECENT.pollFirst();}
        STAGE.set("—");STAGE_DETAIL.set("");STAGE_START.set(0);STAGE_PROGRESS.set(0);
    }
    private static long stageAgeMs(){
        long start=STAGE_START.get();
        return start<=0?0:(System.nanoTime()-start)/1_000_000;
    }

    // ---- typed counters ----
    public static void count(String key,long delta){
        if(delta==0)return;
        COUNTERS.computeIfAbsent(key,k->new AtomicLong()).addAndGet(delta);
    }
    public static void count(String key){count(key,1);}
    /** Absolute gauge set (e.g. current head id) — distinct from monotonic counters. */
    public static void setCounter(String key,long value){
        COUNTERS.computeIfAbsent(key,k->new AtomicLong()).set(value);
    }
    public static long counter(String key){
        var v=COUNTERS.get(key);return v==null?0:v.get();
    }
    /** Convenience: bump the counter AND emit a JSONL event carrying the new value. */
    public static void countEvent(String key,long delta,Map<String,?> extra){
        count(key,delta);
        var data=new LinkedHashMap<String,Object>();
        if(extra!=null)data.putAll(extra);
        data.put("counter",key);data.put("value",counter(key));
        SessionTelemetry.event("counter",withRun(data));
    }

    /** Wrap a coordinator StageLog so every stage line also drives the balanced live spans. */
    public static dumbmachine.learning.LearningCoordinator.StageLog instrumented(
            dumbmachine.learning.LearningCoordinator.StageLog delegate){
        return (stage,detail)->{stageProgress(stage,detail);delegate.log(stage,detail);};
    }

    // ---- snapshot for the live UI ----
    public static Snapshot snapshot(){
        long now=System.nanoTime();
        String stage=STAGE.get();
        long stageStart=STAGE_START.get(),progress=STAGE_PROGRESS.get();
        long stageAge=stageStart<=0?0:(now-stageStart)/1_000_000;
        long progressAge=progress<=0?0:(now-progress)/1_000_000;
        boolean stalled=stageStart>0&&stageAge>STALL_AFTER_MS&&progressAge>STALL_AFTER_MS;
        String stallDetail=null;
        if(stalled){
            var active=new ArrayList<String>();
            for(var t:Thread.getAllStackTraces().keySet()){
                if(active.size()>=8)break;
                if(!t.isAlive()||t.isDaemon())continue;
                active.add(t.getName()+":"+t.getState());
            }
            stallDetail="stage '"+stage+"' age "+stageAge/1000+"s, last progress "+progressAge/1000+"s; threads: "+String.join(", ",active);
        }
        var counters=new LinkedHashMap<String,Long>();
        COUNTERS.forEach((k,v)->counters.put(k,v.get()));
        var recent=new ArrayList<String>();RECENT.descendingIterator().forEachRemaining(recent::add);
        long runStart=RUN_START.get();
        return new Snapshot(RUN_ID.get(),RUN_STATE.get(),runStart,
            stage,STAGE_DETAIL.get(),stageStart,progress,now,stalled,stallDetail,
            Collections.unmodifiableMap(counters),Collections.unmodifiableList(recent));
    }

    // ---- independent heartbeat (never on the coordinator executor) ----
    private static final ScheduledExecutorService HEARTBEAT=
        Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"live-telemetry-heartbeat");t.setDaemon(true);return t;});
    private static final AtomicLong LAST_HEARTBEAT_MS=new AtomicLong();
    private static final AtomicBoolean TICKING=new AtomicBoolean(false);
    private static volatile ScheduledFuture<?> heartbeatFuture;

    /** Start the 1 s heartbeat. IDEMPOTENT and restart-safe (STARTUP_RELIABILITY): repeated
     *  start() calls (every coordinator run) schedule nothing new; stop() cancels the ticking
     *  only, so a later start() resumes it on the same daemon executor. Emits only when a
     *  session journal exists. */
    public static synchronized void start(){
        if(!TICKING.compareAndSet(false,true))return;
        heartbeatFuture=HEARTBEAT.scheduleAtFixedRate(LiveTelemetry::beat,1,1,TimeUnit.SECONDS);
    }
    /** Cancel the heartbeat ticking (clean application shutdown); the daemon executor stays
     *  reusable so tests/relaunches in one JVM can start() again. */
    public static synchronized void stop(){
        if(!TICKING.compareAndSet(true,false))return;
        if(heartbeatFuture!=null)heartbeatFuture.cancel(false);
        heartbeatFuture=null;
    }
    private static void beat(){
        if(SessionTelemetry.path()==null)return;
        long now=System.currentTimeMillis();
        if(now-LAST_HEARTBEAT_MS.get()<900)return; // reentrancy guard
        LAST_HEARTBEAT_MS.set(now);
        try{
            var s=snapshot();
            var r=Runtime.getRuntime();
            var data=new LinkedHashMap<String,Object>();
            data.put("runId",s.runId());data.put("runState",s.runState());
            data.put("stage",s.stage());data.put("stageAgeMs",s.stageAgeMs());
            data.put("lastProgressAgeMs",s.lastProgressAgeMs());data.put("runElapsedMs",s.runElapsedMs());
            data.put("stallSuspected",s.stallSuspected());
            if(s.stallSuspected())data.put("stallDetail",s.stallDetail());
            data.put("counters",s.counters());
            data.put("heapUsedBytes",r.totalMemory()-r.freeMemory());
            data.put("threads",java.lang.management.ManagementFactory.getThreadMXBean().getThreadCount());
            SessionTelemetry.event("telemetry.heartbeat",data);
        }catch(Throwable ignored){/* the heartbeat must never die */}
    }

    private static Map<String,Object> withRun(Map<String,?> extra){
        var data=new LinkedHashMap<String,Object>();
        data.put("runId",RUN_ID.get());
        if(extra!=null)data.putAll(extra);
        return data;
    }
}
