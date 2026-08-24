package org.gephi.plugins.aiassistant.safety;

import java.util.Optional;

public interface SecretStore {
    void save(String id, char[] secret, String description);
    Optional<char[]> read(String id);
    void delete(String id);
}
