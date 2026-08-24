package org.gephi.plugins.aiassistant.safety;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

public final class SwingConfirmationService implements ConfirmationService {
    public record Pending(Request request, CompletableFuture<Boolean> decision) { public void accept(){decision.complete(true);}public void refuse(){decision.complete(false);} }
    private volatile Consumer<Pending> presenter;
    public void setPresenter(Consumer<Pending> presenter){this.presenter=presenter;}
    @Override public CompletableFuture<Boolean> confirm(Request request,Duration timeout){CompletableFuture<Boolean> future=new CompletableFuture<>();Consumer<Pending> p=presenter;if(p==null){future.complete(false);return future;}SwingUtilities.invokeLater(()->p.accept(new Pending(request,future)));return future.orTimeout(timeout.toMillis(),java.util.concurrent.TimeUnit.MILLISECONDS).exceptionally(e->false);}
}
