package com.electrofurniture.desktop.core.event;

import javafx.application.Platform;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {

    private static final Map<Class<?>, List<Consumer<?>>> subscribers = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T> void subscribe(Class<T> eventType, Consumer<T> handler) {
        subscribers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>())
                   .add((Consumer<Object>) handler);
    }

    @SuppressWarnings("unchecked")
    public static <T> void publish(T event) {
        if (event == null) return;
        List<Consumer<?>> handlers = subscribers.get(event.getClass());
        if (handlers != null) {
            for (Consumer<?> handler : handlers) {
                Consumer<Object> casted = (Consumer<Object>) handler;
                if (Platform.isFxApplicationThread()) {
                    casted.accept(event);
                } else {
                    Platform.runLater(() -> casted.accept(event));
                }
            }
        }
    }
}
