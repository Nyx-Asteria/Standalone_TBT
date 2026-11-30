package hmgapi.mods.projection;
import java.io.*;
import java.nio.file.Files;
public final class AaTraceWriterTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        String fields=AaTraceWriter.fields(new Object[]{"S private body",12,new byte[]{1,2,3},new Object(){public String toString(){throw new AssertionError("body");}}});
        check(fields.equals("text_length=14\t12\tarray_length=3\tobject"));
        File dir=Files.createTempDirectory("aa-trace").toFile();
        AaTraceWriter writer=new AaTraceWriter();
        try{
            writer.offer(dir,"hmgapi-aa-input.log","first "+fields+"\n");
            writer.offer(dir,"hmgapi-aa-raw-packets.log","not allowed\n");
            writer.junction(dir,"junction metadata\n");
            writer.shutdown();check(writer.await(5000));
            File target=new File(dir,"hmgapi-aa-input.log");
            String content=new String(Files.readAllBytes(target.toPath()),"UTF-8");
            check(content.contains("text_length=14")&&!content.contains("private body"));
            check(!new File(dir,"hmgapi-aa-raw-packets.log").exists());
            check(new String(Files.readAllBytes(new File(dir,"hmgapi-junction-match.log").toPath()),"UTF-8").equals("junction metadata\n"));
            try(RandomAccessFile r=new RandomAccessFile(target,"rw")){r.setLength(AaTraceWriter.LIMIT);}
            AaTraceWriter.append(dir,target.getName(),"next\n");
            check(target.length()==5&&new File(dir,target.getName()+".1").length()==AaTraceWriter.LIMIT);
        }finally{for(File f:dir.listFiles())f.delete();dir.delete();}
    }
}
