package dev.aserver.motionrp.core;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AutoViewScopeTest {
    @Test void requiresBothExactNames(){
        assertTrue(AutoViewScope.matches("test","world"));
        assertFalse(AutoViewScope.matches("main","world"));
        assertFalse(AutoViewScope.matches("test","world_nether"));
        assertFalse(AutoViewScope.matches("test","other"));
        assertFalse(AutoViewScope.matches("","world"));
        assertFalse(AutoViewScope.matches(null,"world"));
    }
}
