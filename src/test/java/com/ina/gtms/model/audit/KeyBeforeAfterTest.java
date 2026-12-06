package com.ina.gtms.model.audit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeyBeforeAfterTest {

    @Test
    void testKeyBeforeAfterConstructorsAndProperties() {
        KeyBeforeAfter kba = new KeyBeforeAfter();
        kba.setKey("status");
        kba.setBefore("INACTIVE");
        kba.setAfter("ACTIVE");

        assertEquals("status", kba.getKey());
        assertEquals("INACTIVE", kba.getBefore());
        assertEquals("ACTIVE", kba.getAfter());

        KeyBeforeAfter built = KeyBeforeAfter.builder()
                .key("name")
                .before("old")
                .after("new")
                .build();
        assertEquals("name", built.getKey());
        assertEquals("old", built.getBefore());
        assertEquals("new", built.getAfter());

        KeyBeforeAfter allArgs = new KeyBeforeAfter("phone", "111", "222");
        assertEquals("phone", allArgs.getKey());
        assertEquals("111", allArgs.getBefore());
        assertEquals("222", allArgs.getAfter());

        assertNotNull(allArgs.toString());
        assertEquals(new KeyBeforeAfter("phone", "111", "222"), allArgs);
        assertEquals(allArgs.hashCode(), new KeyBeforeAfter("phone", "111", "222").hashCode());
    }

    @Test
    void testCompareTo() {
        KeyBeforeAfter k1 = new KeyBeforeAfter("alpha", "1", "2");
        KeyBeforeAfter k2 = new KeyBeforeAfter("beta", "1", "2");
        KeyBeforeAfter k3 = new KeyBeforeAfter("alpha", "9", "9");

        assertTrue(k1.compareTo(k2) < 0);
        assertTrue(k2.compareTo(k1) > 0);
        assertEquals(0, k1.compareTo(k3));
        assertThrows(NullPointerException.class, () -> k1.compareTo(null));
    }
}
