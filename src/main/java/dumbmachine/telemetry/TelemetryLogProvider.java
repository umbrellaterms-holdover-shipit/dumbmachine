package dumbmachine.telemetry;

import org.slf4j.ILoggerFactory;
import org.slf4j.IMarkerFactory;
import org.slf4j.spi.MDCAdapter;
import org.slf4j.Marker;
import org.slf4j.helpers.BasicMDCAdapter;
import org.slf4j.helpers.BasicMarkerFactory;
import org.slf4j.event.Level;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;
import org.slf4j.spi.SLF4JServiceProvider;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The process SLF4J provider (registered via META-INF/services): routes every library log record —
 * ArcadeDB index/scan warnings in particular — into the durable session journal as
 * {@code log.slf4j} events with logger name, level and throwable, and mirrors WARN/ERROR to the
 * real stderr so the console keeps showing problems. INFO is recorded, DEBUG is dropped (bounded).
 * Resolves the owner-reported "SLF4J reports no providers and NOP fallback", which silently ate
 * ArcadeDB's 179 MB Utterance-scan warnings before they reached any durable record.
 *
 * <p>Never logs through SLF4J itself (no recursion); records before {@link SessionTelemetry#start}
 * are mirrored to stderr only and then dropped with the rest of the bounded queue accounting.
 */
public final class TelemetryLogProvider implements SLF4JServiceProvider {
    private final Factory factory = new Factory();
    private final IMarkerFactory markerFactory = new BasicMarkerFactory();
    private final MDCAdapter mdcAdapter = new BasicMDCAdapter();

    @Override public ILoggerFactory getLoggerFactory() { return factory; }
    @Override public IMarkerFactory getMarkerFactory() { return markerFactory; }
    @Override public MDCAdapter getMDCAdapter() { return mdcAdapter; }
    @Override public String getRequestedApiVersion() { return "2.0.99"; }
    /** Recording self-configures per call (journal may start after provider load). */
    @Override public void initialize() {}

    static final class Factory implements ILoggerFactory {
        private final ConcurrentHashMap<String, TelemetryLogger> loggers = new ConcurrentHashMap<>();

        @Override public TelemetryLogger getLogger(String name) {
            return loggers.computeIfAbsent(name == null ? "NULL" : name, TelemetryLogger::new);
        }
    }

    static final class TelemetryLogger extends LegacyAbstractLogger {
        private TelemetryLogger(String name) {
            this.name = name;
        }

        @Override protected String getFullyQualifiedCallerName() { return name; }

        @Override protected void handleNormalizedLoggingCall(Level level, Marker marker, String pattern,
                                                            Object[] args, Throwable throwable) {
            String message = MessageFormatter.basicArrayFormat(pattern, args);
            if (level.ordinal() >= Level.WARN.ordinal())
                System.err.println("[" + level + "] " + name + ": " + SessionTelemetry.redact(message));
            SessionTelemetry.event("log.slf4j", Map.of("level", level.toString(), "logger", name,
                "message", message, "throwable",
                throwable == null ? "" : throwable.getClass().getName() + ": " + throwable.getMessage()));
            if (throwable != null && level.ordinal() >= Level.WARN.ordinal())
                SessionTelemetry.error("log.slf4j/" + name, throwable);
        }

        @Override public boolean isTraceEnabled() { return false; }
        @Override public boolean isDebugEnabled() { return false; }
        @Override public boolean isInfoEnabled() { return SessionTelemetry.path() != null; }
        @Override public boolean isWarnEnabled() { return true; }
        @Override public boolean isErrorEnabled() { return true; }
    }
}
