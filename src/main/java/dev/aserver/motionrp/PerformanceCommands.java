package dev.aserver.motionrp;

import dev.aserver.motionrp.core.Performance;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

final class PerformanceCommands implements CommandExecutor,TabCompleter,Listener {
    private final MotionPlugin plugin;
    PerformanceCommands(MotionPlugin plugin){this.plugin=plugin;}
    // Brigadier literals are case-sensitive; preserve the requested /HRperformance spelling.
    @EventHandler(priority=EventPriority.LOWEST,ignoreCancelled=true)
    public void normalizeCommand(PlayerCommandPreprocessEvent event){
        String message=event.getMessage();int space=message.indexOf(' ');
        String head=space<0?message:message.substring(0,space);
        if(head.equalsIgnoreCase("/hrperformance") && !head.equals("/hrperformance"))
            event.setMessage("/hrperformance"+(space<0?"":message.substring(space)));
    }
    private String category(Command command){return command.getName().equalsIgnoreCase("goalperformance")?"goal":"hr";}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!(sender instanceof Player player)){plugin.tell(sender,"プレイヤーがゲーム内で実行してください。");return true;}
        if(!player.hasPermission("motionrp.performance")){plugin.tell(player,"この操作の権限がありません。");return true;}
        String category=category(command);
        if(args.length==1 && args[0].equalsIgnoreCase("stop")){plugin.playback().stop(player.getUniqueId());plugin.tell(player,"モーションを停止しました。");return true;}
        if(category.equals("goal")&&args.length>=1&&args[0].equalsIgnoreCase("auto")){
            if(args.length>2||(args.length==2&&!args[1].equalsIgnoreCase("on")&&!args[1].equalsIgnoreCase("off"))){plugin.tell(player,"使い方: /"+label+" auto [on|off]");return true;}
            boolean enabled=args.length==1?!automaticEnabled(player):args[1].equalsIgnoreCase("on");
            player.getPersistentDataContainer().set(new org.bukkit.NamespacedKey(plugin,"auto_goal_enabled"),org.bukkit.persistence.PersistentDataType.BYTE,(byte)(enabled?1:0));player.saveData();
            plugin.tell(player,"得点時の自動ゴールパフォーマンス: "+(enabled?"ON":"OFF"));return true;
        }
        var choices=Performance.choices(category);Performance performance;
        if(args.length==0)performance=choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
        else if(args.length==1){performance=Performance.find(category,args[0]).orElse(null);if(performance==null){usage(player,label,choices);return true;}}
        else {usage(player,label,choices);return true;}
        play(player,performance);return true;
    }
    boolean automaticEnabled(Player player){return player.getPersistentDataContainer().getOrDefault(new org.bukkit.NamespacedKey(plugin,"auto_goal_enabled"),org.bukkit.persistence.PersistentDataType.BYTE,(byte)1)!=0;}
    void playRandomGoal(Player player){
        if(!player.hasPermission("motionrp.performance")||!automaticEnabled(player))return;
        var choices=Performance.choices("goal");play(player,choices.get(ThreadLocalRandom.current().nextInt(choices.size())));
    }
    private void play(Player player,Performance performance){
        String animation=performance.animation(ThreadLocalRandom.current().nextInt(performance.animations().size()));
        plugin.playback().play(player,new MotionCatalog.Definition("performance_"+performance.id(),performance.label(),Performance.MODEL,animation,performance.duration()+10,null,"performance"));
    }
    private void usage(CommandSender sender,String label,List<Performance> choices){plugin.tell(sender,"使い方: /"+label+" ["+String.join("|",choices.stream().map(Performance::id).toList())+"|stop"+(label.equalsIgnoreCase("goalperformance")?"|auto [on|off]":"")+"]");}
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){
        if(!sender.hasPermission("motionrp.performance"))return List.of();
        if(category(command).equals("goal")&&args.length==2&&args[0].equalsIgnoreCase("auto"))return List.of("on","off").stream().filter(s->s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if(args.length!=1)return List.of();
        var options=new ArrayList<>(Performance.choices(category(command)).stream().map(Performance::id).toList());options.add("stop");if(category(command).equals("goal"))options.add("auto");String prefix=args[0].toLowerCase(Locale.ROOT);return options.stream().filter(s->s.startsWith(prefix)).toList();
    }
}
