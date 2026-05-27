package itc.healthtrackapp.controller;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.scene.control.Label;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class Fx {
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "healthtrack-bg");
        thread.setDaemon(true);
        return thread;
    });

    private Fx() {
    }

    static <T> void runAsync(CallableWork<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));
        EXECUTOR.submit(task);
    }

    static void show(Label label, String message) {
        Platform.runLater(() -> {
            label.setText(message);
            label.setVisible(true);
            label.setManaged(true);
        });
    }

    @FunctionalInterface
    interface CallableWork<T> {
        T call() throws Exception;
    }
}
