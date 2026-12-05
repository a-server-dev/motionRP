package dev.aserver.motionrp.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GoalMessageTest {
    @Test void parsesScorerFromPlainAndFormattedAnnouncements(){
        assertEquals("EmeraldREX91",GoalMessage.scorer("GOAL! 得点者: EmeraldREX91").orElseThrow());
        assertEquals("e1zman",GoalMessage.scorer("§6GOAL! §f得点者： e1zman\n").orElseThrow());
        assertEquals("Player_123",GoalMessage.scorer(" GOAL!  得点者: Player_123 ").orElseThrow());
    }
    @Test void rejectsChatPrefixesOtherMessagesAndMalformedNames(){
        for(String text:new String[]{"<Player> GOAL! 得点者: Player","[CHAT] GOAL! 得点者: Player","GOAL! 得点者: Player extra","GOAL! 得点者: ","GOAL! 得点者: Not-A-Name","GOAL! 得点者: Player12345678901x","得点者: Player","NOT GOAL! 得点者: Player"})assertTrue(GoalMessage.scorer(text).isEmpty(),text);
        assertTrue(GoalMessage.scorer(null).isEmpty());
    }
}
