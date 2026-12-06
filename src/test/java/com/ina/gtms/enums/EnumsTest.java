package com.ina.gtms.enums;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;


class EnumsTest {

    @Test
    void testAcquirerTnxStatus(){
        Assertions.assertNotNull(AcquirerTnxStatus.PP);
        Assertions.assertNotNull(AcquirerTnxStatus.XML);
        Assertions.assertNotNull(AcquirerTnxStatus.ACTIVE);
        Assertions.assertNotNull(AcquirerTnxStatus.DELETED);
        Assertions.assertNotNull(AcquirerTnxStatus.JSON);
    }

    @Test
    void testActionType(){
        Assertions.assertNotNull(ActionType.NONE);
        Assertions.assertNotNull(ActionType.REBOOT);
        Assertions.assertNotNull(ActionType.RESTART);
    }

    @Test
    void testPlatformType(){
        Assertions.assertNotNull(PlatformType.ANDROID);
        Assertions.assertNotNull(PlatformType.RTOS);
        Assertions.assertNotNull(PlatformType.LINUX);
    }

}
