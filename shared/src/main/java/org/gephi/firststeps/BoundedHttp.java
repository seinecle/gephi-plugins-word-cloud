package org.gephi.firststeps;

import java.io.ByteArrayOutputStream;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;

/** Limits both the complete response body and elapsed exchange time, not just headers. */
public final class BoundedHttp {
    private BoundedHttp() {}
    public static HttpResponse<byte[]> send(HttpClient client,HttpRequest request,int limit,Duration timeout)throws Exception {
        CompletableFuture<HttpResponse<byte[]>> exchange=client.sendAsync(request,info->new LimitedBody(limit));
        try{return exchange.get(timeout.toMillis(),TimeUnit.MILLISECONDS);}
        catch(Exception e){exchange.cancel(true);throw e;}
    }
    private static final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final int limit;private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private final CompletableFuture<byte[]> result=new CompletableFuture<>();private Flow.Subscription subscription;
        LimitedBody(int limit){this.limit=limit;}
        public CompletionStage<byte[]> getBody(){return result;}
        public void onSubscribe(Flow.Subscription s){subscription=s;s.request(1);}
        public void onNext(List<ByteBuffer> buffers){
            for(ByteBuffer buffer:buffers){if(buffer.remaining()>limit-bytes.size()){subscription.cancel();result.completeExceptionally(new IllegalArgumentException("RESPONSE_TOO_LARGE"));return;}
                byte[] chunk=new byte[buffer.remaining()];buffer.get(chunk);bytes.writeBytes(chunk);}
            subscription.request(1);
        }
        public void onError(Throwable error){result.completeExceptionally(error);}
        public void onComplete(){result.complete(bytes.toByteArray());}
    }
}
