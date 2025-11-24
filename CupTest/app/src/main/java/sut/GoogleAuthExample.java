package sut;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;

public class GoogleAuthExample {
    public static void main(String[] args) throws Exception {
        // GoogleCredentials credentials = GoogleCredentials.newBuilder().build();

        // HttpCredentialsAdapter adapter = new HttpCredentialsAdapter(credentials);

        final int THREADS = 10;

        GoogleCredentials creds = new GoogleCredentials() {
            private volatile AccessToken token = 
            new AccessToken("initial-token", null);
            
            @Override
            public AccessToken refreshAccessToken() throws IOException {
                System.out.println(Thread.currentThread().getName() + " refreshing token...");
                token = new AccessToken("refreshed-" + System.nanoTime(), null);
                return token;
            }

            @Override
            public Map<String, List<String>> getRequestMetadata(URI uri) {
                return Map.of("Authorization", List.of("Bearer " + token.getTokenValue()));
            }
        };

        HttpCredentialsAdapter adapter = new HttpCredentialsAdapter(creds);
        //runAuth(creds, adapter);

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch latch = new CountDownLatch(1); // counts down once
        CountDownLatch done = new CountDownLatch(THREADS);

        for (int i = 0; i < THREADS; i++) {
            pool.submit(() -> {
                try {
                    latch.await();
                    runAuth(creds, adapter);
                } catch(Exception e) {
                    e.printStackTrace();
                } finally {
                    done.countDown();
                }
            });
    }
    System.out.println("Starting " + THREADS + " threads..");
    
    // used if we wanna reduce change of race conditions
    latch.countDown();
    done.await();
    pool.shutdown();

    System.out.println("All threads started.");
}

    // the idea is that each thread called via main triggers 
    // creds refresh, access-token caching and adapter lock be
    public static void runAuth(GoogleCredentials creds, HttpCredentialsAdapter adapter) throws Exception {
        
        // AccessToken token = creds.getAccessToken();
        // boolean expired = (token == null ||
        //         token.getExpirationTime() == null ||
        //         token.getExpirationTime().getTime() < System.currentTimeMillis());

        // creds.refreshIfExpired();
        // // adapter.applyRequestMetadata(...) requires an HTTP request
        // // but calling getRequestMetadata(null) triggers the internal logic too.
        // try {
        //     creds.getRequestMetadata(new URI("https://example.com"));// getrequestmetadata is not on the adapter logic
        // } catch (Exception ex) {
        //     // ignored if no HTTP provided
        // }
        // System.out.println(Thread.currentThread().getName() 
        // + " token= " + token 
        // + " expired= " + expired
        // );

        creds.refreshIfExpired();

        Map<String, List<String>> metadata = creds.getRequestMetadata(URI.create("https://example.com"));

        System.out.println(
            Thread.currentThread().getName() + " metadata= " + metadata
        );
    }
}
