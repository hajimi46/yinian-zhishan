package cn.yinian.admin.service;

import cn.yinian.admin.common.BizException;
import cn.yinian.admin.util.ActivityStatusMachine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for the activity status state machine (spec section 5). */
class ActivityStatusMachineTest {

    @Test
    void legalTransitions() {
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("draft", "published"));
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("published", "ongoing"));
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("ongoing", "finished"));
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("draft", "cancelled"));
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("published", "cancelled"));
        assertDoesNotThrow(() -> ActivityStatusMachine.assertTransition("ongoing", "cancelled"));
    }

    @Test
    void illegalTransitions() {
        assertThrows(BizException.class, () -> ActivityStatusMachine.assertTransition("finished", "published"));
        assertThrows(BizException.class, () -> ActivityStatusMachine.assertTransition("cancelled", "draft"));
        assertThrows(BizException.class, () -> ActivityStatusMachine.assertTransition("draft", "finished"));
        assertThrows(BizException.class, () -> ActivityStatusMachine.assertTransition("ongoing", "published"));
    }

    @Test
    void editableRule() {
        assertTrue(ActivityStatusMachine.editable("draft"));
        assertTrue(ActivityStatusMachine.editable("published"));
        assertFalse(ActivityStatusMachine.editable("finished"));
        assertFalse(ActivityStatusMachine.editable("cancelled"));
    }
}
