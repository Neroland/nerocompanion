package za.co.neroland.nerocompanion.telemetry;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;

import io.sentry.Breadcrumb;
import io.sentry.IScopes;
import io.sentry.ITransaction;
import io.sentry.Scope;
import io.sentry.Scopes;
import io.sentry.SentryClient;
import io.sentry.SentryEvent;
import io.sentry.SentryLevel;
import io.sentry.SentryOptions;
import io.sentry.SpanStatus;
import io.sentry.UncaughtExceptionHandlerIntegration;
import io.sentry.protocol.Message;
import io.sentry.protocol.SentryException;
import io.sentry.protocol.SentryStackFrame;
import io.sentry.protocol.SentryStackTrace;

import za.co.neroland.nerolandcore.telemetry.RegistrationKnockOn;
import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.platform.Services;

/**
 * Crash/error reporting for NeroCompanion via Sentry (EU ingest), built to satisfy both the
 * CurseForge moderation rule (external analytics must be disclosed and opt-out-able) and
 * POPIA/GDPR data-minimisation:
 *
 * <ul>
 *   <li><b>Opt-out:</b> gated on {@code telemetryEnabled} in {@link NeroCompanionConfig} (default ON,
 *       disclosed). Set it false to stop reporting (takes effect on restart).</li>
 *   <li><b>NeroCompanion errors only:</b> {@code beforeSend} drops any event whose stack trace does
 *       not touch {@code za.co.neroland.nerocompanion}.</li>
 *   <li><b>No personal data:</b> {@code sendDefaultPii=false} (no IP), no server/host name, no user
 *       identity, no player names/UUIDs, and OS-account
 *       names are scrubbed from file paths. Remaining payload: stack trace,
 *       mod/MC/loader/OS/Java versions.</li>
 *   <li><b>Bounded volume:</b> per-session de-duplication plus a hard cap of
 *       {@value #MAX_EVENTS_PER_SESSION} events per game session.</li>
 * </ul>
 *
 * <p>{@link #init()} is called once per loader at bootstrap (from {@code NeroCompanionCommon.init()},
 * right after the config schema is registered) and reads loader facts through
 * {@link Services#PLATFORM}.
 */
public final class NeroCompanionTelemetry {

    /**
     * ============================ THE UNCONFIGURED-BUILD GUARD ============================
     * While {@link #DSN} equals this literal, every entry point below is a hard no-op:
     * {@link #init()} returns before touching the Sentry SDK, so <b>nothing is ever sent
     * anywhere</b> and no network connection is opened, regardless of the {@code telemetryEnabled}
     * config value.
     *
     * <p>NeroCompanion uses a configured public DSN. <b>Do not remove the guard</b>: it is what keeps a fork, a stripped
     * build or a half-configured branch silent instead of crashing on SDK init or reporting into
     * somebody else's project.
     * ===================================================================================
     */
    private static final String PLACEHOLDER_DSN = "https://REPLACE-ME@sentry.invalid/0";

    /**
     * Sentry DSN (a public client key, write-only ingest, safe to ship in the jar). It grants
     * permission to SEND events and nothing else: it cannot read issues, and it identifies the
     * NeroCompanion project, never a player. Opt-out via {@code telemetryEnabled=false} in
     * {@code config/nerocompanion.properties}; see PRIVACY.md for the full disclosure.
     */
    private static final String DSN = "https://fdf0bafe53e0f909f67575ae228752c2@o4511183823241216.ingest.de.sentry.io/4512352148062288";

    /** Stack traces must contain this package for an event to be sent. */
    private static final String PACKAGE_MARKER = "za.co.neroland.nerocompanion";

    /** Hard cap on events per game session (data minimisation + noise control). */
    private static final int MAX_EVENTS_PER_SESSION = 10;

    /** Cap on how many mod ids are attached as crash context (payload bound). */
    private static final int MAX_MODS_REPORTED = 300;

    /** Masks OS-account names in Windows/macOS/Linux home-directory paths. */
    private static final Pattern USER_PATH =
            Pattern.compile("(?i)(?:[A-Z]:)?[/\\\\](?:Users|home)[/\\\\][^/\\\\\\s:;,'\"]+");

    /** Any UUID (player, companion, entity). */
    private static final Pattern UUID_TEXT = Pattern.compile(
            "(?i)\\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\b");
    /** Vanilla {@code Entity.toString()}: {@code ServerPlayer['Steve'/12, ...]}. */
    private static final Pattern QUOTED_ENTITY_NAME = Pattern.compile("\\['[^']*'");
    /** Record / toString fields that hold a player-written name or an owner. */
    private static final Pattern NAMED_FIELD = Pattern.compile(
            "(?i)\\b(name|names|owner|ownerId|owner_id|player|playerName|profile)=(?:Optional\\[[^\\]]*\\]|[^,\\]\\)}\\s]+)");
    /** {@code BlockPos{x=1, y=2, z=3}} and {@code MutableBlockPos{...}}. */
    private static final Pattern BLOCK_POS = Pattern.compile("(?:Mutable)?BlockPos\\{[^}]*\\}");
    /** {@code ServerLevel[world]}, {@code ResourceKey[minecraft:dimension / minecraft:overworld]}, {@code l='...'}. */
    private static final Pattern LEVEL_KEY = Pattern.compile(
            "ServerLevel\\[[^\\]]*\\]|ClientLevel\\[[^\\]]*\\]|ResourceKey\\[[^\\]]*\\]|l='[^']*'");
    /** {@code dimension=minecraft:overworld}, {@code dim=...}, {@code level=...}. */
    private static final Pattern DIMENSION_FIELD = Pattern.compile(
            "(?i)\\b(dimension|dim|level|world)=[^,\\]\\)}\\s]+");
    /** {@code x=1.50}, {@code y: 64}, {@code pos=...}. */
    private static final Pattern COORD_FIELD = Pattern.compile(
            "(?i)\\b(x|y|z|pos|position|at|home|lastKnown)\\s*[=:]\\s*-?\\d+(?:\\.\\d+)?(?:[eE]-?\\d+)?");
    /** {@code (1.5, 64.0, -3.25)} - a Vec3 or a position triple. */
    private static final Pattern COORD_TRIPLE = Pattern.compile(
            "\\(\\s*-?\\d+(?:\\.\\d+)?\\s*,\\s*-?\\d+(?:\\.\\d+)?\\s*,\\s*-?\\d+(?:\\.\\d+)?\\s*\\)");

    private static volatile boolean active;
    /**
     * NeroCompanion's own Sentry scopes, never the global hub: every Nero mod embeds the same un-relocated Sentry jar,
     * so a global init from any mod would replace (and filter away) the others' reports. Null until start() succeeds.
     */
    private static volatile IScopes scopes;
    /** Chains to the previous default handler; process lifetime, never closed. */
    private static UncaughtExceptionHandlerIntegration uncaughtHandler;
    private static final AtomicInteger eventsSent = new AtomicInteger();
    private static final Set<String> seenFingerprints = ConcurrentHashMap.newKeySet();
    private static SentryLogAppender appender;

    private NeroCompanionTelemetry() {
    }

    /**
     * True while the shipped DSN is the placeholder, in which
     * case telemetry stays wired but inert.
     */
    private static boolean dsnIsPlaceholder() {
        return PLACEHOLDER_DSN.equals(DSN);
    }

    /**
     * Called once per loader at bootstrap. Starts reporting iff a real DSN is configured AND the
     * player has not opted out ({@code telemetryEnabled=true}, the default). Dev (IDE) runs ALSO
     * report — so the developer can test error reporting end to end — but they are tagged
     * {@code environment=development} / {@code build=development} so they are trivially filtered
     * out of production metrics.
     */
    public static void init() {
        if (dsnIsPlaceholder()) {
            // No Sentry project configured: stay completely inert. Logged once at DEBUG so a
            // developer can see why no events arrive, without nagging players.
            NeroCompanionCommon.LOGGER.debug(
                    "[NeroCompanion] Telemetry inert - no Sentry DSN configured in this build.");
            return;
        }
        if (!NeroCompanionConfig.isTelemetryEnabled()) {
            return;
        }
        start();
    }

    /**
     * Fires a single synthetic Sentry event to confirm end-to-end reporting on a real (production)
     * jar. The exception originates in NeroCompanion code so it passes the package-only
     * {@code beforeSend} filter; the per-session de-dup means repeat calls in one session collapse
     * to one event (restart to test again).
     *
     * @return {@code true} if telemetry is active and the event was dispatched
     */
    public static boolean sendTestEvent(String origin) {
        if (!active) {
            return false;
        }
        capture(new IllegalStateException(
                "NeroCompanion Sentry test (" + origin + ") — synthetic event, safe to ignore"));
        return true;
    }

    private static synchronized void start() {
        if (active) {
            return;
        }
        String modVersion = Services.PLATFORM.getModVersion();
        boolean dev = Services.PLATFORM.isDevelopmentEnvironment();
        SentryOptions options = new SentryOptions();
        options.setDsn(DSN);
        options.setRelease("nerocompanion@" + modVersion);
        // Dev/IDE runs report under a dedicated environment so they never mix with real releases.
        options.setEnvironment(dev ? "development" : environmentOf(modVersion));
        // POPIA/GDPR: never store the sender's IP address or identity.
        options.setSendDefaultPii(false);
        // The machine's hostname is identifying; never attach it.
        options.setAttachServerName(false);
        options.setEnableUncaughtExceptionHandler(true);
        // Release health: session lifecycle managed manually (started below, ended on JVM
        // shutdown). The session id is random per launch and is NOT linked across sessions.
        options.setEnableAutoSessionTracking(false);
        // Performance: sample a small fraction of traced operations. Timing data only — no
        // personal data in a transaction.
        options.setTracesSampleRate(0.05D);
        options.setBeforeSend((event, hint) -> ForeignMixinFailure.matches(event)
                || RegistrationKnockOn.matches(event.getThrowable()) ? null : filterAndScrub(event));
        // Our own client and scopes (no global init), so other mods' telemetry is untouched.
        options.setEnableShutdownHook(false);
        IScopes own = isolatedScopes(options, "nerocompanion");
        scopes = own;
        own.configureScope(scope -> {
            scope.setTag("loader", Services.PLATFORM.getPlatformName().toLowerCase(Locale.ROOT));
            scope.setTag("mc_side", Services.PLATFORM.isClient() ? "client" : "dedicated_server");
            scope.setTag("build", dev ? "development" : "production");
            scope.setTag("mc_version", minecraftVersion());
            // Loaded-mod list (public manifest ids + versions only) for mod-conflict triage.
            try {
                List<String> mods = Services.PLATFORM.getLoadedModIds();
                if (mods != null && !mods.isEmpty()) {
                    if (mods.size() > MAX_MODS_REPORTED) {
                        mods = mods.subList(0, MAX_MODS_REPORTED);
                    }
                    scope.setTag("mod_count", Integer.toString(mods.size()));
                    java.util.Map<String, Object> modContext = new java.util.HashMap<>();
                    modContext.put("count", mods.size());
                    modContext.put("ids", mods);
                    scope.setContexts("loaded_mods", modContext);
                }
            } catch (RuntimeException | LinkageError e) {
                // Mod list not available this early — skip it; the rest of the report is unaffected.
            }
        });
        // Manual release-health session for this play session; closed on a clean JVM shutdown.
        own.startSession();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                own.endSession();
                own.flush(2000L);
            } catch (RuntimeException ignored) {
                // best-effort flush on shutdown
            }
        }, "nerocompanion-sentry-shutdown"));
        if (appender == null) {
            appender = new SentryLogAppender();
            appender.start();
            ((org.apache.logging.log4j.core.Logger) LogManager.getRootLogger()).addAppender(appender);
        }
        active = true;
        NeroCompanionCommon.LOGGER.info(
                "[NeroCompanion] Telemetry enabled (anonymous error reports, EU servers; opt out via "
                        + "telemetryEnabled=false in config/nerocompanion.properties).");
    }

    /**
     * Builds NeroCompanion's own client and scopes from {@code options} (what a global init would do, without
     * touching the shared hub) and registers an uncaught-exception handler that chains to the previous one.
     */
    static IScopes isolatedScopes(SentryOptions options, String creator) {
        options.activate();
        Scopes own = new Scopes(new Scope(options), new Scope(options), new Scope(options), creator);
        own.bindClient(new SentryClient(options));
        if (options.isEnableUncaughtExceptionHandler()) {
            uncaughtHandler = new UncaughtExceptionHandlerIntegration();
            uncaughtHandler.register(own, options);
        }
        return own;
    }

    /**
     * Drops a lightweight, non-identifying breadcrumb onto the current scope — a trail of what the
     * mod was doing that rides along with the next error report. No-op when telemetry is off. The
     * message is scrubbed of OS-account paths exactly like every other payload, and must never be
     * given player names, UUIDs or any other player data.
     */
    public static void breadcrumb(String category, String message) {
        if (!active) {
            return;
        }
        Breadcrumb crumb = new Breadcrumb();
        crumb.setType("default");
        crumb.setCategory(category);
        crumb.setLevel(SentryLevel.INFO);
        crumb.setMessage(scrub(message));
        IScopes s = scopes;
        if (s != null) {
            s.addBreadcrumb(crumb);
        }
    }

    /**
     * Times a unit of work as a sampled Sentry transaction (performance tracing). Returns the body's
     * value. When telemetry is off the body simply runs untraced, so call sites stay branch-free.
     * Only timing + operation name are recorded — never personal data.
     */
    public static <T> T trace(String operation, String name, java.util.function.Supplier<T> body) {
        IScopes s = scopes;
        if (!active || s == null) {
            return body.get();
        }
        ITransaction tx = s.startTransaction(name, operation);
        try {
            return body.get();
        } catch (RuntimeException | Error e) {
            tx.setThrowable(e);
            tx.setStatus(SpanStatus.INTERNAL_ERROR);
            throw e;
        } finally {
            tx.finish();
        }
    }

    /** {@link #trace(String, String, java.util.function.Supplier)} for a body with no return value. */
    public static void trace(String operation, String name, Runnable body) {
        trace(operation, name, () -> {
            body.run();
            return null;
        });
    }

    /**
     * The running Minecraft version, read from the loader's mod list (where "minecraft" is always
     * present) so we stay off version-specific vanilla version APIs. "unknown" if unavailable.
     */
    private static String minecraftVersion() {
        try {
            for (String mod : Services.PLATFORM.getLoadedModIds()) {
                if (mod.startsWith("minecraft ")) {
                    return mod.substring("minecraft ".length());
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // fall through to unknown
        }
        return "unknown";
    }

    /** Maps the mod version's release channel to a Sentry environment. */
    private static String environmentOf(String version) {
        String v = version.toLowerCase(Locale.ROOT);
        if (v.contains("-alpha")) {
            return "alpha";
        }
        if (v.contains("-beta")) {
            return "beta";
        }
        return "production";
    }

    static boolean isActive() {
        return active;
    }

    /** Most throwables {@link #touchesNeroCompanion} inspects; a cause/suppressed graph can be cyclic or very wide. */
    static final int MAX_THROWABLES = 64;

    /**
     * True if any frame of the throwable (or its causes/suppressed) is NeroCompanion code. Walks the graph
     * iteratively with an identity set, so a cycle (an exception suppressed by its own cause, as log4j and
     * some render mods produce) can never recurse without end.
     */
    static boolean touchesNeroCompanion(Throwable root) {
        if (root == null) {
            return false;
        }
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<Throwable> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty() && seen.size() < MAX_THROWABLES) {
            Throwable t = queue.poll();
            if (!seen.add(t)) {
                continue;
            }
            for (StackTraceElement el : t.getStackTrace()) {
                if (el.getClassName().startsWith(PACKAGE_MARKER)) {
                    return true;
                }
            }
            Throwable cause = t.getCause();
            if (cause != null) {
                queue.add(cause);
            }
            for (Throwable s : t.getSuppressed()) {
                if (s != null) {
                    queue.add(s);
                }
            }
        }
        return false;
    }

    /** Capture an exception already known to touch NeroCompanion code. */
    static void capture(Throwable t) {
        IScopes s = scopes;
        if (!active || s == null || t == null) {
            return;
        }
        s.captureException(t);
    }

    /** Capture a handled exception if it is still clearly from NeroCompanion code. */
    public static void captureHandledException(Throwable t) {
        if (t != null && touchesNeroCompanion(t)) {
            capture(t);
        }
    }

    /** Capture a handled exception with a non-identifying source label for triage. */
    public static void captureHandledException(Throwable t, String source, String operation) {
        IScopes s = scopes;
        if (!active || s == null || t == null || !touchesNeroCompanion(t)) {
            return;
        }
        // Sentry 8.x: tags set inside withScope never reach the event; the ScopeCallback overload applies them.
        s.captureException(t, scope -> {
            scope.setTag("handled", "true");
            scope.setTag("source", source);
            scope.setExtra("operation", operation);
        });
    }

    /** Capture a (scrubbed, truncated) FATAL log line that names NeroCompanion without a throwable. */
    static void captureMessage(String message) {
        if (!active) {
            return;
        }
        String scrubbed = scrub(message);
        if (scrubbed.length() > 4000) {
            scrubbed = scrubbed.substring(0, 4000) + "…[truncated]";
        }
        SentryEvent event = new SentryEvent();
        event.setLevel(SentryLevel.FATAL);
        Message msg = new Message();
        msg.setFormatted(scrubbed);
        event.setMessage(msg);
        IScopes s = scopes;
        if (s != null) {
            s.captureEvent(event);
        }
    }

    /**
     * The single privacy/noise gate every outgoing event passes through: keep only
     * NeroCompanion-related events, de-duplicate, rate-limit, and scrub PII. Returning {@code null}
     * drops the event.
     */
    private static SentryEvent filterAndScrub(SentryEvent event) {
        if (!isNeroCompanionRelated(event)) {
            return null;
        }
        String fingerprint = fingerprintOf(event);
        if (!seenFingerprints.add(fingerprint)) {
            return null; // already reported this session
        }
        if (eventsSent.incrementAndGet() > MAX_EVENTS_PER_SESSION) {
            return null;
        }
        // POPIA/GDPR scrubbing: no user identity, no hostname, no OS-account names in paths.
        event.setUser(null);
        event.setServerName(null);
        List<SentryException> scrubExceptions = event.getExceptions();
        if (scrubExceptions != null) {
            for (SentryException ex : scrubExceptions) {
                String value = ex.getValue();
                if (value != null) {
                    ex.setValue(scrub(value));
                }
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        frame.setAbsPath(null);
                    }
                }
            }
        }
        Message message = event.getMessage();
        if (message != null) {
            if (message.getFormatted() != null) {
                message.setFormatted(scrub(message.getFormatted()));
            }
            if (message.getMessage() != null) {
                message.setMessage(scrub(message.getMessage()));
            }
            // Log parameters are raw values (a UUID, a name, a position): never sent.
            message.setParams(null);
        }
        List<Breadcrumb> crumbs = event.getBreadcrumbs();
        if (crumbs != null) {
            for (Breadcrumb crumb : crumbs) {
                if (crumb.getMessage() != null) {
                    crumb.setMessage(scrub(crumb.getMessage()));
                }
            }
        }
        return event;
    }

    private static boolean isNeroCompanionRelated(SentryEvent event) {
        Throwable t = event.getThrowable();
        if (t != null && touchesNeroCompanion(t)) {
            return true;
        }
        List<SentryException> exceptions = event.getExceptions();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames == null) {
                    continue;
                }
                for (SentryStackFrame frame : frames) {
                    String module = frame.getModule();
                    if (module != null && module.startsWith(PACKAGE_MARKER)) {
                        return true;
                    }
                }
            }
        }
        Message message = event.getMessage();
        String formatted = message == null ? null : message.getFormatted();
        return formatted != null && formatted.contains(PACKAGE_MARKER);
    }

    private static String fingerprintOf(SentryEvent event) {
        StringBuilder sb = new StringBuilder();
        List<SentryException> exceptions = event.getExceptions();
        Message message = event.getMessage();
        if (exceptions != null) {
            for (SentryException ex : exceptions) {
                sb.append(ex.getType()).append('|');
                SentryStackTrace st = ex.getStacktrace();
                List<SentryStackFrame> frames = st == null ? null : st.getFrames();
                if (frames != null) {
                    for (SentryStackFrame frame : frames) {
                        String module = frame.getModule();
                        if (module != null && module.startsWith(PACKAGE_MARKER)) {
                            sb.append(module).append(':').append(frame.getLineno()).append('|');
                        }
                    }
                }
            }
        } else if (message != null) {
            String formatted = message.getFormatted();
            if (formatted != null) {
                sb.append(formatted, 0, Math.min(200, formatted.length()));
            }
        }
        return sb.toString();
    }

    /**
     * Replaces everything personal a message can carry with neutral markers: home-directory paths (the OS account
     * name), UUIDs (players, companions), quoted entity names as vanilla prints them ({@code ['Steve'/12, ...]}),
     * {@code name=}/{@code owner=} fields of records, block positions and coordinates in every shape vanilla and
     * NeroCompanion print them, and level / dimension keys. Never null-safe on purpose: callers check first.
     */
    static String scrub(String text) {
        String out = USER_PATH.matcher(text).replaceAll("/~");
        out = UUID_TEXT.matcher(out).replaceAll("<uuid>");
        out = QUOTED_ENTITY_NAME.matcher(out).replaceAll("['<name>'");
        out = NAMED_FIELD.matcher(out).replaceAll("$1=<redacted>");
        out = BLOCK_POS.matcher(out).replaceAll("<pos>");
        out = LEVEL_KEY.matcher(out).replaceAll("<level>");
        out = DIMENSION_FIELD.matcher(out).replaceAll("$1=<level>");
        out = COORD_FIELD.matcher(out).replaceAll("$1=<n>");
        out = COORD_TRIPLE.matcher(out).replaceAll("(<pos>)");
        return out;
    }
}
