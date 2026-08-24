package org.gephi.plugins.aiassistant.safety;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemorySecretStore implements SecretStore {
    private final Map<String, char[]> values = new ConcurrentHashMap<>();
    @Override public void save(String id, char[] secret, String description) { char[] old = values.put(id, secret.clone()); if (old != null) Arrays.fill(old, '\0'); }
    @Override public Optional<char[]> read(String id) { char[] value = values.get(id); return value == null ? Optional.empty() : Optional.of(value.clone()); }
    @Override public void delete(String id) { char[] old = values.remove(id); if (old != null) Arrays.fill(old, '\0'); }
}
