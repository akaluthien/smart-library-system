package com.smartlibrary.util;

import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Veritabanı ve servis çağrılarını JavaFX UI thread'ini bloklamadan arka planda çalıştırır.
 */
public final class AsyncTaskUtil {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "smart-library-ui-worker");
        t.setDaemon(true);
        return t;
    });

    private static final AtomicInteger ACTIVE_COUNT = new AtomicInteger(0);
    private static volatile Consumer<Boolean> loadingListener;

    private AsyncTaskUtil() {
    }

    public static void setLoadingListener(Consumer<Boolean> listener) {
        loadingListener = listener;
        notifyLoading(ACTIVE_COUNT.get() > 0);
    }

    public static <T> void runAsync(Supplier<T> supplier, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        incrementActive();
        Task<T> task = new Task<>() {
            @Override
            protected T call() {
                return supplier.get();
            }
        };
        task.setOnSucceeded(e -> {
            decrementActive();
            if (onSuccess != null) {
                onSuccess.accept(task.getValue());
            }
        });
        task.setOnFailed(e -> {
            decrementActive();
            if (onError != null) {
                onError.accept(task.getException());
            }
        });
        task.setOnCancelled(e -> decrementActive());
        EXECUTOR.submit(task);
    }

    public static void runAsyncVoid(Runnable action, Runnable onSuccess, Consumer<Throwable> onError) {
        runAsync(() -> {
            action.run();
            return null;
        }, v -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onError);
    }

    private static void incrementActive() {
        if (ACTIVE_COUNT.incrementAndGet() == 1) {
            notifyLoading(true);
        }
    }

    private static void decrementActive() {
        int remaining = ACTIVE_COUNT.updateAndGet(c -> Math.max(0, c - 1));
        if (remaining == 0) {
            notifyLoading(false);
        }
    }

    private static void notifyLoading(boolean loading) {
        Consumer<Boolean> listener = loadingListener;
        if (listener == null) {
            return;
        }
        try {
            if (Platform.isFxApplicationThread()) {
                listener.accept(loading);
            } else {
                Platform.runLater(() -> listener.accept(loading));
            }
        } catch (IllegalStateException ignored) {
            // Headless unit test ortamında JavaFX Toolkit başlatılmamış olabilir.
        }
    }

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }
}
