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
    @Test void failedSlideCatchesAfterTenRealTicksAndThrowsForward(){
        var p=Performance.KNEESLIDE_FAIL;
        assertEquals(10,Math.ceil(p.highlight()/p.speed())-Math.ceil(20/p.speed()),.001);
        for(int tick=0;tick<=36;tick++)assertEquals(PerformanceTravel.distance(Performance.KNEESLIDE,tick),PerformanceTravel.distance(p,tick),.0001);
        assertTrue(PerformanceTravel.forwardSpeed(p,24)<PerformanceTravel.forwardSpeed(p,28));
        assertTrue(PerformanceTravel.distance(p,66)>PerformanceTravel.distance(p,36)+2);
        assertEquals(0,PerformanceTravel.forwardSpeed(p,44));
        assertEquals(p,Performance.find("goal","slide_fail").orElseThrow());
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
