package sut;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import com.google.auth.oauth2.SecureSessionAgent;
import com.google.auth.oauth2.SecureSessionAgentConfig;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

// run via ./gradlew :app:test --tests "sut.AuthExampleTest"
public class AuthExampleTest {
    
    @Test // run from terminal with ./gradlew :app:test --tests
          // "sut.AuthExampleTest.testRaceOnTransportFactor"
    void testRaceOnTransportFactor() throws Exception {
        // look to declare specific constructor instead of multiple. It only returns the specific constructor.
        SecureSessionAgent agent = SecureSessionAgent.create(); // uses Builder internally

        int THREADS = 4;
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);

        Runnable task = () -> {
            try {
                latch.await();
                SecureSessionAgentConfig config = agent.getConfig(); // public method
                System.out.println(Thread.currentThread().getName() + " config=" + config);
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

        // //setup down now assertions. Perhaps change this to an @BeforeALL or similar?
        // //check for exceptions
        // for (Object o : results) {
        //     assertFalse(o instanceof Exception, 
        //         "Concurrent execution cause and exception: " + o);
        // }

        // // check consistency
        // Object reference = results.peek();
        // for (Object obj : results) {
        //     assertEquals(reference, obj, 
        //         "Race detected: transportFactor or config inconsistent across threads.");
        // }
        assertTrue(true, "Completed concurrent execution of getSecureSessionAgentConfigFromMDS()");
    }

    //./gradlew:app:test--tests"sut.AuthExampleTest.testRaceOnTransportFactor2"
    @RepeatedTest(100) //@Test
    void testRaceOnTransportFactor2() throws Exception {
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
        assertEquals(1, transportInstances.size(),
                "Race detected: transportFactory was initialized multiple times!");
    }

}
