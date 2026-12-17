package kiru.swing.modules;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

/** One daily namespace per player, world and dimension. Disk work stays on one ordered worker. */
final class AtlasArchive {
    static final ZoneId ZONE=ZoneId.of("Europe/Paris");
    static LocalDate day(Instant time){
        var local=time.atZone(ZONE);
        return local.toLocalDate().minusDays(local.getHour()<6?1:0);
    }
    static long nextReset(LocalDate date){
        return date.plusDays(1).atTime(6,0).atZone(ZONE).toInstant().toEpochMilli();
    }
    record Key(int x,int z,boolean surface){
        String name(){return (surface?"s":"y")+"."+x+"."+z+".tile";}
    }
    record Overview(Key key,int[] pixels){}
    record Detail(Key key,byte[] pixels){}
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{
        var thread=new Thread(r,"Vector map storage");thread.setDaemon(true);return thread;
    });
    private static final int MAGIC=0x564d5031, BYTES=128*128*4;
    private static final System.Logger LOG=System.getLogger("VectorAtlas");
    final Path dir;
    final long expires;
    final Queue<Overview> previews=new ConcurrentLinkedQueue<>();
    final Queue<Detail> restored=new ConcurrentLinkedQueue<>();
    final Queue<RadarBook.Scan> reports=new ConcurrentLinkedQueue<>();
    private final Set<Key> known=ConcurrentHashMap.newKeySet();
    private final Set<Key> requests=new HashSet<>();
    private final ConcurrentMap<Key,byte[]> pending=new ConcurrentHashMap<>();
    volatile boolean failed;
    private volatile boolean closed;
    private final Map<Long,RadarBook.Scan> log=new LinkedHashMap<>();
    private void remember(RadarBook.Scan scan){
        long key=((long)scan.x()<<32)^(scan.z()&0xffffffffL);
        log.remove(key);
        log.put(key,scan);
        if(log.size()>2048)log.remove(log.keySet().iterator().next());
    }
    AtlasArchive(Path root,String scope,Instant now){
        var date=day(now);
        expires=nextReset(date);
        dir=root.resolve(date.toString()).resolve(UUID.nameUUIDFromBytes(scope.getBytes(StandardCharsets.UTF_8)).toString());
        worker.execute(()->{
            try{
                Files.createDirectories(dir);
                load();
                prune(root,date);
            }catch(IOException e){warn(e);}
        });
    }
    private void warn(Exception e){
        if(!failed)LOG.log(System.Logger.Level.WARNING,"Atlas storage",e);
        failed=true;
    }
    static void prune(Path root,LocalDate today)throws IOException{
        try(var days=Files.newDirectoryStream(root)){
            for(Path path:days){
                if(!Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS))continue;
                LocalDate date;
                try{date=LocalDate.parse(path.getFileName().toString());}catch(DateTimeException e){continue;}
                if(!date.isBefore(today))continue;
                try(var worlds=Files.newDirectoryStream(path)){
                    for(Path world:worlds){
                        if(!Files.isDirectory(world,LinkOption.NOFOLLOW_LINKS)||!world.getFileName().toString().matches("[a-f0-9-]{36}"))continue;
                        try(var files=Files.newDirectoryStream(world)){
                            for(Path file:files)if(Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
                                    && file.getFileName().toString().matches("([sy]\\.-?[0-9]+\\.-?[0-9]+\\.tile|radar.dat)(\\.tmp)?"))
                                Files.deleteIfExists(file);
                        }
                        try{Files.delete(world);}catch(DirectoryNotEmptyException ignored){}
                    }
                }
                try{Files.delete(path);}catch(DirectoryNotEmptyException ignored){}
            }
        }
    }
    private void load()throws IOException{
        var report=dir.resolve("radar.dat");
        if(Files.isRegularFile(report)){
            try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(report)))){
                if(in.readInt()!=MAGIC)throw new IOException("Radar format");
                int count=in.readInt();
                if(count<0||count>2048)throw new IOException("Radar size");
                for(int i=0;i<count;i++){
                    long time=in.readLong();
                    String raw=in.readUTF();
                    var book=new RadarBook();
                    book.receive(raw,time);
                    for(var scan:book.all()){remember(scan);reports.add(scan);}
                }
            }catch(IOException e){warn(e);}
        }
        try(var files=Files.newDirectoryStream(dir,"*.tile")){
            for(var file:files){
                if(closed)return;
                String[] parts=file.getFileName().toString().split("\\.");
                if(parts.length!=4 || !(parts[0].equals("s")||parts[0].equals("y")))continue;
                try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))){
                    Key key=new Key(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]),parts[0].equals("s"));
                    if(in.readInt()!=MAGIC)continue;
                    int[] colors=new int[64];
                    for(int i=0;i<64;i++)colors[i]=in.readInt();
                    known.add(key);
                    previews.add(new Overview(key,colors));
                }catch(IOException|NumberFormatException e){warn(e);}
            }
        }
    }
    private interface Writer {void write(DataOutputStream out)throws IOException;}
    private void atomic(String name,Writer writer)throws IOException{
        Path file=dir.resolve(name),tmp=dir.resolve(name+".tmp");
        try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
            out.writeInt(MAGIC);
            writer.write(out);
        }
        try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}
    }
    void saveReport(RadarBook.Scan change){
        worker.execute(()->{
            if(change==null)log.clear();else remember(change);
            var copy=log.values();
            try{atomic("radar.dat",out->{
                out.writeInt(copy.size());
                for(var scan:copy){
                    StringBuilder raw=new StringBuilder(scan.header());
                    for(var item:scan.items())raw.append('\n').append(item.raw());
                    out.writeLong(scan.time());out.writeUTF(raw.toString());
                }
            });}catch(IOException e){warn(e);}
        });
    }
    static int[] preview(byte[] bytes){
        int[] pixels=new int[64];
        for(int i=0;i<64;i++){
            int r=0,g=0,b=0;
            for(int j=0;j<16;j++)for(int k=0;k<16;k++){
                int at=((i/8*16+j)*128+i%8*16+k)*4;
                r+=bytes[at]&255;g+=bytes[at+1]&255;b+=bytes[at+2]&255;
            }
            pixels[i]=0xff000000|(r>>8)<<16|(g>>8)<<8|(b>>8);
        }
        return pixels;
    }
    boolean save(Key key,byte[] pixels){
        // Apply backpressure while a very large archive is being indexed.
        if(pending.size()>=256 && !pending.containsKey(key))return false;
        if(pixels.length!=BYTES)throw new IllegalArgumentException();
        if(pending.put(key,pixels)!=null)return true;
        worker.execute(()->{
            byte[] data=pending.remove(key);
            int[] colors=preview(data);
            previews.add(new Overview(key,colors));
            try{
                atomic(key.name(),out->{
                    for(int color:colors)out.writeInt(color);
                    var codec=new Deflater(Deflater.BEST_SPEED);
                    try{
                        var zip=new DeflaterOutputStream(out,codec,8192);
                        zip.write(data);zip.finish();
                    }finally{codec.end();}
                });
                known.add(key);
            }catch(IOException e){warn(e);}
        });
        return true;
    }
    void request(Key key){
        if(requests.size()>=24||!known.contains(key)||!requests.add(key))return;
        worker.execute(()->{
            if(closed)return;
            byte[] data=null;
            try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(dir.resolve(key.name()))))){
                if(in.readInt()!=MAGIC)throw new IOException("Tile format");
                in.skipNBytes(256);
                try(var zip=new InflaterInputStream(in)){
                    var block=zip.readNBytes(BYTES);
                    if(block.length!=BYTES || zip.read()!=-1)throw new IOException("Tile length");
                    data=block;
                }
            }catch(IOException e){known.remove(key);warn(e);}
            restored.add(new Detail(key,data));
        });
    }
    Detail poll(){
        var tile=restored.poll();
        if(tile!=null)requests.remove(tile.key);
        return tile;
    }
    void close(){closed=true;}
    static void flush(){
        try{worker.submit(()->{}).get(10,TimeUnit.SECONDS);}
        catch(InterruptedException e){Thread.currentThread().interrupt();}
        catch(ExecutionException|TimeoutException e){LOG.log(System.Logger.Level.WARNING,"Atlas flush",e);}
    }
}
