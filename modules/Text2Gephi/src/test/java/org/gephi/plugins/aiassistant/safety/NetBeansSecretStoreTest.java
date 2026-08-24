package org.gephi.plugins.aiassistant.safety;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class NetBeansSecretStoreTest {
    @Test void keyringReceivesAnIndependentArray() {
        char[] uiOwned = "test-key".toCharArray();
        char[] keyringOwned = NetBeansSecretStore.copyForSave(uiOwned);
        try {
            assertNotSame(uiOwned, keyringOwned);
            Arrays.fill(uiOwned, '\0');
            assertArrayEquals("test-key".toCharArray(), keyringOwned);
        } finally {
            Arrays.fill(keyringOwned, '\0');
        }
    }
}
