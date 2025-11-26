package com.google.auth.oauth2;

import java.lang.reflect.Method;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class GoogleAuthExample2 {
    
    //@RepeatedTest(100) //@Test
    public boolean raceOnTransportFactor2() throws Exception {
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
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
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

        for (int i = 0; i < THREADS; i++) {
            pool.submit(task);
        }

        latch.countDown();
        done.await(5, TimeUnit.SECONDS);
        pool.shutdownNow();

        // Assert that all threads saw the same transportFactory instance
        // had assertEquals for finding multiple threads ended up seeing different
        // instances of transportFactory
        // assertEquals(1, transportInstances.size(),
        //         "Race detected: transportFactory was initialized multiple times!");
        
        // Print debug information so you can see what happened
        System.out.println("Distinct transportFactory instances seen: " + transportInstances.size());
        int idx = 0;
        for (Object o : transportInstances) {
            System.out.println("  instance[" + (idx++) + "] = " + o + " (id=" + System.identityHashCode(o) + ")");
        }

        return (transportInstances.size() == 1);
    }
}
