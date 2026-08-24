package org.gephi.plugins.aiassistant.provider;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CancellationToken {
    private final AtomicBoolean cancelled = new AtomicBoolean();
    private final CopyOnWriteArrayList<Runnable> listeners = new CopyOnWriteArrayList<>();

    public boolean isCancelled() { return cancelled.get(); }
    public void throwIfCancelled() {
        if (cancelled.get()) throw new ProviderException(ProviderException.Kind.CANCELLED, "Operation cancelled");
    }
    public void onCancel(Runnable listener) {
        if (cancelled.get()) listener.run(); else listeners.add(listener);
        if (cancelled.get() && listeners.remove(listener)) listener.run();
    }
    public void cancel() {
        if (cancelled.compareAndSet(false, true)) {
            for (Runnable listener : listeners) listener.run();
            listeners.clear();
        }
    }
}
