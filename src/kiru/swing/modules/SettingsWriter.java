package kiru.swing.modules;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

public final class SettingsWriter implements AutoCloseable {
    private final Path file;
    private final Consumer<IOException> failed;
    private final ScheduledExecutorService worker;
    private ScheduledFuture<?> scheduled;
    private String pending;
    private boolean closed;
    private final Object ioLock=new Object();
    public SettingsWriter(Path file,Consumer<IOException> failed){
        this.file=file;this.failed=failed;
        worker=Executors.newSingleThreadScheduledExecutor(r->{var thread=new Thread(r,"Minerite settings writer");thread.setDaemon(true);return thread;});
    }
    public synchronized void submit(String snapshot){
        if(closed)throw new IllegalStateException("Settings writer closed");
        pending=snapshot;if(scheduled!=null)scheduled.cancel(false);
        scheduled=worker.schedule(this::write,180,TimeUnit.MILLISECONDS);
    }
    private void write(){
        synchronized(ioLock){
            String snapshot;synchronized(this){snapshot=pending;}if(snapshot==null)return;
            try{
                Files.createDirectories(file.toAbsolutePath().getParent());
                Path temporary=file.resolveSibling(file.getFileName()+".tmp");Files.writeString(temporary,snapshot);
                try{Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
                catch(AtomicMoveNotSupportedException ignored){Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING);}
                synchronized(this){if(pending==snapshot)pending=null;}
            }catch(IOException failure){failed.accept(failure);}
        }
    }
    public void flush(){synchronized(this){if(scheduled!=null)scheduled.cancel(false);}write();}
    @Override public void close(){synchronized(this){if(closed)return;closed=true;}flush();worker.shutdown();}
}
