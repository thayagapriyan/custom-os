package com.mycompany.customos;

import org.mule.runtime.api.store.ObjectStore;
import org.mule.runtime.api.store.ObjectStoreException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * APPROACH 1 – XML-declared Object Store (V1).
 *
 * The store is created by the global <os:object-store name="myCustomStoreV1"/>
 * element in custom-os.xml, which registers it as a Spring bean in the Mule
 * app context.  This class receives the already-created ObjectStore instance
 * from the Mule registry (app.registry['myCustomStoreV1']) and writes into it.
 *
 * Because the store IS in the app context, the OS Connector can read back the
 * value with <os:retrieve objectStore="myCustomStoreV1"/> — no Java read needed.
 *
 * Endpoints:
 *   GET /os/v1/init  →  this class writes the key
 *   GET /os/v1/read  →  OS Connector <os:retrieve> reads the key
 */
public class XmlBasedObjectStoreInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(XmlBasedObjectStoreInitializer.class);

    public static final String DEFAULT_KEY   = "greeting";
    public static final String DEFAULT_VALUE = "Hello from XML-Based ObjectStore! (V1)";

    /**
     * Writes DEFAULT_KEY → DEFAULT_VALUE into the provided ObjectStore.
     *
     * Called via java:invoke with:
     *   method="writeToStore(org.mule.runtime.api.store.ObjectStore)"
     *   arg0: app.registry['myCustomStoreV1']
     *
     * @param objectStore the store instance registered by <os:object-store> in XML
     */
    public String writeToStore(ObjectStore<String> objectStore) throws ObjectStoreException {
        LOGGER.info("[V1-XML] writeToStore() called");

        if (objectStore.contains(DEFAULT_KEY)) {
            String existing = objectStore.retrieve(DEFAULT_KEY);
            LOGGER.info("[V1-XML] Key '{}' already exists: {}", DEFAULT_KEY, existing);
            return "[V1-XML] Key already exists. Value: [" + existing + "]";
        }

        objectStore.store(DEFAULT_KEY, DEFAULT_VALUE);
        LOGGER.info("[V1-XML] Key '{}' stored successfully.", DEFAULT_KEY);
        return "[V1-XML] Key '" + DEFAULT_KEY + "' stored. Value: [" + DEFAULT_VALUE + "]";
    }
}
