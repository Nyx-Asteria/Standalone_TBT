package hmgapi.mods.projection;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Bounded metadata-only diagnostic spool. Never calls arbitrary payload toString. */
public final class AaTraceWriter {
    static final int CAPACITY=128, LIMIT=2*1024*1024;
    private final AtomicLong dropped=new AtomicLong();
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<Runnable>(CAPACITY),new ThreadFactory(){
                public Thread newThread(Runnable r){Thread t=new Thread(r,"stbt-aa-diagnostics");t.setDaemon(true);return t;}
            },new ThreadPoolExecutor.AbortPolicy());
    static String fields(Object[] args) {
        if(args==null)return "null";
        StringBuilder b=new StringBuilder();
        for(int i=0;i<args.length&&i<24;i++){
            Object a=args[i]; if(i>0)b.append('\t');
            if(a==null)b.append("null");
            else if(a instanceof String)b.append("text_length=").append(((String)a).length());
            else if(a instanceof Integer||a instanceof Long||a instanceof Short||a instanceof Byte
                    ||a instanceof Float||a instanceof Double||a instanceof Boolean)b.append(a);
            else if(a.getClass().isArray())b.append("array_length=").append(java.lang.reflect.Array.getLength(a));
            else b.append("object");
        }
        if(args.length>24)b.append("\t[truncated]");
        return b.toString();
    }
    public void junction(File dir,String row) { offer(dir,"hmgapi-junction-match.log",row); }
    void offer(final File dir,final String name,final String row){
        if(dir==null||(!"hmgapi-aa-input.log".equals(name)&&!"hmgapi-tbt-output.log".equals(name)&&!"hmgapi-junction-match.log".equals(name)))return;
        try{worker.execute(new Runnable(){public void run(){
            long lost=dropped.getAndSet(0);
            try{append(dir,name,(lost==0?"":"[diagnostic rows dropped="+lost+"]\n")+row);}
            catch(IOException|RuntimeException e){dropped.addAndGet(lost+1);}
        }});}catch(RejectedExecutionException e){dropped.incrementAndGet();}
    }
    static void append(File dir,String name,String row)throws IOException{
        if(!dir.isDirectory())throw new IOException("trace directory unavailable");
        File f=new File(dir,name);
        byte[] bytes=row.getBytes("UTF-8");
        if(bytes.length>8192)throw new IOException("oversized trace");
        int limit="hmgapi-junction-match.log".equals(name)?1024*1024:LIMIT;
        if(f.length()+bytes.length>limit){
            File old=new File(dir,name+".1");
            if(old.exists()&&!old.delete())throw new IOException("trace rotation");
            if(!f.renameTo(old))throw new IOException("trace rotation");
        }
        try(FileOutputStream out=new FileOutputStream(f,true)){out.write(bytes);}
    }
    void shutdown(){worker.shutdown();}
    boolean await(long millis)throws InterruptedException{return worker.awaitTermination(millis,TimeUnit.MILLISECONDS);}
}
