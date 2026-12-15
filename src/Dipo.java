package hmgapi.mods.projection.carplay;

import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;

import com.tcc.iap2.IIap2Listener;
import com.tcc.iap2.IIap2Service;
import com.tcc.iap2.Iap2ListenerInfo;
import com.tcc.iap2.Iap2NotiMsg;

import hmgapi.hook.Car;
import hmgapi.hook.Cluster;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import hmgapi.hook.Points;

public final class Dipo {
    private Dipo() {}

    static final String IAP2_ACTION = "com.remote.service.IAP2SERVICE";
    /** iAP2 listener type for route guidance (notifications 120, 121, 122) */
    static final int LISTENER_ROUTE_GUIDANCE = 4096;
    static final int RG_UPDATE = 120, RG_MANEUVER = 121, RG_LANES = 122;
    static final String[] RG_COMPONENTS = { "RouteGuidanceComponent0" };

    private static volatile SessionRecording recording;
    private static volatile SessionRecording thirdPartyJournal;
    static ModContext mod;
    static LoadedApp app;
    static volatile IIap2Service iap2;
    static boolean tbt = true;
    static Handler turnsHandler;
    static CpTurns turns;
    static RgListener rg;
    private static final CpSessionLifecycle session = new CpSessionLifecycle();
    private static long lastSubscriptionAt = -10000;
    private static int lastSubscriptionGeneration = -1;
    private static int experimentalStartupGeneration = -1;
    private static int receivedPacketGeneration = -1;
    private static final CpWazeRecovery wazeRecovery = new CpWazeRecovery();
    /** set while HMG-API itself calls the iAP2 server (its own route guidance restart) */
    static final ThreadLocal<Boolean> OWN = new ThreadLocal<Boolean>();

    static boolean diagnosticsEnabled() {
        return mod != null && mod.settingBoolean("verbose_diagnostics", false);
    }
    static void detail(String m) {
        if (diagnosticsEnabled()) log(m);
    }
    static void log(String m) {
        String safe = SessionLogPolicy.sanitize(m);
        mod.log("[Status] "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",java.util.Locale.US).format(new java.util.Date())+" "+safe);
        if (recording != null) recording.record(safe);
    }

    static void error(String m, Throwable t) {
        String safe = SessionLogPolicy.sanitize(m + " error=" + t.getClass().getSimpleName());
        mod.error("[Error] "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS",java.util.Locale.US).format(new java.util.Date())+" "+safe, null);
        if (recording != null) recording.error(safe);
    }

    public static void mapSettingsChanged(final ModContext context) {
        if(mod==null || turnsHandler==null || turns==null)return;
        mod=context;
        log("Projection enlargement enabled");
        turnsHandler.post(new Runnable(){public void run(){turns.mapSettingsChanged();}});
    }
    /** Wireless.appLoaded, in DiPO's process */
    public static void start(ModContext m, LoadedApp a) {
        mod = m;
        app = a;
        if (a.context != null && recording == null) {
            try { recording = new SessionRecording(a.context, "stbt-session-bundles", false, m.settingBoolean("verbose_diagnostics", false)); }
            catch (Throwable t) { m.error("Directory session recorder unavailable", t); }
        }
        if (a.context != null && thirdPartyJournal == null && m.settingBoolean("verbose_diagnostics", false)) {
            try { thirdPartyJournal = new SessionRecording(a.context, "stbt-third-party-bundles", true, true); }
            catch (Throwable t) { m.error("Third-party navigation trace unavailable", t); }
        }
        turnByTurn();
        if (!tbt) return;
        // Use lifecycle tracking only when the matching finalization hook is available.
        // Otherwise retain the upstream disconnect behavior on older maps.
        final boolean lifecycle = Points.has("dipo.carplay.session_finalized");
        if (lifecycle) {
            mod.hook(app.classLoader, "dipo.carplay.session_finalized", new MethodHook() {
                private final java.util.Map<Param,Long> finalizationTokens = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<Param,Long>());
                @Override protected void beforeHookedMethod(Param p) {
                    finalizationTokens.put(p, recording == null ? 0L : recording.activeGeneration());
                    session.end();
                    final int endedGeneration = session.generation();
                    log("CarPlay: session finalized generation=" + endedGeneration);

                    if (recording != null) recording.record("session finalization entered");
                    if (thirdPartyJournal != null) thirdPartyJournal.end("session finalized");
                    post(new Runnable() { public void run() {
                        if (!session.active() && session.generation() == endedGeneration) turns.disconnected();
                    }});
                }
                @Override protected void afterHookedMethod(Param p) {
                    Long token = finalizationTokens.remove(p);
                    if (recording != null && token != null)
                        recording.finishIfCurrent(token, "session finalized", p.hasThrowable() ? "session finalization threw" : null);
                }
            });
            try {
                a.context.registerReceiver(new BroadcastReceiver() {
                    @Override public void onReceive(Context c, Intent i) {
                        if ("com.tcc.iap2.connectedsuccess".equals(i.getAction())
                                && i.getIntExtra("com.telechips.android.iap2.component", -1) == 5
                                && session.wireless()) requestSubscription("component 5 authenticated", 1000);
                    }
                }, new IntentFilter("com.tcc.iap2.connectedsuccess"));
            } catch (RuntimeException e) {
                error("CarPlay: component 5 observer unavailable", e);
            }
        }
        mod.hook(app.classLoader, "dipo.carplay.session_started", new MethodHook() {
            @Override protected void beforeHookedMethod(Param p) {
                if (recording != null) recording.beginAttempt("transport=" + (p.args.length > 0 ? p.args[0] : "unknown"));
            }
            @Override protected void afterHookedMethod(Param p) {
                if (p.getThrowable() != null) {
                    if (recording != null) { recording.error("session startup threw"); recording.end("failed startup"); }
                    return;
                }
                session.start(p.args.length > 0 && Integer.valueOf(1).equals(p.args[0]), lifecycle);
                final int generation = session.generation();
                post(new Runnable() { public void run() {
                    if (session.current(generation)) turns.disconnected();
                }});
                if (thirdPartyJournal != null) thirdPartyJournal.end("new CarPlay session");

                log("CarPlay: session started generation=" + session.generation() + " wireless=" + session.wireless());
                requestSubscription("session started", 1000);
            }
        });
        Intent i = new Intent(IAP2_ACTION);
        boolean bound = a.context.bindService(i, new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder b) {
                IIap2Service s = IIap2Service.Stub.asInterface(b);
                iap2 = s;
                if (tbt) {
                    registerRouteGuidance(s);
                    if (session.active()) requestSubscription("iAP2 bound", 0);
                }
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                iap2 = null;
                cancelSourceRestart();
                final int generation = session.generation();
                post(new Runnable() {
                    @Override
                    public void run() {
                        if (session.generation() == generation && iap2 == null) turns.disconnected();
                    }
                });
                log("DiPO: iAP2 server gone");
            }
        }, Context.BIND_AUTO_CREATE);
        log("DiPO: iAP2 server " + (bound ? "binding" : "can't be bound"));
    }

    // Verified against the US DL322 com.tcc.iap2.odex Binder signatures.
    // Reflection keeps older compile-time stubs and firmware variants compatible.
    private static int traceComponents(IIap2Service service, String reason) {
        int count = -1;
        try {
            Class<?> api = IIap2Service.class;
            count = ((Number)api.getMethod("Iap2SvcGetRouteGuidanceRegisteredComponentCount").invoke(service)).intValue();
            if (count == 0) {
                log("CarPlay registered guidance components reason=" + reason + " count=0");
                return count;
            }
            int selected = ((Number)api.getMethod("Iap2SvcGetRouteGuidanceComponentIdByName", String.class)
                    .invoke(service, RG_COMPONENTS[0])).intValue();
            log("CarPlay registered guidance components reason=" + reason + " count=" + count
                    + " requestedName=" + RG_COMPONENTS[0] + " resolvedId=" + selected);
            if (count <= 0 || count > 32) return count;
            int[] ids = new int[count];
            java.util.Arrays.fill(ids, -1);
            String[] names = new String[count];
            Object result = api.getMethod("Iap2SvcGetRouteGuidanceComponentNameIdList", int[].class, String[].class)
                    .invoke(service, ids, names);
            log("CarPlay guidance component list result=" + result + " ids="
                    + java.util.Arrays.toString(ids) + " names=" + java.util.Arrays.toString(names));
            return count;
        } catch (Exception e) {
            log("CarPlay guidance component enumeration unavailable count=" + count + ": " + e);
            return count;
        }
    }

    // Serialized on the guidance worker; never perform a Binder request in a stock callback.
    private static void requestSubscription(final String reason, long delay) {
        final int generation = session.generation();
        turnsHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!mod.enabled() || !session.current(generation)) return;
                IIap2Service service = iap2;
                if (service == null) return; // onServiceConnected handles a late bind
                long now = android.os.SystemClock.elapsedRealtime();
                if (lastSubscriptionGeneration == generation && now - lastSubscriptionAt < 750) return;
                lastSubscriptionGeneration = generation;
                lastSubscriptionAt = now;
                int count = traceComponents(service, reason);
                if (count == 0 && reason.startsWith("experimental")) {
                    log("CarPlay: experimental refresh skipped; no registered guidance components");
                    return;
                }
                if (!session.current(generation) || iap2 != service) return;
                try {
                    log("CarPlay: " + reason + " route update request=" +
                            service.Iap2SvcStartRouteGuidanceUpdate(RG_COMPONENTS, true, true));
                    if (count != 0) experimentalStartup(generation);
                } catch (Throwable e) { error("CarPlay: " + reason + " route update request", e); }
            }
        }, delay);
    }

    // Historical research retained but disabled for stable 1.0.0. Ignore stale
    // experimental settings from RC4; native unsupported handling stays intact.
    private static boolean experimentalEnabled() {
        return false;
    }

    private static void experimentalStartup(final int generation) {
        if (!experimentalEnabled() || experimentalStartupGeneration == generation) return;
        experimentalStartupGeneration = generation;
        turnsHandler.postDelayed(new Runnable() { public void run() {
            if (!experimentalEnabled() || !session.current(generation)
                    || receivedPacketGeneration == generation) return;
            requestSubscription("experimental silent-session refresh", 0);
        }}, 5000);
    }

    static void experimentalSourceChanged(String source) {
        wazeRecovery.sourceChanged(session.generation(), source);
    }

    static void experimentalIncompleteWaze(String source, boolean missing, boolean explicitlyUnsupported) {
        if (!experimentalEnabled()) { wazeRecovery.cancel(); return; }
        final int generation = session.generation();
        if (!session.current(generation)) { wazeRecovery.cancel(); return; }
        final int token = wazeRecovery.observe(generation, source, missing, explicitlyUnsupported);
        if (token < 0) return;
        turnsHandler.postDelayed(new Runnable() { public void run() {
            if (!session.current(generation) || !experimentalEnabled()) return;
            int attempt = wazeRecovery.fire(generation, token);
            if (attempt == 0) return;
            requestSubscription("experimental Waze incomplete guidance attempt=" + attempt, 0);
            experimentalIncompleteWaze(wazeRecovery.source(), true, false);
        }}, wazeRecovery.delay());
    }

    private static void turnByTurn() {
        if (Car.stepOfSpec() >= 999) {
            log("CarPlay: stepofspec is 999 or more, DiPO's own turn-by-turn runs (HMG-API's stays off)");
            tbt = false;
            return;
        }
        Cluster c = Cluster.of(app.context);
        if (c == null) {
            log("CarPlay: cluster service unavailable");
            tbt = false;
            return;
        }
        HandlerThread t = new HandlerThread("hmgapi-cp-tbt");
        t.start();
        turnsHandler = new Handler(t.getLooper());
        turns = new CpTurns(app.context, c, new Runnable() {
            @Override
            public void run() {
                restartRouteGuidance();
            }
        });
        rg = new RgListener();
        mod.hook(app.classLoader, "dipo.iap2_proxy.stop_route_guidance", new MethodHook() {
            @Override
            protected void beforeHookedMethod(Param p) {
                if (OWN.get() != null) return;
                final int generation = session.generation();
                post(new Runnable() {
                    @Override
                    public void run() {
                        if (session.accepts(generation) && mod.enabled()) turns.subscriptionStopped();
                    }
                });
            }
        });
        log("Standalone TBT: route guidance listener enabled");
    }

    static void post(Runnable r) {
        final Runnable run = r;
        turnsHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    run.run();
                } catch (Throwable x) {
                    error("CarPlay turn-by-turn", x);
                }
            }
        });
    }

    static void registerRouteGuidance(IIap2Service s) {
        try {
            Iap2ListenerInfo info = new Iap2ListenerInfo();
            info.onSetSupportType(LISTENER_ROUTE_GUIDANCE);
            info.onSetListenerName("HMGAPI_RG");
            log("CarPlay: Iap2SvcInit(HMGAPI_RG, 0x1000) = " + s.Iap2SvcInit(rg, info));
        } catch (Throwable t) {
            error("CarPlay: route guidance listener", t);
        }
    }

    static void resumeRouteGuidance() {
        int generation=session.generation();
        if(!session.accepts(generation) || !mod.enabled())return;
        IIap2Service service=iap2;
        if(service==null){log("CarPlay: subscription recovery unavailable; iAP2 gone");return;}
        try {log("CarPlay: subscription recovery Start-only result="+
                service.Iap2SvcStartRouteGuidanceUpdate(RG_COMPONENTS,true,true));}
        catch(Throwable error){error("CarPlay subscription recovery",error);}
    }

    static void cancelSourceRestart() { session.cancelRestart(); }

    /** Called on the guidance worker: stop now, start after the established 200ms delay. */
    static void restartRouteGuidance() {
        final IIap2Service service = iap2;
        final int generation = session.generation();
        if (service == null || !mod.enabled() || !session.accepts(generation)) return;
        final long epoch = session.newRestart();
        OWN.set(Boolean.TRUE);
        try {
            service.Iap2SvcStopRouteGuidanceUpdate(RG_COMPONENTS);
        } catch (Throwable t) {
            error("CarPlay source refresh stop", t);
            return;
        } finally {
            OWN.remove();
        }
        turnsHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (!session.restartCurrent(generation, epoch) || iap2 != service || !mod.enabled()) return;
                OWN.set(Boolean.TRUE);
                try { service.Iap2SvcStartRouteGuidanceUpdate(RG_COMPONENTS, true, true); }
                catch (Throwable t) { error("CarPlay source refresh start", t); }
                finally { OWN.remove(); }
            }
        }, 200);
    }

    /** HMG-API's iAP2 listener for route guidance: everything goes to CpTurns on its thread */
    static final class RgListener extends IIap2Listener.Stub {
        private int seenTypes;
        private int seenGeneration = -1;
        private final String[] lastFields = new String[3];
        private final long[] lastTraceAt = new long[3];
        private int traceGeneration = -1;
        private int focusedGeneration = -1;
        private String focusedSource;
        private final java.util.Map<Integer,String> focusedComponents = new java.util.HashMap<Integer,String>();
        private final String[] focusedLast = new String[3];

        private void focusedTrace(int generation, int what, Iap2NotiMsg msg) {
            SessionRecording j = thirdPartyJournal;
            if (j == null) return;
            if (focusedGeneration != generation) {
                j.end("generation changed");
                focusedGeneration = generation;
                focusedSource = null;
                focusedComponents.clear();
                java.util.Arrays.fill(focusedLast, null);
            }
            String source = what == RG_UPDATE ? CpTurns.packetSource(msg.getItemGroup()) : null;
            int[] ids = CpTurns.componentIds(msg);
            if (source != null && ids != null) {
                for (int id : ids) if (id >= 0) focusedComponents.put(id, source);
            }
            if (source != null && !source.equals(focusedSource)) {
                j.end("source changed");
                focusedSource = source;
                java.util.Arrays.fill(focusedLast, null);
                if (ThirdPartyTrace.isThirdParty(source)) j.start("navigation source=" + source + " generation=" + generation);
            }
            if (!ThirdPartyTrace.isThirdParty(focusedSource)) return;
            int slot = what - RG_UPDATE;
            String attribution = ThirdPartyTrace.attribution(focusedComponents, ids, focusedSource, source);
            String capability = what == RG_UPDATE ? CpTurns.packetCapability(msg.getItemGroup()) : "not-applicable";
            String fields = " attribution=" + attribution + " capability=" + capability + CpTurns.focusedFields(msg.getItemGroup());
            if ("different-source".equals(attribution)) return;
            if (!fields.equals(focusedLast[slot])) {
                j.record("type=" + what + " source=" + ("unattributed".equals(attribution) ? "unknown" : focusedSource) + fields);
                focusedLast[slot] = fields;
            }
        }
        @Override
        public void connected(int component, String serial) {
            log("CarPlay: iAP2 listener connected component=" + component);
        }

        @Override
        public void disconnected(final int component) {
            // as DiPO's listener: component 2 isn't a session, and the bridge's own sessions end while wireless CarPlay runs
            log("CarPlay: iAP2 listener disconnected component=" + component + " preserved=" + session.ignoreDisconnect(component));
            if (session.ignoreDisconnect(component)) return;
            cancelSourceRestart();
            final int generation = session.generation();
            post(new Runnable() {
                @Override
                public void run() {
                    if (session.generation() == generation && !session.ignoreDisconnect(component)) turns.disconnected();
                }
            });
        }

        @Override
        public void notify(final int what, int a1, int a2, final Iap2NotiMsg msg) {
            if ((what != RG_UPDATE && what != RG_MANEUVER && what != RG_LANES) || msg == null) return;
            final int receivedGeneration = session.generation();
            post(new Runnable() {
                @Override
                public void run() {
                    if (!session.accepts(receivedGeneration) || !mod.enabled()) return;
                    if (seenGeneration != receivedGeneration) { seenGeneration = receivedGeneration; seenTypes = 0; }
                    receivedPacketGeneration = receivedGeneration;
                    int typeBit = 1 << (what - RG_UPDATE);
                    if ((seenTypes & typeBit) == 0) {
                        seenTypes |= typeBit;
                        log("CarPlay: first route guidance event type=" + what);
                    }
                    // Trace changed decoded fields, with a periodic heartbeat for unchanged packets.
                    // The logger is independent of the decoder: diagnostics must not block navigation.
                    try {
                        if (mod.settingBoolean("verbose_diagnostics", false)) {
                        int generation = session.generation();
                        if (traceGeneration != generation) {
                            java.util.Arrays.fill(lastFields, null);
                            java.util.Arrays.fill(lastTraceAt, 0L);
                            traceGeneration = generation;
                        }
                        int slot = what - RG_UPDATE;
                        String fields = CpTurns.inputFields(msg.getItemGroup());
                        long now = android.os.SystemClock.elapsedRealtime();
                        if (!fields.equals(lastFields[slot])) {
                            log("CarPlay decoded packet=" + what + " generation=" + generation + fields);
                            lastFields[slot] = fields;
                            lastTraceAt[slot] = now;
                        }
                        }
                    } catch (Throwable diagnosticError) {
                        error("CarPlay packet trace", diagnosticError);
                    }
                    try { focusedTrace(receivedGeneration, what, msg); }
                    catch (Throwable diagnosticError) { error("Third-party navigation trace", diagnosticError); }
                    if (what == RG_UPDATE) turns.routeGuidance(msg);
                    else if (what == RG_MANEUVER) turns.maneuver(msg);
                    else turns.lanes(msg);
                }
            });
        }
    }

}
