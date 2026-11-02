package io.github.dirtyredz.evileyetweaks.settings.server;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SettingsEditPolicyTest {
    @Test void hostWithoutCheatsAndRemoteOperatorsOnly(){
        assertTrue(SettingsEditPolicy.mayEdit(true,true,0));
        assertFalse(SettingsEditPolicy.mayEdit(true,false,0));
        assertFalse(SettingsEditPolicy.mayEdit(false,true,1));
        assertTrue(SettingsEditPolicy.mayEdit(false,false,2));
    }
}

