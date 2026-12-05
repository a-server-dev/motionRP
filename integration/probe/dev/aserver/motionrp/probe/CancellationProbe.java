package dev.aserver.motionrp.probe;
import dev.aserver.motionrp.MotionPlugin;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationModifier;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
/** Only installed in the disposable integration fixture, never in the product JAR. */
public final class CancellationProbe extends JavaPlugin implements org.bukkit.event.Listener {
 private final java.util.Map<java.util.UUID,Object> saved=new java.util.HashMap<>();
 @SuppressWarnings("unchecked") private java.util.Map<java.util.UUID,Object> channels(){try{var manager=BetterModel.platform().manager(kr.toxicity.model.api.manager.PlayerManager.class);var field=manager.getClass().getDeclaredField("playerMap");field.setAccessible(true);return (java.util.Map<java.util.UUID,Object>)field.get(null);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 @Override public void onDisable(){saved.forEach((id,handler)->channels().putIfAbsent(id,handler));saved.clear();}
 private final java.util.Set<java.util.UUID> rotate=new java.util.HashSet<>();
 @Override public void onEnable(){Bukkit.getPluginManager().registerEvents(this,this);}
 @org.bukkit.event.EventHandler(priority=org.bukkit.event.EventPriority.HIGHEST,ignoreCancelled=true)
 public void rotate(PlayerTeleportEvent e){if(rotate.contains(e.getPlayer().getUniqueId())&&e.getCause()==PlayerTeleportEvent.TeleportCause.PLUGIN){var to=e.getTo().clone();to.setYaw(to.getYaw()+15);to.setPitch(5);e.setTo(to);}}

 @Override public boolean onCommand(CommandSender sender,Command cmd,String label,String[] args){
  if(sender instanceof Player||args.length!=2)return false;
  Player p=Bukkit.getPlayerExact(args[1]);if(p==null)return false;var plugin=JavaPlugin.getPlugin(MotionPlugin.class);
  switch(args[0]){
   case "orphan" -> {Object old=channels().remove(p.getUniqueId());if(old==null)throw new IllegalStateException("Viewer was not registered");saved.put(p.getUniqueId(),old);}
   case "restore" -> {Object old=saved.remove(p.getUniqueId());if(old==null)throw new IllegalStateException("No saved handler");channels().putIfAbsent(p.getUniqueId(),old);}
   case "duplicate" -> {boolean reproduced=false;try{BetterModel.platform().manager(kr.toxicity.model.api.manager.PlayerManager.class).player(kr.toxicity.model.api.bukkit.platform.BukkitAdapter.adapt(p));}catch(IllegalArgumentException e){if(!e.getMessage().contains("Duplicate handler name: bettermodel_channel_handler"))throw e;reproduced=true;}if(!reproduced)throw new IllegalStateException("Expected duplicate handler error");getLogger().info("CHANNEL_DUPLICATE_REPRODUCED");}
   case "givepolicy" -> {var choices=plugin.onTabComplete(Bukkit.getConsoleSender(),plugin.getCommand("motionrp"),"motionrp",new String[]{"give",""});if(!choices.contains("motion")||choices.contains("all"))throw new IllegalStateException("Give completion policy failed");getLogger().info("GIVE_POLICY_OK");}
   case "commandpolicy" -> {
    if(plugin.getDescription().getCommands().size()!=3||plugin.getCommand("goalperformance")==null||plugin.getCommand("hrperformance")==null)throw new IllegalStateException("Expected performance commands missing");
    var choices=plugin.onTabComplete(p,plugin.getCommand("motionrp"),"motionrp",new String[]{""});
    if(choices.contains("reload")!=p.hasPermission("motionrp.reload"))throw new IllegalStateException("Reload tab permission mismatch");
    for(String old:java.util.List.of("fusion","broly","balse","emperor_penguin_2"))if(choices.contains(old))throw new IllegalStateException("Direct playback completion retained");
    var plain=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
    for(var definition:plugin.catalog().motions().values()){
     var token=plugin.items().token(definition,1);var meta=token.getItemMeta();
     if(meta.lore().stream().noneMatch(line->plain.serialize(line).contains("/motionrp give controller")))throw new IllegalStateException("Missing token hint: "+definition.id());
     meta.lore(java.util.List.of(net.kyori.adventure.text.Component.text("custom lore")));token.setItemMeta(meta);
     plugin.items().refreshName(token);plugin.items().refreshName(token);
     var lines=token.getItemMeta().lore();if(lines.size()!=3||!plain.serialize(lines.getFirst()).equals("custom lore"))throw new IllegalStateException("Token hint migration not idempotent");
    }
    int count=0;var codec=new dev.aserver.motionrp.core.LoadoutCodec();
    for(var item:p.getInventory().getContents())if(item!=null){var meta=item.getItemMeta();var data=meta.getPersistentDataContainer().get(new org.bukkit.NamespacedKey(plugin,"controller_loadout_v1"),org.bukkit.persistence.PersistentDataType.BYTE_ARRAY);if(data!=null){dev.aserver.motionrp.core.Loadout state;try{state=codec.decode(data);}catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}count+=state.count();for(int i=0;i<dev.aserver.motionrp.core.Loadout.SIZE;i++)if(state.slot(i)!=null&&state.slot(i).id().equals("infinity_castle"))throw new IllegalStateException("Unavailable motion in full set");}}
    if(count!=plugin.catalog().motions().values().stream().filter(dev.aserver.motionrp.MotionCatalog.Definition::obtainable).count())throw new IllegalStateException("Full set missing tokens");
    getLogger().info("COMMAND_POLICY_OK");
   }
   case "oldcastle" -> p.getInventory().addItem(plugin.items().token(plugin.catalog().motions().get("infinity_castle"),1));
   case "legacy27" -> {
    try{var state=plugin.loadouts().read(p);var bytes=new java.io.ByteArrayOutputStream();var out=new java.io.DataOutputStream(bytes);
     out.writeInt(0x4D525031);out.writeByte(3);out.writeByte(27);out.writeByte(26);
     for(int i=0;i<27;i++){var slot=state.slot(i);out.writeBoolean(slot!=null);if(slot!=null){out.writeUTF(slot.id());var item=slot.item();out.writeInt(item.length);out.write(item);}}
     var crc=new java.util.zip.CRC32();crc.update(bytes.toByteArray());out.writeLong(crc.getValue());
     var item=p.getInventory().getItemInMainHand();var meta=item.getItemMeta();
     if(meta.getPersistentDataContainer().has(new org.bukkit.NamespacedKey(plugin,"controller_set_id"))){meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin,"controller_loadout_v1"),org.bukkit.persistence.PersistentDataType.BYTE_ARRAY,bytes.toByteArray());item.setItemMeta(meta);p.getInventory().setItemInMainHand(item);}
     else p.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin,"loadout_v1"),org.bukkit.persistence.PersistentDataType.BYTE_ARRAY,bytes.toByteArray());p.saveData();
    }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
   }
   case "legacy" -> {var item=p.getInventory().getItemInMainHand();var meta=item.getItemMeta();item.setType(org.bukkit.Material.CARROT_ON_A_STICK);item.setItemMeta(meta);p.getInventory().setItemInMainHand(item);}
   case "inspect" -> {var state=plugin.loadouts().read(p);getLogger().info("SELECT_PROBE selected="+state.selected()+" count="+state.count()+" favorites="+plugin.loadouts().favorites(p,state).size()+" material="+p.getInventory().getItemInMainHand().getType());}
   case "zero" -> Bukkit.getPluginManager().callEvent(new EntityDamageEvent(p,EntityDamageEvent.DamageCause.CUSTOM,0));
   case "hurt" -> Bukkit.getPluginManager().callEvent(new EntityDamageEvent(p,EntityDamageEvent.DamageCause.CUSTOM,1));
   case "sameheld" -> Bukkit.getPluginManager().callEvent(new PlayerItemHeldEvent(p,p.getInventory().getHeldItemSlot(),p.getInventory().getHeldItemSlot()));
   case "tiny" -> p.teleport(p.getLocation().add(.02,0,0),PlayerTeleportEvent.TeleportCause.PLUGIN);
   case "look" -> {var at=p.getLocation();at.setYaw(at.getYaw()+10);p.teleport(at,PlayerTeleportEvent.TeleportCause.PLUGIN);}
   case "far" -> p.teleport(p.getLocation().add(2,0,0),PlayerTeleportEvent.TeleportCause.PLUGIN);
   case "fast" -> {var registry=BetterModel.registryOrNull(p.getUniqueId());if(registry!=null)for(var t:registry.trackers())t.replace("entei","entei",AnimationModifier.builder().speed(()->100f).build());}
   case "close" -> {var registry=BetterModel.registryOrNull(p.getUniqueId());if(registry!=null)for(var t:java.util.List.copyOf(registry.trackers()))t.close();}
   case "rotate" -> rotate.add(p.getUniqueId());
   case "unrotate" -> rotate.remove(p.getUniqueId());
   case "performvariant_crash","performvariant_land","performvariant_trip" -> {
    var performance=dev.aserver.motionrp.core.Performance.KNEESLIDE_FAIL;
    String variant=args[0].substring("performvariant_".length());
    String animation=performance.animation(switch(variant){case "land"->1;case "trip"->2;default->0;});
    plugin.playback().play(p,new dev.aserver.motionrp.MotionCatalog.Definition("performance_"+performance.id(),performance.label(),performance.MODEL,animation,performance.duration()+10,null,"performance"));
   }
   case "goalbroadcast" -> {
    var message=net.kyori.adventure.text.Component.text("GOAL! ",net.kyori.adventure.text.format.NamedTextColor.GOLD).append(net.kyori.adventure.text.Component.text("得点者: "+p.getName()));
    Bukkit.broadcast(message);p.sendMessage(message); // duplicate delivery must not restart the scorer
   }
   case "goalpersonal" -> p.sendMessage(net.kyori.adventure.text.Component.text("GOAL! 得点者: "+p.getName()));
   case "goalwrong" -> p.sendMessage(net.kyori.adventure.text.Component.text("GOAL! 得点者: MotionTesterB"));
   case "goalactionbar" -> p.sendActionBar(net.kyori.adventure.text.Component.text("GOAL! 得点者: "+p.getName()));
   case "proxytest","proxymain" -> {
    try{
     var field=MotionPlugin.class.getDeclaredField("autoView");field.setAccessible(true);Object observer=field.get(plugin);
     var bytes=new java.io.ByteArrayOutputStream();var data=new java.io.DataOutputStream(bytes);data.writeUTF("GetServer");data.writeUTF(args[0].equals("proxytest")?"test":"main");
     var method=observer.getClass().getMethod("onPluginMessageReceived",String.class,Player.class,byte[].class);method.setAccessible(true);method.invoke(observer,"BungeeCord",p,bytes.toByteArray());
    }catch(Exception e){throw new IllegalStateException(e);}
   }
   case "viewjoin" -> {
    try{var field=MotionPlugin.class.getDeclaredField("autoView");field.setAccessible(true);Object observer=field.get(plugin);var method=observer.getClass().getDeclaredMethod("join",PlayerJoinEvent.class);method.setAccessible(true);method.invoke(observer,new PlayerJoinEvent(p,net.kyori.adventure.text.Component.empty()));}catch(Exception e){throw new IllegalStateException(e);}
   }
   case "viewstate" -> {
    try{var method=MotionPlugin.class.getDeclaredMethod("visibility");method.setAccessible(true);Object visibility=method.invoke(plugin);var enabled=visibility.getClass().getDeclaredMethod("enabled",java.util.UUID.class);enabled.setAccessible(true);getLogger().info("VIEW_STATE "+p.getName()+" "+p.getWorld().getName()+" "+enabled.invoke(visibility,p.getUniqueId()));}
    catch(Exception e){throw new IllegalStateException(e);}
   }
   case "viewother" -> {World world=Bukkit.getWorld("motionrp_view_probe");if(world==null)world=new WorldCreator("motionrp_view_probe").type(WorldType.FLAT).generateStructures(false).createWorld();p.teleport(new Location(world,.5,world.getHighestBlockYAt(0,0)+1,.5));}
   case "viewworld" -> p.teleport(new Location(Bukkit.getWorld("world"),.5,-60,.5));
   case "packempty" -> {
    plugin.getConfig().set("resource-pack.enabled",true);plugin.getConfig().set("resource-pack.required",false);plugin.getConfig().set("resource-pack.source-file","build/integration-missing-pack.zip");
    try{var method=MotionPlugin.class.getDeclaredMethod("configureResourcePack");method.setAccessible(true);method.invoke(plugin);}catch(Exception e){throw new IllegalStateException(e);}
   }
   case "packready" -> {
    try{
     var bytes=new java.io.ByteArrayOutputStream();try(var zip=new java.util.zip.ZipOutputStream(bytes)){zip.putNextEntry(new java.util.zip.ZipEntry("pack.mcmeta"));zip.write("{\"pack\":{\"pack_format\":75,\"description\":\"test fixture\"}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));zip.closeEntry();}
     byte[] data=bytes.toByteArray();var snapshot=new dev.aserver.motionrp.pack.PackSnapshot(data,dev.aserver.motionrp.pack.PackSnapshot.digest("SHA-1",data),dev.aserver.motionrp.pack.PackSnapshot.digest("SHA-256",data));
     var field=MotionPlugin.class.getDeclaredField("resourcePack");field.setAccessible(true);Object service=field.get(plugin);var current=service.getClass().getDeclaredField("current");current.setAccessible(true);current.set(service,snapshot);var deliver=service.getClass().getDeclaredMethod("deliverRequested");deliver.setAccessible(true);deliver.invoke(service);
    }catch(Exception e){throw new IllegalStateException(e);}
   }
   case "packother" -> p.addResourcePack(java.util.UUID.fromString("2c8d522e-795a-4730-a4c1-40af330ca919"),"https://example.invalid/other-plugin.zip",new byte[20],"Other plugin fixture",false);
   case "performstate" -> {
    var data=new com.google.gson.JsonObject();data.addProperty("x",p.getX());data.addProperty("y",p.getY());data.addProperty("z",p.getZ());
    data.addProperty("gravity",p.hasGravity());data.addProperty("flight",p.getAllowFlight());data.addProperty("flying",p.isFlying());
    data.addProperty("following",plugin.playback().followsMovement(p));data.addProperty("active",plugin.playback().active(p.getUniqueId()));
    data.addProperty("journal",p.getPersistentDataContainer().has(new org.bukkit.NamespacedKey(plugin,"aerial_return_v1")));
    getLogger().info("PERFORMANCE_STATE "+data);
   }
   case "state" -> {}
   default -> {return false;}
  }
  getLogger().info("CANCEL_PROBE "+args[0]+" "+p.getName()+" active="+plugin.playback().active(p.getUniqueId())+" last="+plugin.playback().lastStop(p.getUniqueId()));return true;
 }
}
