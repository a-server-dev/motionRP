package dev.aserver.motionrp.core;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PerformanceTest {
    @Test void travelRunsThenJumpsAndTurnsWhileSlidingDecelerates(){
        assertEquals(4.96,PerformanceTravel.distance(Performance.RONALDO,24),.001);
        assertEquals(0,PerformanceTravel.height(Performance.RONALDO,24));
        assertEquals(1.2,PerformanceTravel.height(Performance.RONALDO,35),.001);
        assertEquals(6.96,PerformanceTravel.distance(Performance.RONALDO,46),.001);
        assertEquals(0,PerformanceTravel.height(Performance.RONALDO,46));
        assertEquals(180,PerformanceTravel.yaw(Performance.RONALDO,112));
        assertEquals(8.133333,PerformanceTravel.distance(Performance.KNEESLIDE,50),.001);
        double first=PerformanceTravel.distance(Performance.KNEESLIDE,25)-PerformanceTravel.distance(Performance.KNEESLIDE,20);
        double last=PerformanceTravel.distance(Performance.KNEESLIDE,50)-PerformanceTravel.distance(Performance.KNEESLIDE,45);
        assertTrue(first>last && last>0);
    }
    @Test void goalCadenceIsFasterButHrTimingIsUnchanged(){
        for(var p:Performance.values()){
            assertEquals(p.goal()?1.5:1.0,p.speed());
            assertEquals((int)Math.ceil(p.ticks()/p.speed()),p.duration());
            assertEquals(p.ticks(),p.motionTick(p.duration()));
            if(p.goal()){assertEquals(.31,PerformanceTravel.forwardSpeed(p,3),.0001);assertTrue(PerformanceTravel.forwardSpeed(p,0)<PerformanceTravel.forwardSpeed(p,3));}
            else assertEquals(0,PerformanceTravel.forwardSpeed(p,3));
        }
        assertEquals(Performance.KANE,Performance.find("goal","harry_kane").orElseThrow());
        assertTrue(Performance.find("hr","kane").isEmpty());
    }
    @Test void failedSlideCatchesAfterFiveRealTicksAndThrowsForward(){
        var p=Performance.KNEESLIDE_FAIL;
        assertEquals(5,Math.ceil(p.highlight()/p.speed())-Math.ceil(20/p.speed()),.001);
        for(int tick=0;tick<=28;tick++)assertEquals(PerformanceTravel.distance(Performance.KNEESLIDE,tick),PerformanceTravel.distance(p,tick),.0001);
        assertTrue(PerformanceTravel.forwardSpeed(p,19)<PerformanceTravel.forwardSpeed(p,24));
        assertTrue(PerformanceTravel.distance(p,60)>PerformanceTravel.distance(p,28)+2);
        assertEquals(0,PerformanceTravel.forwardSpeed(p,40));
        assertEquals(p,Performance.find("goal","slide_fail").orElseThrow());
    }
    @Test void failedSlideVariantsShareOnePublicEntry(){
        var p=Performance.KNEESLIDE_FAIL;
        assertEquals(List.of("kneeslide_fail","kneeslide_fail_land","kneeslide_fail_trip"),p.animations());
        for(int i=0;i<3;i++)assertEquals(p,Performance.fromAnimation(p.animation(i)).orElseThrow());
        assertTrue(Performance.find("goal","kneeslide_fail_land").isEmpty());
        assertTrue(Performance.find("goal","kneeslide_fail_trip").isEmpty());
        assertEquals(6,Performance.choices("goal").size());
    }
    @Test void commandCategoriesStaySeparateAndAliasesAreCaseInsensitive() {
        assertEquals(List.of(Performance.RONALDO,Performance.KNEESLIDE,Performance.KNEESLIDE_FAIL,Performance.KAZU,Performance.MBAPPE,Performance.KANE),Performance.choices("goal"));
        assertEquals(List.of(Performance.DESTASHA,Performance.YAMAKAWA,Performance.MATSUDA),Performance.choices("hr"));
        assertEquals(Performance.RONALDO,Performance.find("goal","SIU").orElseThrow());
        assertEquals(Performance.YAMAKAWA,Performance.find("hr","DOSUKOI").orElseThrow());
        assertEquals(Performance.MATSUDA,Performance.find("hr","ATSUO").orElseThrow());
        assertTrue(Performance.find("goal","yamakawa").isEmpty());
        assertTrue(Performance.find("hr","ronaldo").isEmpty());
        assertTrue(Performance.find("goal","unknown").isEmpty());
    }
}
