package ee.melonite.smp;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class MeloniteSMP extends JavaPlugin implements Listener, CommandExecutor {
    private YamlConfiguration data;
    private File dataFile;
    private static final String PREFIX = ChatColor.DARK_GREEN + "[Melonite] " + ChatColor.GRAY;
    private static final String SHOP_TITLE = ChatColor.DARK_GREEN + "Melonite Market";

    @Override public void onEnable() {
        saveDefaultConfig();
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        for (String cmd : List.of("balance","pay","bounty","stats","melonite","sethome","home","spawn","setspawn","setwarp","warp","warps","shop")) {
            PluginCommand pc = getCommand(cmd);
            if (pc != null) pc.setExecutor(this);
            else getLogger().warning("Command missing from plugin.yml: " + cmd);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Melonite SMP core enabled.");
    }
    @Override public void onDisable() { saveData(); }

    private void saveData() {
        try { data.save(dataFile); } catch (IOException e) { getLogger().severe("Could not save players.yml: " + e.getMessage()); }
    }
    private String key(UUID id, String field) { return "players." + id + "." + field; }
    private double balance(UUID id) { return data.getDouble(key(id,"balance"), getConfig().getDouble("economy.starting-balance",250.0)); }
    private void balance(UUID id,double value) { data.set(key(id,"balance"),Math.max(0,value)); }
    private int stat(UUID id,String field) { return data.getInt(key(id,field),0); }
    private void stat(UUID id,String field,int value) { data.set(key(id,field),Math.max(0,value)); }
    private String bountyKey(UUID id) { return "bounties."+id; }
    private double bounty(UUID id) { return data.getDouble(bountyKey(id),0); }
    private void msg(CommandSender sender,String text) { sender.sendMessage(PREFIX+ChatColor.WHITE+text); }
    private boolean playerOnly(CommandSender sender) {
        if(sender instanceof Player) return true;
        msg(sender,"This command can only be used in-game."); return false;
    }
    private Player findPlayer(String name) {
        Player p=Bukkit.getPlayerExact(name);
        if(p!=null) return p;
        for(Player online:Bukkit.getOnlinePlayers()) if(online.getName().equalsIgnoreCase(name)) return online;
        return null;
    }
    private void saveLocation(String path,Location l) {
        data.set(path+".world",l.getWorld().getName()); data.set(path+".x",l.getX());
        data.set(path+".y",l.getY()); data.set(path+".z",l.getZ());
        data.set(path+".yaw",l.getYaw()); data.set(path+".pitch",l.getPitch());
    }
    private Location readLocation(String path) {
        String world=data.getString(path+".world");
        if(world==null || Bukkit.getWorld(world)==null) return null;
        return new Location(Bukkit.getWorld(world),data.getDouble(path+".x"),data.getDouble(path+".y"),
                data.getDouble(path+".z"),(float)data.getDouble(path+".yaw"),(float)data.getDouble(path+".pitch"));
    }
    private ItemStack shopItem(Material material,int amount,String title,String lore) {
        ItemStack item=new ItemStack(material,amount); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(ChatColor.GREEN+title); meta.setLore(List.of(ChatColor.GRAY+lore));
        item.setItemMeta(meta); return item;
    }
    private void openShop(Player p) {
        Inventory inv=Bukkit.createInventory(null,27,SHOP_TITLE);
        inv.setItem(10,shopItem(Material.IRON_INGOT,1,"Iron Ingot - $100","Click to purchase"));
        inv.setItem(12,shopItem(Material.GOLDEN_APPLE,1,"Golden Apple - $250","Click to purchase"));
        inv.setItem(14,shopItem(Material.ENDER_PEARL,1,"Ender Pearl - $80","Click to purchase"));
        inv.setItem(16,shopItem(Material.DIAMOND,1,"Diamond - $500","Click to purchase"));
        p.openInventory(inv);
    }

    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        String cmd=command.getName().toLowerCase(Locale.ROOT);
        if(cmd.equals("balance")) {
            if(!playerOnly(sender)) return true;
            Player p=(Player)sender; msg(p,"Balance: "+ChatColor.GREEN+String.format(Locale.US,"$%.2f",balance(p.getUniqueId()))); return true;
        }
        if(cmd.equals("pay")) {
            if(!playerOnly(sender)) return true;
            if(args.length!=2){msg(sender,"Usage: /pay <player> <amount>");return true;}
            Player from=(Player)sender,to=findPlayer(args[0]);
            if(to==null){msg(sender,"That player must be online.");return true;}
            if(to.equals(from)){msg(sender,"You cannot pay yourself.");return true;}
            double amount;
            try{amount=Double.parseDouble(args[1]);}catch(NumberFormatException e){msg(sender,"Enter a valid amount.");return true;}
            if(!Double.isFinite(amount)||amount<=0||amount>1_000_000_000){msg(sender,"Invalid amount.");return true;}
            if(balance(from.getUniqueId())<amount){msg(sender,"Not enough money.");return true;}
            balance(from.getUniqueId(),balance(from.getUniqueId())-amount);
            balance(to.getUniqueId(),balance(to.getUniqueId())+amount);
            msg(from,"Paid "+to.getName()+" "+String.format(Locale.US,"$%.2f",amount)+".");
            msg(to,"Received "+String.format(Locale.US,"$%.2f",amount)+" from "+from.getName()+".");
            saveData(); return true;
        }
        if(cmd.equals("bounty")) {
            if(args.length==0){msg(sender,"Usage: /bounty <player> <amount> | /bounty top");return true;}
            if(args[0].equalsIgnoreCase("top")) {
                msg(sender,"Active bounties:");
                if(data.getConfigurationSection("bounties")==null){msg(sender,"No active bounties.");return true;}
                data.getConfigurationSection("bounties").getKeys(false).stream()
                    .sorted((a,b)->Double.compare(data.getDouble("bounties."+b),data.getDouble("bounties."+a)))
                    .limit(10).forEach(id->msg(sender,Bukkit.getOfflinePlayer(UUID.fromString(id)).getName()+": $"+String.format(Locale.US,"%.2f",data.getDouble("bounties."+id))));
                return true;
            }
            if(!playerOnly(sender))return true;
            if(args.length!=2){msg(sender,"Usage: /bounty <player> <amount>");return true;}
            Player from=(Player)sender,target=findPlayer(args[0]);
            if(target==null){msg(sender,"Target must be online.");return true;}
            if(target.equals(from)){msg(sender,"You cannot bounty yourself.");return true;}
            double amount;
            try{amount=Double.parseDouble(args[1]);}catch(NumberFormatException e){msg(sender,"Enter a valid amount.");return true;}
            double min=getConfig().getDouble("economy.minimum-bounty",100),max=getConfig().getDouble("economy.maximum-bounty",1000000);
            if(!Double.isFinite(amount)||amount<min||amount>max){msg(sender,"Bounty must be between $"+min+" and $"+max+".");return true;}
            if(balance(from.getUniqueId())<amount){msg(sender,"Not enough money.");return true;}
            balance(from.getUniqueId(),balance(from.getUniqueId())-amount);
            data.set(bountyKey(target.getUniqueId()),bounty(target.getUniqueId())+amount);
            Bukkit.broadcastMessage(PREFIX+ChatColor.YELLOW+from.getName()+" placed a $"+String.format(Locale.US,"%.2f",amount)+" bounty on "+target.getName()+"!");
            saveData();return true;
        }
        if(cmd.equals("stats")) {
            if(args.length>1){msg(sender,"Usage: /stats [player]");return true;}
            Player target=args.length==1?findPlayer(args[0]):(sender instanceof Player?(Player)sender:null);
            if(target==null){msg(sender,"Player must be online, or run /stats in-game.");return true;}
            UUID id=target.getUniqueId();
            msg(sender,target.getName()+" | Kills: "+stat(id,"kills")+" | Deaths: "+stat(id,"deaths")+" | K/D: "+String.format(Locale.US,"%.2f",stat(id,"kills")/(double)Math.max(1,stat(id,"deaths")))+" | Bounty: $"+String.format(Locale.US,"%.2f",bounty(id)));
            return true;
        }
        if(cmd.equals("sethome")) {
            if(!playerOnly(sender))return true;
            Player p=(Player)sender; saveLocation("homes."+p.getUniqueId(),p.getLocation());saveData();msg(p,"Home location saved.");return true;
        }
        if(cmd.equals("home")) {
            if(!playerOnly(sender))return true;
            Player p=(Player)sender;Location loc=readLocation("homes."+p.getUniqueId());
            if(loc==null){msg(p,"No home saved yet. Use /sethome.");return true;}
            p.teleport(loc);msg(p,"Teleported home.");return true;
        }
        if(cmd.equals("setspawn")) {
            if(!sender.hasPermission("melonite.admin")){msg(sender,"No permission.");return true;}
            if(!playerOnly(sender))return true;
            saveLocation("server-spawn",((Player)sender).getLocation());saveData();msg(sender,"Server spawn set.");return true;
        }
        if(cmd.equals("spawn")) {
            if(!playerOnly(sender))return true;
            Location loc=readLocation("server-spawn");
            if(loc==null)loc=Bukkit.getWorlds().get(0).getSpawnLocation();
            ((Player)sender).teleport(loc);msg(sender,"Teleported to spawn.");return true;
        }
        if(cmd.equals("setwarp")) {
            if(!sender.hasPermission("melonite.admin")){msg(sender,"No permission.");return true;}
            if(!playerOnly(sender))return true;
            if(args.length!=1||!args[0].matches("[A-Za-z0-9_-]{1,24}")){msg(sender,"Usage: /setwarp <name> (letters/numbers only)");return true;}
            saveLocation("warps."+args[0].toLowerCase(Locale.ROOT),((Player)sender).getLocation());saveData();msg(sender,"Warp "+args[0]+" created.");return true;
        }
        if(cmd.equals("warp")) {
            if(!playerOnly(sender))return true;
            if(args.length!=1){msg(sender,"Usage: /warp <name>");return true;}
            Location loc=readLocation("warps."+args[0].toLowerCase(Locale.ROOT));
            if(loc==null){msg(sender,"That warp does not exist.");return true;}
            ((Player)sender).teleport(loc);msg(sender,"Teleported to "+args[0]+".");return true;
        }
        if(cmd.equals("warps")) {
            if(data.getConfigurationSection("warps")==null){msg(sender,"No public warps have been created.");return true;}
            msg(sender,"Warps: "+String.join(", ",data.getConfigurationSection("warps").getKeys(false)));return true;
        }
        if(cmd.equals("shop")) {
            if(!playerOnly(sender))return true;
            openShop((Player)sender);return true;
        }
        if(cmd.equals("melonite")) {
            if(args.length==1&&args[0].equalsIgnoreCase("reload")) {
                if(!sender.hasPermission("melonite.admin")){msg(sender,"No permission.");return true;}
                reloadConfig();msg(sender,"Configuration reloaded.");return true;
            }
            msg(sender,"Commands: /balance /pay /bounty /stats /shop /sethome /home /spawn /warp /warps");return true;
        }
        return true;
    }

    @EventHandler public void onShopClick(InventoryClickEvent event) {
        if(!SHOP_TITLE.equals(event.getView().getTitle()))return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player p)||event.getRawSlot()>=event.getView().getTopInventory().getSize())return;
        Material material;double price;
        switch(event.getRawSlot()){
            case 10->{material=Material.IRON_INGOT;price=100;}
            case 12->{material=Material.GOLDEN_APPLE;price=250;}
            case 14->{material=Material.ENDER_PEARL;price=80;}
            case 16->{material=Material.DIAMOND;price=500;}
            default->{return;}
        }
        if(balance(p.getUniqueId())<price){msg(p,"Not enough money.");return;}
        if(p.getInventory().firstEmpty()==-1){msg(p,"Your inventory is full.");return;}
        balance(p.getUniqueId(),balance(p.getUniqueId())-price);
        p.getInventory().addItem(new ItemStack(material,1));msg(p,"Purchased "+material.name()+" for $"+price+".");saveData();
    }
    @EventHandler(priority=EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player victim=event.getEntity();UUID vid=victim.getUniqueId();
        stat(vid,"deaths",stat(vid,"deaths")+1);
        Player killer=victim.getKiller();
        if(killer!=null&&!killer.equals(victim)){
            UUID kid=killer.getUniqueId();stat(kid,"kills",stat(kid,"kills")+1);
            double reward=getConfig().getDouble("economy.kill-reward",35.0);
            balance(kid,balance(kid)+reward);
            double posted=bounty(vid);
            if(posted>0){balance(kid,balance(kid)+posted);data.set(bountyKey(vid),null);
                Bukkit.broadcastMessage(PREFIX+ChatColor.GOLD+killer.getName()+" claimed $"+String.format(Locale.US,"%.2f",posted)+" bounty by eliminating "+victim.getName()+"!");}
            msg(killer,"PvP reward: +$"+String.format(Locale.US,"%.2f",reward));
        }
        saveData();
    }
    @EventHandler public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
        UUID id=event.getPlayer().getUniqueId();
        if(!data.contains(key(id,"balance")))balance(id,getConfig().getDouble("economy.starting-balance",250.0));
        saveData();
    }
}
