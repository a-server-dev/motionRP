package dev.aserver.motionrp.core;

import java.util.Optional;
import java.util.regex.Pattern;

/** Plain server announcement, never a player's signed chat message. */
public final class GoalMessage {
    private static final Pattern COLOR=Pattern.compile("§[0-9A-FK-ORX]",Pattern.CASE_INSENSITIVE);
    private static final Pattern GOAL=Pattern.compile("^\\s*GOAL!\\s*得点者\\s*[:：]\\s*([A-Za-z0-9_]{1,16})\\s*$");
    private GoalMessage(){}
    public static Optional<String> scorer(String message){
        if(message==null)return Optional.empty();
        var match=GOAL.matcher(COLOR.matcher(message).replaceAll(""));
        return match.matches()?Optional.of(match.group(1)):Optional.empty();
    }
}
