package com.google.auth.oauth2;

import java.util.Set;
import java.util.concurrent.*;
import com.google.auth.http.HttpTransportFactory;

import gov.nasa.jpf.vm.Verify;

public class GoogleAuthExample3 {

    // Mock agent with a lazily initialized transportFactory
    static class MockSecureSessionAgent {
        // Directly accessible field, no reflection needed
        HttpTransportFactory transportFactory = null;

        // Simulate lazy init of transportFactory
        void lazyInitTransportFactory() {
            if (transportFactory == null) {
                // JPF explores both possibilities of initialization timing
                if (Verify.getBoolean()) {
                    transportFactory = new HttpTransportFactory() {
                        @Override
                        public com.google.api.client.http.HttpTransport create() {
                            return null; // only identity matters
                        }
                    };
                }
            }
        }
    }

    public boolean runTransportInstance() throws InterruptedException {
        final int THREADS = 8;
        MockSecureSessionAgent agent = new MockSecureSessionAgent();

        CyclicBarrier barrier = new CyclicBarrier(THREADS);
        Set<HttpTransportFactory> transportInstances = ConcurrentHashMap.newKeySet();

        Thread[] threads = new Thread[THREADS];

        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                try {
                    barrier.await();

                    // Lazy initialization: each thread may or may not set transportFactory
                    agent.lazyInitTransportFactory();

                    // Add whatever is currently in the field
                    if (agent.transportFactory != null) {
                        transportInstances.add(agent.transportFactory);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, "t" + i);
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        // Print debug info
        System.out.println("Distinct transportFactory instances seen: " + transportInstances.size());
        int idx = 0;
        for (Object o : transportInstances) {
            System.out.println("  instance[" + (idx++) + "] = " + o + " (id=" + System.identityHashCode(o) + ")");
        }

        return transportInstances.size() == 1;
    }

    // Simple test main
    public static void main(String[] args) throws InterruptedException {
        GoogleAuthExample3 ex = new GoogleAuthExample3();
        boolean result = ex.runTransportInstance();
        System.out.println("Race-free? " + result);
    }
}

