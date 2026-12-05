package dev.aserver.motionrp;

import dev.aserver.motionrp.core.Performance;
import dev.aserver.motionrp.core.PerformanceTravel;
import org.bukkit.util.Vector;
import kr.toxicity.model.api.tracker.*;
import org.bukkit.*;
import org.bukkit.entity.Player;

/** Goal clips follow ordinary player physics; HR clips retain stationary playback. */
final class PerformanceScene extends SummonScene {
    private final EntityTracker body;
    private final Performance performance;
    private final String animation;
    private int previousMotion=-1;
    private boolean manualMovement;
    PerformanceScene(MotionPlugin plugin,Player owner,EntityTracker body,Performance performance,String animation){
        super(plugin,owner,"Performance-"+performance.id(),performance.duration());
        this.body=body;this.performance=performance;this.animation=animation;
        body.rotation(()->new ModelRotation(0,performance.goal()?owner.getYaw():origin.getYaw()));
        body.update(TrackerUpdateAction.moveDuration(0));
    }
    @Override public boolean followsMovement(){return performance.goal();}
    @Override String phase(){int time=performance.motionTick(tick);return time<performance.highlight()?"PREPARE":time<performance.ticks()-(performance==Performance.KAZU?10:20)?"CELEBRATE":"RECOVER";}
    @Override void update(){
        int time=performance.motionTick(tick);
        if(previousMotion<0)trace("variant="+animation);
        if(performance.goal())moveActor(time);
        if((performance==Performance.KNEESLIDE || performance==Performance.KNEESLIDE_FAIL) && time>=20 && time<=(performance==Performance.KNEESLIDE_FAIL?60:50) && tick%2==0){
            Location floor=owner.getLocation().clone().subtract(0,.1,0);var block=floor.getBlock();
            if(block.getType().isSolid())for(Player viewer:audience.players())viewer.spawnParticle(Particle.BLOCK,owner.getLocation(),5,.2,.05,.2,.02,block.getBlockData());
        }
        if(performance==Performance.KNEESLIDE_FAIL && crossed(time,28)){particle(owner.getLocation(),Particle.CLOUD,8,.15,.015);sound(owner.getLocation(),Sound.BLOCK_GRASS_BREAK,.65f,.65f);trace("knee catches tick="+tick);}
        if(performance==Performance.KNEESLIDE_FAIL && crossed(time,animation.endsWith("_trip")?51:animation.endsWith("_land")?57:69))sound(owner.getLocation(),Sound.ENTITY_PLAYER_SMALL_FALL,.7f,.8f);
        body.update(TrackerUpdateAction.togglePart(false),b->java.util.Set.of("pri_right_item","pli_left_item").contains(b.name().rawName()));
        if(crossed(time,performance.highlight()) || (performance==Performance.YAMAKAWA && crossed(time,52))){
            if(performance==Performance.RONALDO || performance==Performance.MBAPPE || performance==Performance.KANE || performance==Performance.YAMAKAWA){particle(owner.getLocation(),Particle.CLOUD,6,.2,.02);sound(owner.getLocation(),Sound.ENTITY_PLAYER_SMALL_FALL,.65f,.9f);}
            else sound(owner.getLocation(),Sound.ENTITY_PLAYER_ATTACK_NODAMAGE,.5f,1.2f);
            trace("signature tick="+tick+" motionTick="+time);
        }
        previousMotion=time;
    }
    private boolean crossed(int time,int point){return previousMotion<point&&time>=point;}
    private void moveActor(int time){
        var input=owner.getCurrentInput();
        if(!manualMovement&&(input.isForward()||input.isBackward()||input.isLeft()||input.isRight())){
            manualMovement=true;trace("manual movement takes over");
        }
        // No anchor, flight toggle or position correction: WASD and jumping remain available.
        double speed=PerformanceTravel.forwardSpeed(performance,tick);
        if(!manualMovement&&speed>0){
            double yaw=Math.toRadians(owner.getYaw());
            var horizontal=new Vector(-Math.sin(yaw)*speed,0,Math.cos(yaw)*speed);
            if(owner.wouldCollideUsing(owner.getBoundingBox().shift(horizontal)))horizontal.zero();
            var velocity=owner.getVelocity();velocity.setX(horizontal.getX());velocity.setZ(horizontal.getZ());owner.setVelocity(velocity);
        }
        if((performance==Performance.RONALDO||performance==Performance.KANE)&&crossed(time,24)&&owner.isOnGround()){
            var velocity=owner.getVelocity();velocity.setY(performance==Performance.KANE?.36:.48);owner.setVelocity(velocity);trace("jump impulse tick="+tick);
        }
    }
}
