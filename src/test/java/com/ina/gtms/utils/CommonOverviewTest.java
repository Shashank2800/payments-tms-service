package com.ina.gtms.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CommonOverviewTest {

    @Test
    void testCommonOverviewBuilder() {
        CommonOverview commonOverview = CommonOverview.builder()
                .name("name")
                .count(100L)
                .build();
        assertNotNull(commonOverview);
        assertEquals("name", commonOverview.getName());
    }

    @Test
    void testCommonOverviewAllArgsConstructor() {
        CommonOverview commonOverview = new CommonOverview("name", 100L);
        assertNotNull(commonOverview);
        assertEquals("name", commonOverview.getName());
    }

    @Test
    void testCommonOverviewNoArgsConstructor() {
        CommonOverview commonOverview = new CommonOverview();
        commonOverview.setName("name");
        commonOverview.setCount(100L);
        assertNotNull(commonOverview);
        assertNotNull(commonOverview.getName());
        assertNotNull(commonOverview.getCount());
    }
}
