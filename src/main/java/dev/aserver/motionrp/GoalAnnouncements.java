package dev.aserver.motionrp;

import dev.aserver.motionrp.core.GoalMessage;
import io.netty.channel.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import java.lang.reflect.Method;
import java.util.*;

/** Observes outbound system chat only; leaves packets and other plugins' handlers intact. */
final class GoalAnnouncements implements Listener,AutoCloseable {
    private static final String HANDLER="motionrp_goal_announcements";
    private final MotionPlugin plugin;
    private final PerformanceCommands performances;
    private final Map<UUID,Channel> channels=new HashMap<>();
    private final Map<UUID,Integer> lastGoal=new HashMap<>();
    private final Class<?> systemChat;
    private final Method content,text,overlay;
    private volatile boolean closed;
    GoalAnnouncements(MotionPlugin plugin,PerformanceCommands performances)throws ReflectiveOperationException{
        this.plugin=plugin;this.performances=performances;
        systemChat=Class.forName("net.minecraft.network.protocol.game.ClientboundSystemChatPacket");
        content=systemChat.getMethod("content");overlay=systemChat.getMethod("overlay");
        text=Class.forName("net.minecraft.network.chat.Component").getMethod("getString");
        Bukkit.getPluginManager().registerEvents(this,plugin);
        for(Player player:Bukkit.getOnlinePlayers())attach(player);
    }
    @EventHandler public void join(PlayerJoinEvent event){attach(event.getPlayer());}
    @EventHandler public void quit(PlayerQuitEvent event){detach(event.getPlayer().getUniqueId());lastGoal.remove(event.getPlayer().getUniqueId());}
    private void attach(Player player){
        UUID id=player.getUniqueId();String name=player.getName();
        try{
            Object handle=player.getClass().getMethod("getHandle").invoke(player);
            Object listener=handle.getClass().getField("connection").get(handle);
            Object connection=listener.getClass().getField("connection").get(listener);
            Channel channel=(Channel)connection.getClass().getField("channel").get(connection);
            channels.put(id,channel);
            channel.eventLoop().execute(()->{
                if(closed||!channel.isOpen())return;
                var pipeline=channel.pipeline();if(pipeline.get(HANDLER)!=null)pipeline.remove(HANDLER);
                pipeline.addBefore("packet_handler",HANDLER,new ChannelOutboundHandlerAdapter(){
                    @Override public void write(ChannelHandlerContext context,Object packet,ChannelPromise promise)throws Exception{
                        try{
                            if(!closed&&systemChat.isInstance(packet)&&!((Boolean)overlay.invoke(packet))){
                                String message=(String)text.invoke(content.invoke(packet));
                                if(GoalMessage.scorer(message).filter(name::equalsIgnoreCase).isPresent()){
                                    try{Bukkit.getScheduler().runTask(plugin,()->trigger(id,channel));}
                                    catch(org.bukkit.plugin.IllegalPluginAccessException ignored){} // shutdown raced the packet
                                }
                            }
                        }catch(ReflectiveOperationException ignored){} // observation must never break message delivery
                        context.write(packet,promise);
                    }
                });
            });
        }catch(ReflectiveOperationException|RuntimeException error){plugin.getLogger().warning("Could not observe goal announcements for "+name+": "+error.getMessage());}
    }
    private void trigger(UUID id,Channel source){
        if(closed||channels.get(id)!=source)return;
        Player player=Bukkit.getPlayer(id);if(player==null||!player.isOnline()||!player.hasPermission("motionrp.performance")||!performances.automaticEnabled(player))return;
        int now=Bukkit.getCurrentTick();Integer previous=lastGoal.get(id);
        if(previous!=null&&now-previous<40)return;
        lastGoal.put(id,now);performances.playRandomGoal(player);
    }
    private void detach(UUID id){
        Channel channel=channels.remove(id);if(channel==null)return;
        channel.eventLoop().execute(()->{if(channel.pipeline().get(HANDLER)!=null)channel.pipeline().remove(HANDLER);});
    }
    @Override public void close(){closed=true;for(UUID id:new ArrayList<>(channels.keySet()))detach(id);lastGoal.clear();HandlerList.unregisterAll(this);}
}
