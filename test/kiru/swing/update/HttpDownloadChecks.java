package kiru.swing.update;

import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public final class HttpDownloadChecks {
    public static void main(String[] args)throws Exception{
        var server=HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(),0),0);
        var workers=Executors.newCachedThreadPool(Thread.ofPlatform().daemon().factory());server.setExecutor(workers);
        var unblock=new CountDownLatch(1);
        server.createContext("/small",exchange->{try(exchange){byte[] body="verified".getBytes(java.nio.charset.StandardCharsets.UTF_8);exchange.sendResponseHeaders(200,body.length);exchange.getResponseBody().write(body);}});
        server.createContext("/large",exchange->{try(exchange){exchange.sendResponseHeaders(200,1024);exchange.getResponseBody().write(new byte[1024]);}});
        server.createContext("/stalled",exchange->{try(exchange){exchange.sendResponseHeaders(200,32);exchange.getResponseBody().write(1);exchange.getResponseBody().flush();try{unblock.await(5,TimeUnit.SECONDS);}catch(InterruptedException failure){Thread.currentThread().interrupt();}}});
        Path file=Files.createTempFile("companion-http-",".jar");
        try(var client=HttpClient.newHttpClient()){
            server.start();String base=new URI("http",null,server.getAddress().getAddress().getHostAddress(),server.getAddress().getPort(),null,null,null).toString();
            var progress=new AtomicLong();var request=HttpRequest.newBuilder(URI.create(base+"/small")).build();
            var response=HttpDownloads.send(client,request,HttpDownloads.progress(HttpResponse.BodyHandlers.ofFile(file,StandardOpenOption.WRITE,StandardOpenOption.TRUNCATE_EXISTING),progress::set),32,Duration.ofSeconds(3));
            require(response.statusCode()==200&&Files.readString(file).equals("verified")&&progress.get()==8,"Streaming download lost content or progress");
            boolean limited=false;try{HttpDownloads.send(client,HttpRequest.newBuilder(URI.create(base+"/large")).build(),HttpResponse.BodyHandlers.ofByteArray(),16,Duration.ofSeconds(3));}catch(java.io.IOException expected){limited=true;}require(limited,"Oversized HTTP body was accepted");
            long started=System.nanoTime();boolean timedOut=false;try{HttpDownloads.send(client,HttpRequest.newBuilder(URI.create(base+"/stalled")).build(),HttpResponse.BodyHandlers.ofByteArray(),32,Duration.ofMillis(300));}catch(HttpTimeoutException expected){timedOut=true;}
            require(timedOut&&System.nanoTime()-started<3_000_000_000L,"Headers-only response blocked the download worker indefinitely");
            var recovered=HttpDownloads.send(client,request,HttpResponse.BodyHandlers.ofByteArray(),32,Duration.ofSeconds(3));require(recovered.body().length==8,"A stalled request prevented subsequent downloads");
        }finally{unblock.countDown();server.stop(0);workers.shutdownNow();Files.deleteIfExists(file);}
        System.out.println("HTTP_DOWNLOAD_CHECKS_PASSED streamed file, byte limit, progress, stalled-body timeout and retry");
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
