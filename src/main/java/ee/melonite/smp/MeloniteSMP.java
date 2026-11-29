package ee.melonite.smp;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class MeloniteSMP extends JavaPlugin implements Listener, CommandExecutor {
    private YamlConfiguration data; private File dataFile;
    private static final String PREFIX=ChatColor.DARK_GREEN+"[Melonite] "+ChatColor.GRAY;
    private static final String SHOP_TITLE=ChatColor.DARK_GREEN+"Melonite Market";
    private static final String PROFILE_TITLE=ChatColor.GREEN+"Player Profile";
    private static final String RTP_NAME=ChatColor.GREEN+"Random Teleport";
    private static final String PROFILE_NAME=ChatColor.AQUA+"Your Profile";
    private static final String SPAWN_NAME=ChatColor.GOLD+"Spawn";
    private final Map<UUID,Long> rtpCooldown=new HashMap<>();

    @Override public void onEnable(){
        saveDefaultConfig();getDataFolder().mkdirs();dataFile=new File(getDataFolder(),"players.yml");data=YamlConfiguration.loadConfiguration(dataFile);
        for(String c:List.of("balance","pay","bounty","stats","melonite","sethome","home","spawn","setspawn","setwarp","warp","warps","shop","rtp","profile")){PluginCommand pc=getCommand(c);if(pc!=null)pc.setExecutor(this);}
        Bukkit.getPluginManager().registerEvents(this,this);
        for(Player p:Bukkit.getOnlinePlayers()){initialize(p);giveHotbar(p);updateScoreboard(p);}
        getLogger().info("Melonite SMP features enabled.");
    }
    @Override public void onDisable(){saveData();for(Player p:Bukkit.getOnlinePlayers())p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());}
    private void saveData(){try{data.save(dataFile);}catch(IOException e){getLogger().severe("Saving players.yml failed: "+e.getMessage());}}
    private String key(UUID id,String f){return "players."+id+"."+f;}
    private double balance(UUID id){return data.getDouble(key(id,"balance"),getConfig().getDouble("economy.starting-balance",250));}
    private void balance(UUID id,double v){data.set(key(id,"balance"),Math.max(0,v));}
    private int stat(UUID id,String f){return data.getInt(key(id,f),0);}
    private void stat(UUID id,String f,int v){data.set(key(id,f),Math.max(0,v));}
    private double bounty(UUID id){return data.getDouble("bounties."+id,0);}
    private void msg(CommandSender s,String t){s.sendMessage(PREFIX+ChatColor.WHITE+t);}
    private boolean playerOnly(CommandSender s){if(s instanceof Player)return true;msg(s,"This command is in-game only.");return false;}
    private Player findPlayer(String name){Player p=Bukkit.getPlayerExact(name);if(p!=null)return p;for(Player q:Bukkit.getOnlinePlayers())if(q.getName().equalsIgnoreCase(name))return q;return null;}
    private void saveLocation(String path,Location l){data.set(path+".world",l.getWorld().getName());data.set(path+".x",l.getX());data.set(path+".y",l.getY());data.set(path+".z",l.getZ());data.set(path+".yaw",l.getYaw());data.set(path+".pitch",l.getPitch());}
    private Location readLocation(String path){String w=data.getString(path+".world");if(w==null||Bukkit.getWorld(w)==null)return null;return new Location(Bukkit.getWorld(w),data.getDouble(path+".x"),data.getDouble(path+".y"),data.getDouble(path+".z"),(float)data.getDouble(path+".yaw"),(float)data.getDouble(path+".pitch"));}
    private ItemStack item(Material m,String name,String... lore){ItemStack i=new ItemStack(m);ItemMeta x=i.getItemMeta();x.setDisplayName(name);x.setLore(Arrays.asList(lore));i.setItemMeta(x);return i;}
    private void initialize(Player p){UUID id=p.getUniqueId();if(!data.contains(key(id,"balance")))balance(id,getConfig().getDouble("economy.starting-balance",250));if(!data.contains(key(id,"first-join")))data.set(key(id,"first-join"),System.currentTimeMillis());data.set(key(id,"last-seen"),System.currentTimeMillis());saveData();}
    private void giveHotbar(Player p){if(!getConfig().getBoolean("hotbar.enabled",true))return;Inventory inv=p.getInventory();if(inv.getItem(0)==null||inv.getItem(0).getType()==Material.AIR)inv.setItem(0,item(Material.COMPASS,ChatColor.GREEN+"Random Teleport",ChatColor.GRAY+"Right-click to find wilderness"));if(inv.getItem(4)==null||inv.getItem(4).getType()==Material.AIR)inv.setItem(4,item(Material.NETHER_STAR,PROFILE_NAME,ChatColor.GRAY+"Right-click to view stats"));if(inv.getItem(8)==null||inv.getItem(8).getType()==Material.AIR)inv.setItem(8,item(Material.SLIME_BALL,SPAWN_NAME,ChatColor.GRAY+"Right-click to return to spawn"));}
    private void updateScoreboard(Player p){if(!getConfig().getBoolean("scoreboard.enabled",true))return;Scoreboard b=Bukkit.getScoreboardManager().getNewScoreboard();Objective o=b.registerNewObjective("melonite","dummy",ChatColor.GREEN+""+ChatColor.BOLD+"MELONITE");o.setDisplaySlot(DisplaySlot.SIDEBAR);String[] lines={ChatColor.GRAY+"Online: "+ChatColor.WHITE+Bukkit.getOnlinePlayers().size(),ChatColor.GRAY+"Balance: "+ChatColor.GREEN+"$"+String.format(Locale.US,"%.0f",balance(p.getUniqueId())),ChatColor.GRAY+"Kills: "+ChatColor.WHITE+stat(p.getUniqueId(),"kills"),ChatColor.GRAY+"Deaths: "+ChatColor.WHITE+stat(p.getUniqueId(),"deaths"),ChatColor.GRAY+"World: "+ChatColor.WHITE+p.getWorld().getName(),ChatColor.DARK_GREEN+"play.melonitesmp"};int n=lines.length;for(String line:lines)o.getScore(line).setScore(n--);p.setScoreboard(b);}
    private void profile(Player p){Inventory i=Bukkit.createInventory(null,27,PROFILE_TITLE);UUID id=p.getUniqueId();i.setItem(4,item(Material.PLAYER_HEAD,ChatColor.GREEN+p.getName(),ChatColor.GRAY+"Rank: "+ChatColor.WHITE+"Player",ChatColor.GRAY+"Balance: $"+String.format(Locale.US,"%.2f",balance(id)),ChatColor.GRAY+"Kills: "+stat(id,"kills"),ChatColor.GRAY+"Deaths: "+stat(id,"deaths"),ChatColor.GRAY+"Bounty: $"+String.format(Locale.US,"%.2f",bounty(id)),ChatColor.GRAY+"Playtime: "+(p.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE)/1200)+" minutes"));i.setItem(11,item(Material.IRON_SWORD,ChatColor.RED+"PvP",ChatColor.GRAY+"Kills: "+stat(id,"kills"),ChatColor.GRAY+"Deaths: "+stat(id,"deaths")));i.setItem(15,item(Material.GOLD_INGOT,ChatColor.GOLD+"Economy",ChatColor.GRAY+"Balance: $"+String.format(Locale.US,"%.2f",balance(id))));p.openInventory(i);}
    private void openShop(Player p){Inventory inv=Bukkit.createInventory(null,27,SHOP_TITLE);inv.setItem(10,item(Material.IRON_INGOT,ChatColor.GREEN+"Iron Ingot - $100","Click to purchase"));inv.setItem(12,item(Material.GOLDEN_APPLE,ChatColor.GREEN+"Golden Apple - $250","Click to purchase"));inv.setItem(14,item(Material.ENDER_PEARL,ChatColor.GREEN+"Ender Pearl - $80","Click to purchase"));inv.setItem(16,item(Material.DIAMOND,ChatColor.GREEN+"Diamond - $500","Click to purchase"));p.openInventory(inv);}
    private void rtp(Player p){long now=System.currentTimeMillis(),until=rtpCooldown.getOrDefault(p.getUniqueId(),0L);if(now<until){msg(p,"RTP cooldown: "+((until-now+999)/1000)+"s.");return;}World w=Bukkit.getWorld(getConfig().getString("rtp.world",p.getWorld().getName()));if(w==null){msg(p,"RTP world unavailable.");return;}int radius=getConfig().getInt("rtp.radius",10000);int x=(int)(Math.random()*radius*2-radius),z=(int)(Math.random()*radius*2-radius);Location loc=new Location(w,x, w.getHighestBlockYAt(x,z)+1,z);if(loc.getBlock().isLiquid()||loc.getBlock().getType().isAir()){msg(p,"Unsafe RTP location, try again.");return;}p.teleport(loc);rtpCooldown.put(p.getUniqueId(),now+getConfig().getLong("rtp.cooldown-seconds",60)*1000);msg(p,"Teleported to wilderness.");}
    @Override public boolean onCommand(CommandSender s,Command c,String label,String[] a){String cmd=c.getName().toLowerCase(Locale.ROOT);
    if(cmd.equals("balance")){if(!playerOnly(s))return true;Player p=(Player)s;msg(p,"Balance: "+ChatColor.GREEN+String.format(Locale.US,"$%.2f",balance(p.getUniqueId())));return true;}
    if(cmd.equals("pay")){if(!playerOnly(s))return true;if(a.length!=2){msg(s,"Usage: /pay <player> <amount>");return true;}Player f=(Player)s,t=findPlayer(a[0]);if(t==null||t.equals(f)){msg(s,"Choose another online player.");return true;}double n;try{n=Double.parseDouble(a[1]);}catch(Exception e){msg(s,"Invalid amount.");return true;}if(!Double.isFinite(n)||n<=0||n>1e9||balance(f.getUniqueId())<n){msg(s,"Invalid amount or insufficient funds.");return true;}balance(f.getUniqueId(),balance(f.getUniqueId())-n);balance(t.getUniqueId(),balance(t.getUniqueId())+n);msg(f,"Paid "+t.getName()+" $"+n);msg(t,"Received $"+n+" from "+f.getName());saveData();updateScoreboard(f);updateScoreboard(t);return true;}
    if(cmd.equals("bounty")){if(a.length==1&&a[0].equalsIgnoreCase("top")){msg(s,"Bounties:");if(data.getConfigurationSection("bounties")!=null)data.getConfigurationSection("bounties").getKeys(false).stream().sorted((x,y)->Double.compare(data.getDouble("bounties."+y),data.getDouble("bounties."+x))).limit(10).forEach(id->msg(s,Bukkit.getOfflinePlayer(UUID.fromString(id)).getName()+" $"+data.getDouble("bounties."+id)));return true;}if(!playerOnly(s))return true;if(a.length!=2){msg(s,"Usage: /bounty <player> <amount>");return true;}Player f=(Player)s,t=findPlayer(a[0]);if(t==null||t.equals(f)){msg(s,"Target must be another online player.");return true;}double n;try{n=Double.parseDouble(a[1]);}catch(Exception e){msg(s,"Invalid amount.");return true;}double min=getConfig().getDouble("economy.minimum-bounty",100),max=getConfig().getDouble("economy.maximum-bounty",1e6);if(!Double.isFinite(n)||n<min||n>max||balance(f.getUniqueId())<n){msg(s,"Invalid amount or insufficient funds.");return true;}balance(f.getUniqueId(),balance(f.getUniqueId())-n);data.set("bounties."+t.getUniqueId(),bounty(t.getUniqueId())+n);Bukkit.broadcastMessage(PREFIX+f.getName()+" put $"+n+" bounty on "+t.getName());saveData();return true;}
    if(cmd.equals("stats")){Player t=a.length>0?findPlayer(a[0]):(s instanceof Player?(Player)s:null);if(t==null){msg(s,"Player not found or offline.");return true;}UUID id=t.getUniqueId();msg(s,t.getName()+" | Kills: "+stat(id,"kills")+" | Deaths: "+stat(id,"deaths")+" | K/D: "+String.format(Locale.US,"%.2f",stat(id,"kills")/(double)Math.max(1,stat(id,"deaths"))));return true;}
    if(cmd.equals("profile")){if(!playerOnly(s))return true;profile((Player)s);return true;}
    if(cmd.equals("rtp")){if(!playerOnly(s))return true;rtp((Player)s);return true;}
    if(cmd.equals("sethome")){if(!playerOnly(s))return true;Player p=(Player)s;saveLocation("homes."+p.getUniqueId(),p.getLocation());saveData();msg(p,"Home saved.");return true;}
    if(cmd.equals("home")){if(!playerOnly(s))return true;Player p=(Player)s;Location l=readLocation("homes."+p.getUniqueId());if(l==null){msg(p,"No home. Use /sethome.");return true;}p.teleport(l);msg(p,"Home!");return true;}
    if(cmd.equals("setspawn")){if(!s.hasPermission("melonite.admin")||!playerOnly(s)){msg(s,"Permission denied.");return true;}saveLocation("server-spawn",((Player)s).getLocation());saveData();msg(s,"Spawn saved.");return true;}
    if(cmd.equals("spawn")){if(!playerOnly(s))return true;Location l=readLocation("server-spawn");if(l==null)l=Bukkit.getWorlds().get(0).getSpawnLocation();((Player)s).teleport(l);msg(s,"Spawn.");return true;}
    if(cmd.equals("setwarp")){if(!s.hasPermission("melonite.admin")||!playerOnly(s)){msg(s,"Permission denied.");return true;}if(a.length!=1||!a[0].matches("[A-Za-z0-9_-]{1,24}")){msg(s,"/setwarp <name>");return true;}saveLocation("warps."+a[0].toLowerCase(Locale.ROOT),((Player)s).getLocation());saveData();msg(s,"Warp created.");return true;}
    if(cmd.equals("warp")){if(!playerOnly(s))return true;if(a.length!=1){msg(s,"/warp <name>");return true;}Location l=readLocation("warps."+a[0].toLowerCase(Locale.ROOT));if(l==null){msg(s,"Warp missing.");return true;}((Player)s).teleport(l);return true;}
    if(cmd.equals("warps")){if(data.getConfigurationSection("warps")==null){msg(s,"No warps.");return true;}msg(s,"Warps: "+String.join(", ",data.getConfigurationSection("warps").getKeys(false)));return true;}
    if(cmd.equals("shop")){if(!playerOnly(s))return true;openShop((Player)s);return true;}
    if(cmd.equals("melonite")){if(a.length==1&&a[0].equalsIgnoreCase("reload")&&s.hasPermission("melonite.admin")){reloadConfig();msg(s,"Config reloaded.");return true;}msg(s,"Commands: /profile /rtp /balance /pay /bounty /stats /home /spawn /warp /shop");return true;}return true;}
    @EventHandler public void onClick(InventoryClickEvent e){String title=e.getView().getTitle();if(title.equals(SHOP_TITLE)){e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p)||e.getRawSlot()>=27)return;Material m;double cost;switch(e.getRawSlot()){case 10->{m=Material.IRON_INGOT;cost=100;}case 12->{m=Material.GOLDEN_APPLE;cost=250;}case 14->{m=Material.ENDER_PEARL;cost=80;}case 16->{m=Material.DIAMOND;cost=500;}default{return;}}if(balance(p.getUniqueId())<cost||p.getInventory().firstEmpty()==-1){msg(p,"Insufficient funds or inventory full.");return;}balance(p.getUniqueId(),balance(p.getUniqueId())-cost);p.getInventory().addItem(new ItemStack(m));saveData();updateScoreboard(p);}if(title.equals(PROFILE_TITLE))e.setCancelled(true);}
    @EventHandler public void onInteract(PlayerInteractEvent e){if(e.getItem()==null||!e.getAction().toString().contains("RIGHT"))return;String name=e.getItem().hasItemMeta()?e.getItem().getItemMeta().getDisplayName():"";if(name.equals(RTP_NAME)){e.setCancelled(true);rtp(e.getPlayer());}else if(name.equals(PROFILE_NAME)){e.setCancelled(true);profile(e.getPlayer());}else if(name.equals(SPAWN_NAME)){e.setCancelled(true);e.getPlayer().performCommand("spawn");}}
    @EventHandler public void onJoin(PlayerJoinEvent e){Player p=e.getPlayer();initialize(p);giveHotbar(p);Location l=readLocation("server-spawn");if(!p.hasPlayedBefore()&&l!=null)p.teleport(l);updateScoreboard(p);Bukkit.getScheduler().runTaskLater(this,()->{for(Player q:Bukkit.getOnlinePlayers())updateScoreboard(q);},2L);}
    @EventHandler public void onQuit(PlayerQuitEvent e){saveData();}
    @EventHandler public void onDeath(PlayerDeathEvent e){Player v=e.getEntity();UUID vi=v.getUniqueId();stat(vi,"deaths",stat(vi,"deaths")+1);Player k=v.getKiller();if(k!=null&&!k.equals(v)){UUID ki=k.getUniqueId();stat(ki,"kills",stat(ki,"kills")+1);double reward=getConfig().getDouble("economy.kill-reward",35);balance(ki,balance(ki)+reward);double b=bounty(vi);if(b>0){balance(ki,balance(ki)+b);data.set("bounties."+vi,null);Bukkit.broadcastMessage(PREFIX+k.getName()+" claimed $"+b+" bounty on "+v.getName());}msg(k,"PvP reward: +$"+reward);updateScoreboard(k);}saveData();}
}