package dev.aserver.motionrp;

import dev.aserver.motionrp.core.AutoViewScope;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.messaging.PluginMessageListener;
import java.io.*;

/** GetServer identifies the proxy backend; Bukkit.getName() identifies the server software. */
final class AutoView implements Listener,PluginMessageListener,AutoCloseable {
    private final MotionPlugin plugin;
    private String server;
    private final boolean configured;
    AutoView(MotionPlugin plugin){
        this.plugin=plugin;server=plugin.getConfig().getString("visibility.server-name","").trim();configured=!server.isEmpty();
        var messenger=Bukkit.getMessenger();messenger.registerOutgoingPluginChannel(plugin,"BungeeCord");messenger.registerIncomingPluginChannel(plugin,"BungeeCord",this);
        Bukkit.getPluginManager().registerEvents(this,plugin);
        for(Player player:Bukkit.getOnlinePlayers())enter(player);
    }
    @EventHandler public void join(PlayerJoinEvent event){enter(event.getPlayer());}
    @EventHandler public void world(PlayerChangedWorldEvent event){enter(event.getPlayer());}
    private void enter(Player player){
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!player.isOnline())return;
            apply(player);
            if(server.isEmpty()){
                try(var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes)){
                    out.writeUTF("GetServer");player.sendPluginMessage(plugin,"BungeeCord",bytes.toByteArray());
                }catch(IOException impossible){throw new IllegalStateException(impossible);}
            }
        });
    }
    private void apply(Player player){
        if(AutoViewScope.matches(server,player.getWorld().getName())&&!plugin.visibility().enabled(player.getUniqueId())){
            plugin.visibility().set(player,true);plugin.playback().refreshVisibility(player);
        }
    }
    @Override public void onPluginMessageReceived(String channel,Player carrier,byte[] message){
        if(configured||!(channel.equals("BungeeCord")||channel.equals("bungeecord:main")))return;
        try(var in=new DataInputStream(new ByteArrayInputStream(message))){
            if(!in.readUTF().equals("GetServer"))return;
            String reported=in.readUTF();if(reported.isBlank()||reported.equals(server))return;
            server=reported;for(Player player:Bukkit.getOnlinePlayers())apply(player);
        }catch(IOException ignored){} // Unrelated or malformed proxy replies are not a server identity.
    }
    @Override public void close(){
        HandlerList.unregisterAll(this);Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin,"BungeeCord",this);Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin,"BungeeCord");
    }
}
