package hmgapi.mods.projection.carplay;
public final class CpSessionLifecycleTest {
    private static void ok(boolean b) { if (!b) throw new AssertionError(); }
    public static void main(String[] args) {
        CpSessionLifecycle s = new CpSessionLifecycle();
        ok(s.ignoreDisconnect(2)); ok(!s.ignoreDisconnect(4));
        s.start(true, true); int old = s.generation();
        ok(s.wireless() && s.current(old));
        ok(s.ignoreDisconnect(4) && s.ignoreDisconnect(5) && !s.ignoreDisconnect(1));
        s.end(); ok(!s.current(old) && !s.ignoreDisconnect(5));
        s.start(false, true); ok(!s.wireless() && !s.ignoreDisconnect(4));
        s.start(true, false); ok(!s.wireless() && !s.ignoreDisconnect(5));
        s.end(); ok(!s.active());
        CpSessionLifecycle legacy=new CpSessionLifecycle();
        long first=legacy.newRestart(); ok(legacy.restartCurrent(0,first));
        legacy.cancelRestart(); ok(!legacy.restartCurrent(0,first));
        s.start(true,true); int g=s.generation(); long a=s.newRestart();
        ok(s.accepts(g)&&s.restartCurrent(g,a));
        long next=s.newRestart(); ok(!s.restartCurrent(g,a)&&s.restartCurrent(g,next));
        s.end(); ok(!s.accepts(g)&&!s.restartCurrent(g,next));
        s.start(false,true); ok(!s.restartCurrent(g,next)&&s.accepts(s.generation()));
        System.out.println("CarPlay lifecycle: wireless bridge churn, finalization, wired and legacy fallback passed");
    }
}
