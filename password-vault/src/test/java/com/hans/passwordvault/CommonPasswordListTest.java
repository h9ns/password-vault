package com.hans.passwordvault;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class CommonPasswordListTest {

    @Test
    void defaultListKnowsCommonPasswordsIgnoringCase() {
        CommonPasswordList list = new CommonPasswordList();
        assertTrue(list.contains("password"));
        assertTrue(list.contains("PassWord"));
        assertTrue(list.contains("123456"));
    }

    @Test
    void randomPasswordIsNotCommon() {
        assertFalse(new CommonPasswordList().contains("xK9#mQ2$vL7!"));
    }

    @Test
    void nullIsNotCommon() {
        assertFalse(new CommonPasswordList().contains(null));
    }

    @Test
    void customListIsUsedInsteadOfTheDefault() {
        CommonPasswordList list = new CommonPasswordList(List.of("Hunter2"));
        assertTrue(list.contains("hunter2"));
        assertFalse(list.contains("password"));
    }
}
