package dev.aserver.motionrp.core;

/** Distances and jump height in blocks; the model supplies limbs, not duplicate travel. */
public final class PerformanceTravel {
    public static final double SPRINT_SPEED=.31;
    private PerformanceTravel() {}
    public static int runEnd(Performance p){return !p.goal()?0:p==Performance.KNEESLIDE||p==Performance.KNEESLIDE_FAIL||p==Performance.KANE?20:24;}
    public static double forwardSpeed(Performance p,int elapsed){double t=elapsed*p.speed();if(t>=end(p))return 0;return Math.max(0,distance(p,t+p.speed())-distance(p,t))*Math.min(1,(elapsed+1)/3.0);}
    public static int end(Performance p){return p==Performance.RONALDO?46:p==Performance.KNEESLIDE?50:p==Performance.KNEESLIDE_FAIL?66:p==Performance.KANE?40:runEnd(p);}
    public static double distance(Performance p,double tick){
        double t=Math.max(0,tick);
        double stride=SPRINT_SPEED/p.speed();
        if(p==Performance.RONALDO)return Math.min(t,24)*stride+2*Math.clamp((t-24)/22,0,1);
        if(p==Performance.KNEESLIDE_FAIL){
            if(t<=36)return distance(Performance.KNEESLIDE,t);
            double base=distance(Performance.KNEESLIDE,36);
            if(t<=42)return base+.08*(t-36); // knee catches before the upper body carries on
            double f=Math.clamp((t-42)/24,0,1);return base+.48+2.6*(2*f-f*f);
        }
        if(p==Performance.KNEESLIDE){if(t<=20)return stride*t;double f=Math.min(1,(t-20)/30);return stride*20+4*(2*f-f*f);}
        if(p.goal())return stride*Math.min(24,t)+(p==Performance.KANE?1.5*Math.clamp((t-24)/16,0,1):0);
        return 0;
    }
    public static double height(Performance p,int tick){return p==Performance.RONALDO && tick>24 && tick<46?1.2*Math.sin(Math.PI*(tick-24)/22):0;}
    public static double yaw(Performance p,int tick){return p==Performance.RONALDO?180*Math.clamp((tick-24)/22.0,0,1):0;}
}
