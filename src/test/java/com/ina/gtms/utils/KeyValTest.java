package com.ina.gtms.utils;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class KeyValTest {

    UUID uuid = UUID.randomUUID();

    @Test
    void testKeyValBuilder(){
        KeyVal keyVal = KeyVal.builder()
                .id(uuid)
                .name("key")
                .build();
        Assertions.assertNotNull(keyVal);
        Assertions.assertEquals("key", keyVal.getName());
    }

    @Test
    void testKeyValAllArgsConstructor() {
        KeyVal keyVal = new KeyVal(uuid,"key");
        Assertions.assertNotNull(keyVal);
        Assertions.assertEquals("key", keyVal.getName());
    }

    @Test
    void testKeyValNoArgsConstructor() {
        KeyVal keyVal = new KeyVal();
        keyVal.setId(uuid);
        keyVal.setName("key");
        Assertions.assertNotNull(keyVal);
        Assertions.assertNotNull(keyVal.getName());
        Assertions.assertNotNull(keyVal.getId());
        Assertions.assertEquals("key", keyVal.getName());
    }

}
