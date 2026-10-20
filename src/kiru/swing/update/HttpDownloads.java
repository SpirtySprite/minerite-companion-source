package kiru.swing.update;

import java.io.IOException;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.LongConsumer;

public final class HttpDownloads {
    public static <T> HttpResponse<T> send(HttpClient client,HttpRequest request,HttpResponse.BodyHandler<T> handler,long limit,Duration timeout)throws IOException,InterruptedException{
        if(limit<1||timeout.isZero()||timeout.isNegative())throw new IllegalArgumentException("Invalid download limits");
        var future=client.sendAsync(request,HttpResponse.BodyHandlers.limiting(handler,limit));
        try{return future.get(timeout.toMillis(),TimeUnit.MILLISECONDS);}
        catch(TimeoutException failure){future.cancel(true);throw new HttpTimeoutException("Download did not complete within its deadline");}
        catch(InterruptedException failure){future.cancel(true);throw failure;}
        catch(ExecutionException failure){if(failure.getCause() instanceof IOException io)throw io;throw new IOException("Download failed",failure.getCause());}
    }
    public static <T> HttpResponse.BodyHandler<T> progress(HttpResponse.BodyHandler<T> handler,LongConsumer transferred){
        return info->{var delegate=handler.apply(info);transferred.accept(0);return new HttpResponse.BodySubscriber<T>(){
            private long bytes;
            public CompletionStage<T> getBody(){return delegate.getBody();}
            public void onSubscribe(Flow.Subscription subscription){delegate.onSubscribe(subscription);}
            public void onNext(List<ByteBuffer> buffers){for(var buffer:buffers)bytes+=buffer.remaining();transferred.accept(bytes);delegate.onNext(buffers);}
            public void onError(Throwable error){delegate.onError(error);}
            public void onComplete(){delegate.onComplete();}
        };};
    }
    private HttpDownloads(){}
}
