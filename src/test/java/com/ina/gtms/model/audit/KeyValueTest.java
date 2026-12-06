package com.ina.gtms.model.audit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeyValueTest {

    @Test
    void testKeyValueConstructorsAndGetters() {
        KeyValue<String> kv = new KeyValue<>("key1", "val1");
        assertEquals("key1", kv.getKey());
        assertEquals("val1", kv.getValue());

        KeyValue<String> kvBuilt = KeyValue.<String>builder()
                .key("k")
                .value("v")
                .build();
        assertEquals("k", kvBuilt.getKey());
        assertEquals("v", kvBuilt.getValue());
    }

    @Test
    void testCompareTo() {
        KeyValue<String> kv1 = new KeyValue<>("apple", "1");
        KeyValue<String> kv2 = new KeyValue<>("banana", "2");
        KeyValue<String> kv3 = new KeyValue<>("apple", "3");
        KeyValue<String> kvNull1 = new KeyValue<>(null, "4");
        KeyValue<String> kvNull2 = new KeyValue<>(null, "5");

        assertTrue(kv1.compareTo(kv2) < 0);
        assertTrue(kv2.compareTo(kv1) > 0);
        assertEquals(0, kv1.compareTo(kv3));
        assertEquals(0, kvNull1.compareTo(kvNull2));
        assertEquals(-1, kvNull1.compareTo(kv1));
        assertEquals(1, kv1.compareTo(kvNull1));
    }

    @Test
    void testEqualsAndHashCode() {
        KeyValue<String> kv1 = new KeyValue<>("key1", "val1");
        KeyValue<String> kv2 = new KeyValue<>("key1", "differentVal");
        KeyValue<String> kv3 = new KeyValue<>("key2", "val1");
        KeyValue<String> kvNull = new KeyValue<>(null, "val");

        assertEquals(kv1, kv1);
        assertEquals(kv1, kv2);
        assertNotEquals(kv1, kv3);
        assertNotEquals(null, kv1);
        assertNotEquals(kv1, kvNull);

        assertEquals(kv1.hashCode(), kv2.hashCode());
        assertEquals(0, kvNull.hashCode());
    }
}
