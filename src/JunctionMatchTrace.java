package hmgapi.mods.projection.carplay;
import android.content.Context;
import hmgapi.mods.projection.StockNavigationApi;
import hmgapi.mods.projection.AaTraceWriter;

/** Optional private replay metadata, bounded asynchronous spool. */
final class JunctionMatchTrace {
 private static final AaTraceWriter WRITER=new AaTraceWriter();
 private static long last=-10000;
 static synchronized void record(boolean enabled,Context context,String token,long now,float meters,String reason,String state,
        float[] frame,StockNavigationApi.Position position,String geometry) {
  if(!enabled||context==null||now-last<900||meters>1200)return;
  last=now;
  try {
   // Exact coordinates, raw geometry and arbitrary route tokens are omitted.
   String line="stbt-junction-v2\t"+System.currentTimeMillis()+"\t"+now
      +"\t"+(token==null?"none":"present")+"\t"+meters+"\t"+SessionLogPolicy.sanitize(reason)+"\t"+SessionLogPolicy.sanitize(state)
      +"\tframe_length="+(frame==null?0:frame.length)+"\tposition="+(position!=null)
      +"\tgeometry_length="+(geometry==null?0:geometry.length())+"\n";
   WRITER.junction(context.getFilesDir(),line);
  } catch(RuntimeException ignored) { /* Research capture cannot change guidance. */ }
 }
}
