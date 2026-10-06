package com.keraster.alarmybridge;
import org.junit.Test;
import static org.junit.Assert.*;
public class AlarmRuleTest {
    @Test public void neverTriggerBeforeCalibration() { assertFalse(AlarmRule.matches(AlarmRule.PACKAGE,"alarm",1001,false,null,1001)); }
    @Test public void matchesOnlyLearnedAlarm() {
        assertTrue(AlarmRule.matches(AlarmRule.PACKAGE,"alarm",1001,false,"alarm",1001));
        assertFalse(AlarmRule.matches("other.app","alarm",1001,false,"alarm",1001));
        assertFalse(AlarmRule.matches(AlarmRule.PACKAGE,"news",1001,false,"alarm",1001));
        assertFalse(AlarmRule.matches(AlarmRule.PACKAGE,"alarm",2000,false,"alarm",1001));
        assertFalse(AlarmRule.matches(AlarmRule.PACKAGE,"alarm",1001,true,"alarm",1001));
    }
    @Test public void lateStartCannotOverrideNewerStop() {
        assertFalse(AlarmRule.acceptRevision(20,19));
        assertFalse(AlarmRule.acceptRevision(20,20));
        assertTrue(AlarmRule.acceptRevision(20,21));
    }
}
