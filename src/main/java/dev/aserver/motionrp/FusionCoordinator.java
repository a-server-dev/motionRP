package dev.aserver.motionrp;
import dev.aserver.motionrp.core.PairSessions;
import static dev.aserver.motionrp.core.FusionTimeline.*;
import org.bukkit.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import java.util.*;

/** Consensual two-player playback; either participant stopping releases both roles. */
final class FusionCoordinator implements AutoCloseable {
 private record Run(Player left,Player right,AerialAnchor leftAnchor,AerialAnchor rightAnchor,Location center,BrolyState broly){}
 private final MotionPlugin plugin;private final PairSessions sessions=new PairSessions();private final Map<UUID,Run> runs=new HashMap<>();private final Set<UUID> starting=new HashSet<>();
 FusionCoordinator(MotionPlugin plugin){this.plugin=plugin;}
 private MotionCatalog.Definition definition(boolean left,String kind){if(kind.equals("balse")){String id="balse_"+(left?"left":"right");return new MotionCatalog.Definition(id,"バルス","motionrp_"+id,id,150,null,id);}boolean broly=kind.equals("broly");String id=broly?(left?"broly_attacker":"broly_victim"):(left?"fusion_left":"fusion_right");return new MotionCatalog.Definition(id,broly?"岩盤":"フュージョン", "motionrp_"+id,id,(broly?dev.aserver.motionrp.core.BrolyTimeline.END:END)+10,null,id);}
 boolean command(Player player,String[] args){return command(player,args,"fusion");}
 boolean balse(Player player,String[] args){return command(player,args,"balse");}
 boolean broly(Player player,String[] args){return command(player,args,"broly");}
 String unavailable(String kind){for(boolean left:new boolean[]{true,false}){String error=plugin.playback().unavailable(definition(left,kind));if(error!=null)return error;}return null;}
 boolean inviteNearest(Player player,String kind){
  if(!Set.of("fusion","broly","balse").contains(kind)){plugin.tell(player,"この二人用モーションは現在利用できません。");return true;}
  var nearest=Bukkit.getOnlinePlayers().stream().filter(p->p!=player&&p.isOnline()&&!p.isDead()&&p.getWorld()==player.getWorld()&&player.canSee(p)&&p.canSee(player)&&p.getLocation().distanceSquared(player.getLocation())<=64).min(Comparator.comparingDouble((Player p)->p.getLocation().distanceSquared(player.getLocation())).thenComparing(p->p.getUniqueId().toString()));
  if(nearest.isEmpty()){plugin.tell(player,"8ブロック以内に招待できるプレイヤーがいません。");return true;}return command(player,new String[]{kind,nearest.get().getName()},kind);
 }
 boolean acceptCurrent(Player player,String invitationId){
  var incoming=sessions.incoming(player.getUniqueId(),System.currentTimeMillis());
  if(incoming.isEmpty()||(invitationId!=null&&!incoming.get().id().toString().equalsIgnoreCase(invitationId))){plugin.tell(player,"その招待は期限切れ、または既に無効です。");return true;}
  var invite=incoming.get();if(!Set.of("fusion","broly","balse").contains(invite.kind())){plugin.tell(player,"この二人用モーションは現在利用できません。");return true;}
  var other=Bukkit.getPlayer(invite.from());if(other==null){sessions.cancel(player.getUniqueId());plugin.tell(player,"招待者がオフラインです。");return true;}
  return command(player,new String[]{invite.kind(),"accept",other.getName()},invite.kind());
 }
 boolean controllerAccept(Player player){
  if(sessions.incoming(player.getUniqueId(),System.currentTimeMillis()).isPresent()){acceptCurrent(player,null);return true;}
  return runs.containsKey(player.getUniqueId()); // A repeated right-click must not open a GUI and cancel a running pair.
 }
 private boolean command(Player player,String[] args,String command){
  boolean broly=command.equals("broly");String title=command.equals("balse")?"バルス":broly?"岩盤":"フュージョン";
  if(!player.hasPermission("motionrp.use")){plugin.tell(player,"権限がありません。");return true;}
  if(args.length==1)return inviteNearest(player,command);
  if(args.length==2&&args[1].equalsIgnoreCase("accept")){var invite=sessions.incoming(player.getUniqueId(),System.currentTimeMillis());if(invite.isEmpty()||!invite.get().kind().equals(command)){plugin.tell(player,"この演出の有効な招待がありません。");return true;}return acceptCurrent(player,null);}
  if(args.length==1||args.length>3){usage(player,command);return true;}
  if(args.length==2&&Set.of("cancel","stop").contains(args[1].toLowerCase(Locale.ROOT))){plugin.playback().stop(player.getUniqueId());sessions.cancel(player.getUniqueId());plugin.tell(player,title+"を中止しました。");return true;}
  boolean accept=args.length==3&&args[1].equalsIgnoreCase("accept");
  if(args.length!=2&&!accept){usage(player,command);return true;}
  String name=args[accept?2:1];Player other=Bukkit.getPlayerExact(name);
  if(other==null||other==player||!player.canSee(other)||!other.canSee(player)){plugin.tell(player,"近くにいる相手を指定してください。");return true;}
  if(!eligible(player,other)){plugin.tell(player,"二人とも同じワールドの8ブロック以内で、他のモーションを止めて地上に立ってください。");return true;}
  for(boolean left:new boolean[]{true,false}){String error=plugin.playback().unavailable(definition(left,command));if(error!=null){plugin.tell(player,error);return true;}}
  if(accept){var session=sessions.accept(player.getUniqueId(),other.getUniqueId(),System.currentTimeMillis(),command);if(session.isEmpty()){plugin.tell(player,"その相手からの有効な招待がありません。");return true;}start(other,player,command);}
  else if(sessions.invite(player.getUniqueId(),other.getUniqueId(),System.currentTimeMillis(),command)){
   var invite=sessions.incoming(other.getUniqueId(),System.currentTimeMillis()).orElseThrow();
   plugin.tell(player,other.getName()+" に招待しました（30秒）。");plugin.tell(other,player.getName()+" と"+title+": /motionrp accept "+invite.id()+"（30秒以内）"+(broly?" 招待者=ブロリー側、あなた=相手役":""));
   other.sendMessage(Component.text("[MotionRP] ",NamedTextColor.GOLD).append(Component.text("(accept)",NamedTextColor.GREEN).decorate(TextDecoration.BOLD).clickEvent(ClickEvent.runCommand("/motionrp accept "+invite.id())).hoverEvent(Component.text("クリックしてこの招待に参加",NamedTextColor.WHITE))).append(Component.text("  モーションセットの右クリックでも参加できます。",NamedTextColor.WHITE)));
  }
  else plugin.tell(player,"二人のどちらかが招待・再生中です。");
  return true;
 }
 private boolean eligible(Player a,Player b){return a.getWorld()==b.getWorld()&&a.getLocation().distanceSquared(b.getLocation())<=64&&!plugin.playback().active(a.getUniqueId())&&!plugin.playback().active(b.getUniqueId())&&ready(a)&&ready(b);}
 private boolean ready(Player p){return p.isOnline()&&!p.isDead()&&!p.isGliding()&&!p.isInsideVehicle()&&!p.isSleeping()&&!p.getLocation().clone().subtract(0,.15,0).getBlock().isPassable();}
 private Location offset(Location center,double right){double yaw=Math.toRadians(center.getYaw());return center.clone().add(-Math.cos(yaw)*right,0,-Math.sin(yaw)*right);}
 private void start(Player left,Player right,String kind){
  boolean broly=kind.equals("broly");
  left.closeInventory();right.closeInventory();
  Location center=left.getLocation().clone();center.setPitch(0);Location lp=broly?center.clone():offset(center,kind.equals("balse")?-.55:-HALF_SPACING),rp=broly?right.getLocation().clone():offset(center,kind.equals("balse")?.55:HALF_SPACING);
  var la=new AerialAnchor(plugin,left);var ra=new AerialAnchor(plugin,right);
  starting.add(left.getUniqueId());starting.add(right.getUniqueId());
  try{
   if(left.collidesAt(lp)||right.collidesAt(rp)||!la.moveTo(lp,left.getLocation())||!ra.moveTo(rp,right.getLocation()))throw new IllegalStateException("並ぶ場所に障害物があります。");
   plugin.playback().play(left,definition(true,kind));plugin.playback().play(right,definition(false,kind));
   if(!plugin.playback().active(left.getUniqueId())||!plugin.playback().active(right.getUniqueId()))throw new IllegalStateException("二人のモデルを開始できませんでした。");
   var run=new Run(left,right,la,ra,center,broly?new BrolyState(center,rp):null);runs.put(left.getUniqueId(),run);runs.put(right.getUniqueId(),run);
  }catch(RuntimeException e){sessions.cancel(left.getUniqueId());plugin.playback().stop(left.getUniqueId());plugin.playback().stop(right.getUniqueId());la.close();ra.close();plugin.tell(left,"開始できません: "+e.getMessage());plugin.tell(right,(broly?"岩盤":"フュージョン")+"を開始できませんでした。");}
  finally{starting.remove(left.getUniqueId());starting.remove(right.getUniqueId());}
 }
 void externalTeleport(UUID id){var run=runs.get(id);if(run!=null)(id.equals(run.left.getUniqueId())?run.leftAnchor:run.rightAnchor).finishAtCurrent();}
 void stopping(UUID id,String reason){
  if(starting.contains(id))return;
  var run=runs.remove(id);sessions.cancel(id);if(run==null)return;runs.remove(run.left.getUniqueId());runs.remove(run.right.getUniqueId());
  try{UUID other=id.equals(run.left.getUniqueId())?run.right.getUniqueId():run.left.getUniqueId();plugin.playback().stop(other,"二人用の相手側: "+reason);}
  finally{try{run.leftAnchor.close();}finally{run.rightAnchor.close();}}
 }
 UUID partner(UUID id){var run=runs.get(id);return run==null?null:(id.equals(run.left.getUniqueId())?run.right.getUniqueId():run.left.getUniqueId());}
 Location center(UUID participant){var run=runs.get(participant);return run==null?null:run.center.clone();}
 private void usage(Player player,String command){plugin.tell(player,"/motionrp "+command+" [相手] | "+command+" accept [招待者] | "+command+" cancel");}
 boolean ownsMove(UUID id,Location a,Location b){var run=runs.get(id);return run!=null&&(id.equals(run.left.getUniqueId())?run.leftAnchor:run.rightAnchor).owns(a,b);}

 BrolyState brolyState(UUID id){var run=runs.get(id);return run==null?null:run.broly;}
 boolean moveBroly(UUID id,Location attacker,Location victim){var run=runs.get(id);if(run==null||run.broly==null||!id.equals(run.left.getUniqueId()))return false;return run.rightAnchor.moveTo(victim,run.center)&&run.leftAnchor.moveTo(attacker,run.center);}

 @Override public void close(){for(UUID id:new ArrayList<>(runs.keySet()))plugin.playback().stop(id);sessions.clear();}
}
