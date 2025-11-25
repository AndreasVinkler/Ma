package sut;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.*;

import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.SecureSessionAgent;

public class GoogleAuthExample {

    public static void main(String[] args) throws Exception {
        GoogleAuthExample ex = new GoogleAuthExample();
        ex.runTransportInstance();
    }
    
    public boolean runTransportInstance() throws Exception { // can also be void if we throw illegal argument instead of return
        // Get the default builder & create the agent
        SecureSessionAgent agent = SecureSessionAgent.create();

        // Access the private method
        Method getConfigMethod = SecureSessionAgent.class
                .getDeclaredMethod("getSecureSessionAgentConfigFromMDS");
        getConfigMethod.setAccessible(true);

        // Access the private transportFactory field
        Field transportField = SecureSessionAgent.class.getDeclaredField("transportFactory");
        transportField.setAccessible(true);

        int THREADS = 10;
        // more JPF friendly with explicit threads
        Thread[] threadsArray = new Thread[THREADS];
        
        // ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        Set<Object> transportInstances = ConcurrentHashMap.newKeySet();

        Runnable task = () -> {
            try {
                latch.await();
                // Call the method
                getConfigMethod.invoke(agent);
                // Record the transportFactory instance
                Object transport = transportField.get(agent);
                transportInstances.add(transport);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                done.countDown();
            }
        };

        // for (int i = 0; i < THREADS; i++) {
        //     pool.submit(task);
        // }
        for (int i = 0; i < THREADS; i++) {
            threadsArray[i] = new Thread(task, "t" + i);
            threadsArray[i].start();
        }

        latch.countDown();
        done.await(5, TimeUnit.SECONDS);
        //pool.shutdownNow();
        for (Thread t : threadsArray) {
            t.join();
        }
        
    //     if (transportInstances.size() != 1) {
    //     throw new IllegalStateException("Race detected: transportFactory initialized multiple times");
    // }
        return transportInstances.size() == 1;
}

    // the idea is that each thread called via main triggers 
    // creds refresh, access-token caching and adapter lock be
    public static void runAuth(GoogleCredentials creds, HttpCredentialsAdapter adapter) throws Exception {
        creds.refreshIfExpired();

        Map<String, List<String>> metadata = creds.getRequestMetadata(URI.create("https://example.com"));

        System.out.println(
            Thread.currentThread().getName() + " metadata= " + metadata
        );
}
}
