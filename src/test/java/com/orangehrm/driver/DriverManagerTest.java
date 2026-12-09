package com.orangehrm.driver;

import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

@Feature("Framework")
@Story("Browser")
@Test(groups = "framework")
public class DriverManagerTest {

    @AfterMethod(alwaysRun = true)
    public void releaseDriver() {
        DriverManager.quitDriver();
    }

    @Test
    public void shouldGiveEachThreadItsOwnDriver() throws Exception {
        CyclicBarrier allSet = new CyclicBarrier(2);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(() -> keepsOwnDriver(allSet), threads);
            CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(() -> keepsOwnDriver(allSet), threads);
            assertTrue(first.get(10, TimeUnit.SECONDS), "First thread should see the driver it set");
            assertTrue(second.get(10, TimeUnit.SECONDS), "Second thread should see the driver it set");
        } finally {
            threads.shutdownNow();
        }
    }

    @Test
    public void shouldQuitAndForgetDriver() {
        AtomicInteger quits = new AtomicInteger();
        DriverManager.setDriver(fakeDriver(quits));

        DriverManager.quitDriver();

        assertEquals(quits.get(), 1, "Browser should be closed once");
        assertTrue(DriverManager.currentDriver().isEmpty(), "Thread should have no browser after quit");
        assertThrows(IllegalStateException.class, DriverManager::getDriver);
    }

    @Test
    public void shouldRefuseSecondDriverOnSameThread() {
        DriverManager.setDriver(fakeDriver(new AtomicInteger()));

        assertThrows(IllegalStateException.class, () -> DriverManager.setDriver(fakeDriver(new AtomicInteger())));
    }

    /**
     * Sets a driver, waits until the other thread has set its own, then checks that this thread still sees its own.
     */
    private static boolean keepsOwnDriver(CyclicBarrier allSet) {
        WebDriver driver = fakeDriver(new AtomicInteger());
        DriverManager.setDriver(driver);
        try {
            allSet.await(5, TimeUnit.SECONDS);
            assertSame(DriverManager.getDriver(), driver);
            return true;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            DriverManager.quitDriver();
        }
    }

    /**
     * A driver without a browser that counts calls to {@code quit()}.
     */
    private static WebDriver fakeDriver(AtomicInteger quits) {
        return (WebDriver) Proxy.newProxyInstance(WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "quit" -> {
                        quits.incrementAndGet();
                        yield null;
                    }
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "FakeDriver@" + Integer.toHexString(System.identityHashCode(proxy));
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
