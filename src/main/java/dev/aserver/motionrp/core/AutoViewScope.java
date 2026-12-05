package dev.aserver.motionrp.core;

/** Proxy backend identity and Bukkit world name must both match. */
public final class AutoViewScope {
    private AutoViewScope(){}
    public static boolean matches(String server,String world){return "test".equals(server)&&"world".equals(world);}
}
