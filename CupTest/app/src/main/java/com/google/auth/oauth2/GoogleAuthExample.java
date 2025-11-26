package com.google.auth.oauth2;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.*;


import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.SecureSessionAgent;
import com.google.auth.oauth2.SecureSessionAgent.Builder;
import com.google.auth.http.HttpTransportFactory;

public class GoogleAuthExample {
    private static int x;

    public static void main(String[] args) throws Exception {
        //GoogleAuthExample ex = new GoogleAuthExample();
        Thread[] ts = new Thread[5];
        x = 0;

        for(int i = 0; i<ts.length; i++){
            ts[i] = new Thread(() ->{
                x++;
                x++;
            });

        } 

        
        for (int i = 0; i < ts.length; i++)ts[i].start();

        for (int i = 0; i < ts.length; i++)ts[i].join();

        assert x > 5;
        //ex.runTransportInstance();
    }
    
    public boolean runTransportInstance() throws InterruptedException,Exception { // can also be void if we throw illegal argument instead of return
        
        // Get the default builder & create the agent
        SecureSessionAgent agent = SecureSessionAgent.create();
        
        // Custom builder that does not initialize transportFactory
        // SecureSessionAgent.Builder customBuilder = new SecureSessionAgent.Builder() {
        //     @Override
        //     public HttpTransportFactory getHttpTransportFactory() {
        //         return null; // force lazy-init inside getSecureSessionAgentConfigFromMDS()
        //     }
        // };

        //SecureSessionAgent agent = new SecureSessionAgent(customBuilder);

        // Builder b = SecureSessionAgent.newBuilder();
        // SecureSessionAgent agent = new SecureSessionAgent(b);
        // SecureSessionAgent.create();
        // agent.
        
        //HttpTransportFactory transportFactory = b.getHttpTransportFactory();
        

        // Access the private method
        Method getConfigMethod = SecureSessionAgent.class
                .getDeclaredMethod("getSecureSessionAgentConfigFromMDS");
        getConfigMethod.setAccessible(true);

        // Access the private transportFactory field
        Field transportField = SecureSessionAgent.class.getDeclaredField("transportFactory");
        transportField.setAccessible(true);
        
        transportField.set(agent, null);
        
        int THREADS = 8; // for cores reason
        // more JPF friendly with explicit threads
        
        // ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        // CountDownLatch latch = new CountDownLatch(1);
        // CountDownLatch done = new CountDownLatch(THREADS);
        CyclicBarrier barrier = new CyclicBarrier(THREADS);
        
        Set<Object> transportInstances = ConcurrentHashMap.newKeySet();
        
        Thread[] threadsArray = new Thread[THREADS];
        
        //Random rng = new Random();
        
        // Runnable task = () -> {
        //     try {
        //         barrier.await();
        //         // Call the method
        //         //getConfigMethod.invoke(agent);
        //         SecureSessionAgentConfig conf = agent.getConfig();
        //         // Record the transportFactory instance
        //         // Object transport = transportField.get(agent);
        //         transportInstances.add(transportFactory);
        //         //runAuth(creds, adapter);
        //     } catch (Exception e) {
        //         e.printStackTrace();
        //     }
        // };

        // for (int i = 0; i < THREADS; i++) {
        //     pool.submit(task);
        // }


        for (int i = 0; i < THREADS; i++) {
            threadsArray[i] = new Thread(() -> {
                try {
                    barrier.await();
                    
                    getConfigMethod.invoke(agent);

                    // com.google.auth.http.HttpTransportFactory candidate = new com.google.auth.http.HttpTransportFactory() {
                    //     @Override
                    //     public com.google.api.client.http.HttpTransport create() {
                    //         // return null is fine for our test; we only care about identity
                    //         return null;
                    //     }
                    // };

                    // Add whatever is currently in the field
                    //transportInstances.add(transportField.get(agent));
                    
                    //Thread.sleep(60); // + rng.nextInt(2)

                    //transportField.set(agent, candidate);

                    // Record the transportFactory instance
                    Object transportFactory = transportField.get(agent);
                    transportInstances.add(transportFactory);

                    // SecureSessionAgent s = new SecureSessionAgent(new Builder());
                    //                 transportInstances.add(s.getConfig());
                    // runAuth(creds, adapter);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, "t" + i);
            //threadsArray[i].start();
        }   

        // latch.countDown();
        // done.await(5, TimeUnit.SECONDS);
        //pool.shutdownNow();
        for (Thread t : threadsArray) {
            t.start();
        }
        for (Thread t : threadsArray) {
            t.join();
        }

        // Print debug information so you can see what happened
        System.out.println("Distinct transportFactory instances seen: " + transportInstances.size());
        int idx = 0;
        for (Object o : transportInstances) {
            System.out.println("  instance[" + (idx++) + "] = " + o + " (id=" + System.identityHashCode(o) + ")");
        }
        
        if (transportInstances.size() != 1) {
        throw new IllegalStateException("Race detected: transportFactory initialized multiple times" + transportInstances
                .size());
        }

        if (transportInstances.size() == 1) {
            System.out.println("Data RACE DETECTED");
        }
        //assert (transportInstances.size() == 1) : "error found";
        return (transportInstances.size() == 1);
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
