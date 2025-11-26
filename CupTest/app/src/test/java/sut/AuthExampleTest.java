package sut;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import gov.nasa.jpf.util.test.TestJPF;

import com.google.auth.oauth2.GoogleAuthExample2;
import com.google.auth.oauth2.GoogleAuthExample3;
import com.google.auth.oauth2.GoogleAuthExample;
import com.google.auth.oauth2.SecureSessionAgent;
import com.google.auth.oauth2.SecureSessionAgentConfig;

import java.io.File;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;



// run via ./gradlew :app:test --tests "sut.AuthExampleTest"
public class AuthExampleTest extends TestJPF {
    GoogleAuthExample ex;
    GoogleAuthExample2 ex2;
    GoogleAuthExample3 ex3;
    public static String classPath;

    @BeforeAll
    public static void init() {
        classPath = getClassPath();
    }

    @BeforeEach
    public void setup() {
        ex = new GoogleAuthExample();
    }
    @BeforeEach void setup2() {
        ex2 = new GoogleAuthExample2();
    }

    @BeforeEach
    void setup3() {
        ex3 = new GoogleAuthExample3();
    }

    //./gradlew:app:test--tests"sut.AuthExampleTest.testRaceOnTransportFactor2"
    // @RepeatedTest(100) //@Test
    // public void runTest() throws Exception {
    //     assertTrue("Race detected: transportFactory was initialized multiple times!", 
    //     ex.runTransportInstance());
    // }

    // @RepeatedTest(10) // @Test
    // public void runTest() throws Exception {
    //     assertTrue("Race detected: transportFactory was initialized multiple times!",
    //             ex2.raceOnTransportFactor2());
    // }
    // @RepeatedTest(100)
    // public void runTest() {
    //     try {
    //         assertTrue(
    //                 "Race detected: transportFactory was initialized multiple times!",
    //                 ex.runTransportInstance());
    //     } catch (Exception e) {
    //         fail("Exception thrown during test: " + e.getMessage());
    //     }
    // }\
    @RepeatedTest(10) // @Test
    public void runTest() throws Exception {
        assertTrue("Race detected: transportFactory was initialized multiple times!",
                ex3.runTransportInstance());
    }

    @Test
    public void testGoogleAuthWithJpf() throws Exception {
        if (verifyNoPropertyViolation( 
            //   +classpath=/Users/frederikkolbel/ITU/fifth semester/Thesis/simpleExample/CupTest/app/build/classes/java/test;/Users/frederikkolbel/ITU/fifth semester/Thesis/simpleExample/CupTest/app/build/classes/java/main",
                "+classpath=" + classPath,
//                "+native_classpath=/Users/frederikkolbel/ITU/fifth semester/Thesis/simpleExample/jpf-core/build/jpf.jar:/Users/frederikkolbel/ITU/fifth semester/Thesis/simpleExample/jpf-core/build/jpf-classes.jar",
                "+vm.args=-ea", "+listener = gov.nasa.jpf.listener.Listener_Uniform_Adapts,gov.nasa.jpf.listener.Listener_For_Counting_States,gov.nasa.jpf.listener.AssertionProperty",
                "+search.class = gov.nasa.jpf.search.Reset_Search",
                "+search_with_reset.k = 50000",
                // "+search_with_reset.probabilities = 0.999 0.001",
                // "+search_with_reset.eps = 0.1",
                "+numberOfThreads = 8",
                "+search.multiple_errors = false",
                "+jpf.report.console.property_violation = error",
                "+report.console.finished = result,statistics,error",
                "+report.unique_errors = true"
        )) {
            ex = new GoogleAuthExample();
            ex.runTransportInstance();
        }
    }


    public static String getClassPath() {
        String userDir = System.getProperty("user.dir");   //
//        System.out.println(userDir);
        String fs = File.separator;  // For / or \ for win/osx, neet help which works, as \ escapes space in absolutep aths on osx. This is where our problem is if we have problem on windows.
        String ps = File.pathSeparator;

        String testClasses = userDir + fs + "build" + fs + "classes" + fs + "java" + fs + "test";
        String mainClasses = userDir + fs + "build" + fs + "classes" + fs + "java" + fs + "main";

        return testClasses + ps + mainClasses;
    }
}
