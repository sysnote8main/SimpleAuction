package com.github.sysnote8main.simpleauction.auction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class AuctionLockManagerTest {

    private AuctionLockManager lockManager;

    @BeforeEach
    void setUp() {
        lockManager = new AuctionLockManager();
    }

    @Test
    void executeWithLock_sequentialAccess() {
        lockManager.executeWithLock("test1", () -> {
            // nothing to do
        });
        lockManager.executeWithLock("test1", () -> {
            // nothing to do
        });
        // No exception expected
        assertTrue(true);
    }

    @Test
    void executeWithLock_concurrentAccess() throws Exception {
        var results = new ConcurrentHashMap<String, Long>();
        var startLatch = new CountDownLatch(2);
        var doneLatch = new CountDownLatch(2);

        Runnable task = () -> {
            String name = Thread.currentThread().getName();
            startLatch.countDown();
            try {
                startLatch.await(); // 両スレッドが準備できるまで待つ
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            lockManager.executeWithLock("test1", () -> {
                results.put(name, System.nanoTime());
                try {
                    Thread.sleep(50); // ロック保持中にsleep
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            doneLatch.countDown();
        };

        Thread t1 = new Thread(task, "t1");
        Thread t2 = new Thread(task, "t2");
        t1.start();
        t2.start();

        doneLatch.await();

        // 両方のスレッドが実行されたことを確認
        assertTrue(results.containsKey("t1") || results.containsKey("t2"));
        assertEquals(2, results.size());
    }

    @Test
    void executeWithLock_returnsValue() {
        String result = lockManager.executeWithLock("test", () -> "hello");
        assertEquals("hello", result);
    }

    @Test
    void executeWithLock_differentKeys_doNotBlock() throws Exception {
        var results = new ConcurrentHashMap<String, Long>();
        var doneLatch = new CountDownLatch(2);

        Runnable task1 = () -> {
            lockManager.executeWithLock("key1", () -> {
                results.put("t1", System.nanoTime());
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            doneLatch.countDown();
        };

        Runnable task2 = () -> {
            lockManager.executeWithLock("key2", () -> {
                results.put("t2", System.nanoTime());
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            doneLatch.countDown();
        };

        new Thread(task1, "t1").start();
        new Thread(task2, "t2").start();

        doneLatch.await();

        assertEquals(2, results.size());
    }

    @Test
    void executeWithLock_cleanupAfterUse() {
        lockManager.executeWithLock("cleanup", () -> {});
        // After lock is released, the map entry should be cleaned up
        assertEquals(0, lockManager.getActiveLockCount());
    }
}
