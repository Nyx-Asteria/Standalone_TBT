package hmgapi.mods.projection;
import android.content.Context;
import android.os.SystemClock;
import hmgapi.hook.ModContext;

/** Opt-in bounded metadata snapshots; no raw route bodies or synchronous callback writes. */
final class AaInputTrace {
    private static final AaTraceWriter WRITER=new AaTraceWriter();
    static boolean enabled(ModContext mod){return mod.settingBoolean("verbose_diagnostics",false);}
    private static String prefix(){return "stbt-aa-v2\t"+SystemClock.elapsedRealtime()+"\t"+System.currentTimeMillis()+"\t";}
    static void output(ModContext mod,Context context,Object[] args,Throwable error){
        if(context==null||!enabled(mod))return;
        try{
            WRITER.offer(context.getFilesDir(),"hmgapi-tbt-output.log",prefix()+AaTraceWriter.fields(args)
                    +"\t"+(error==null?"completed":"error_"+error.getClass().getSimpleName())+"\n");
        }catch(RuntimeException ignored){}
    }
    static void record(ModContext mod,Context context,String kind,Object[] args){
        if(context==null||!enabled(mod))return;
        try{
            WRITER.offer(context.getFilesDir(),"hmgapi-aa-input.log",prefix()+kind+"\t"+AaTraceWriter.fields(args)+"\n");
        }catch(RuntimeException ignored){}
    }
}
