package com.mycompany.customos;

import java.util.concurrent.TimeUnit;

import org.mule.runtime.api.store.ObjectStore;
import org.mule.runtime.api.store.ObjectStoreException;
import org.mule.runtime.api.store.ObjectStoreManager;
import org.mule.runtime.api.store.ObjectStoreSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * APPROACH 2 – Fully Java-managed Object Store (V2).
 *
 * This class receives Mule's ObjectStoreManager (via constructor injection from
 * app.registry['_muleObjectStoreManager']) and a dynamic store name, then
 * creates the store entirely in Java using ObjectStoreManager.getOrCreateObjectStore().
 *
 * Endpoints:
 *   GET /os/v2/init?storeName=xxx&key=yyy&value=zzz  →  writeToStore(key, value)
 *   GET /os/v2/read?storeName=xxx&key=yyy            →  readFromStore(key)
 */
public class JavaBasedObjectStoreInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(JavaBasedObjectStoreInitializer.class);

    private final ObjectStoreManager objectStoreManager;
    private final String storeName;

    /**
     * Constructor — receives ObjectStoreManager and storeName.
     *
     * In Mule XML (java:new):
     *   constructor="JavaBasedObjectStoreInitializer(org.mule.runtime.api.store.ObjectStoreManager, String)"
     *   arg0: app.registry['_muleObjectStoreManager']
     *   arg1: vars.storeName
     */
    public JavaBasedObjectStoreInitializer(ObjectStoreManager objectStoreManager, String storeName) {
        this.objectStoreManager = objectStoreManager;
        this.storeName = storeName;
    }

    private ObjectStore<String> getStore() throws ObjectStoreException {
        long ttlInMillis = TimeUnit.MINUTES.toMillis(30L);
        long intervalInMillis = TimeUnit.MINUTES.toMillis(10L);
        return objectStoreManager.getOrCreateObjectStore(
            this.storeName,
            ObjectStoreSettings.builder()
                .persistent(true)
                .entryTtl(ttlInMillis)
                .expirationInterval(intervalInMillis)
                .maxEntries(100)
                .build()
        );
    }

    /**
     * Writes a key-value pair to the store.
     * If the key already exists, it is updated with the new value.
     *
     * Called via: java:invoke method="writeToStore(String, String)"
     */
    public String writeToStore(String key, String value) throws ObjectStoreException {
        LOGGER.info("[V2-Java] writeToStore() — store='{}', key='{}', value='{}'", this.storeName, key, value);
        ObjectStore<String> store = getStore();

        if (store.contains(key)) {
            String existing = store.retrieve(key);
            LOGGER.info("[V2-Java] Key '{}' already exists with value '{}'. Updating to '{}'.", key, existing, value);
            store.remove(key);
            store.store(key, value);
            return "[V2-Java] Key '" + key + "' updated in '" + this.storeName + "'. Old: [" + existing + "], New: [" + value + "]";
        }

        store.store(key, value);
        LOGGER.info("[V2-Java] Key '{}' stored in '{}'.", key, this.storeName);
        return "[V2-Java] Key '" + key + "' stored in '" + this.storeName + "'. Value: [" + value + "]";
    }

    /**
     * Reads a key from the store.
     *
     * Called via: java:invoke method="readFromStore(String)"
     */
    public String readFromStore(String key) throws ObjectStoreException {
        LOGGER.info("[V2-Java] readFromStore() — store='{}', key='{}'", this.storeName, key);
        ObjectStore<String> store = getStore();

        if (!store.contains(key)) {
            LOGGER.warn("[V2-Java] Key '{}' not found in store '{}'.", key, this.storeName);
            return "[V2-Java] Key '" + key + "' not found in store '" + this.storeName + "'. Call /os/v2/init first.";
        }

        String value = store.retrieve(key);
        LOGGER.info("[V2-Java] Key '{}' = {}", key, value);
        return "[V2-Java] Key '" + key + "' = [" + value + "] (store: " + this.storeName + ")";
    }
}
