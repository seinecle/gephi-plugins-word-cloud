package org.gephi.plugins.aiassistant.safety;

import java.util.Arrays;
import java.util.Optional;
import org.netbeans.api.keyring.Keyring;

public final class NetBeansSecretStore implements SecretStore {
    private static String key(String id) { return "text2gephi." + id; }
    @Override public void save(String id, char[] secret, String description) {
        // Keyring.save is asynchronous and later wipes the array it receives. Never pass
        // the UI-owned array: callers are expected to clear that array immediately.
        char[] keyringOwned = copyForSave(secret);
        try { Keyring.save(key(id), keyringOwned, description); }
        catch (RuntimeException exception) { Arrays.fill(keyringOwned, '\0'); throw exception; }
    }
    static char[] copyForSave(char[] secret) { return secret.clone(); }
    @Override public Optional<char[]> read(String id) { char[] value = Keyring.read(key(id)); return Optional.ofNullable(value); }
    @Override public void delete(String id) { Keyring.delete(key(id)); }
}
