package ee.melonite.smp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class MeloniteSMP extends JavaPlugin implements Listener, CommandExecutor {
    private YamlConfiguration data;
    private File dataFile;
    private static final double START_BALANCE = 250.0;
    private static final double KILL_REWARD = 35.0;
    private static final String PREFIX = ChatColor.DARK_GREEN + "[Melonite] " + ChatColor.GRAY;

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "players.yml");
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        data = YamlConfiguration.loadConfiguration(dataFile);
        for (String cmd : List.of("balance", "pay", "bounty", "stats", "melonite")) {
            Objects.requireNonNull(getCommand(cmd), "Missing command " + cmd).setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Melonite SMP core enabled.");
    }

    @Override public void onDisable() { saveData(); }

    private void saveData() {
        try { data.save(dataFile); } catch (IOException e) { getLogger().severe("Could not save players.yml: " + e.getMessage()); }
    }
    private String key(UUID id, String field) { return "players." + id + "." + field; }
    private double balance(UUID id) { return data.getDouble(key(id, "balance"), START_BALANCE); }
    private void balance(UUID id, double value) { data.set(key(id, "balance"), Math.max(0, value)); }
    private int stat(UUID id, String field) { return data.getInt(key(id, field), 0); }
    private void stat(UUID id, String field, int value) { data.set(key(id, field), Math.max(0, value)); }
    private String bountyKey(UUID id) { return "bounties." + id; }
    private double bounty(UUID id) { return data.getDouble(bountyKey(id), 0); }
    private void msg(CommandSender sender, String text) { sender.sendMessage(PREFIX + ChatColor.WHITE + text); }
    private boolean playerOnly(CommandSender sender) {
        if (sender instanceof Player) return true;
        msg(sender, "This command can only be used in-game."); return false;
    }
    private Player findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().equalsIgnoreCase(name)) return p;
        return null;
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        if (cmd.equals("balance")) {
            if (!playerOnly(sender)) return true;
            Player p = (Player)sender;
            msg(sender, "Balance: " + ChatColor.GREEN + String.format(Locale.US, "$%.2f", balance(p.getUniqueId())));
            return true;
        }
        if (cmd.equals("pay")) {
            if (!playerOnly(sender)) return true;
            if (args.length != 2) { msg(sender, "Usage: /pay <player> <amount>"); return true; }
            Player from = (Player)sender, to = findPlayer(args[0]);
            if (to == null) { msg(sender, "That player must be online."); return true; }
            if (to.equals(from)) { msg(sender, "You cannot pay yourself."); return true; }
            double amount;
            try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException ex) { msg(sender, "Enter a valid amount."); return true; }
            if (!Double.isFinite(amount) || amount <= 0 || amount > 1_000_000_000) { msg(sender, "Amount must be greater than zero."); return true; }
            if (balance(from.getUniqueId()) < amount) { msg(sender, "You do not have enough money."); return true; }
            balance(from.getUniqueId(), balance(from.getUniqueId()) - amount);
            balance(to.getUniqueId(), balance(to.getUniqueId()) + amount);
            msg(from, "You paid " + to.getName() + " " + String.format(Locale.US, "$%.2f", amount) + ".");
            msg(to, "You received " + String.format(Locale.US, "$%.2f", amount) + " from " + from.getName() + ".");
            saveData(); return true;
        }
        if (cmd.equals("bounty")) {
            if (args.length == 0) { msg(sender, "Usage: /bounty <player> <amount> | /bounty top"); return true; }
            if (args[0].equalsIgnoreCase("top")) {
                msg(sender, "Active bounties:");
                data.getConfigurationSection("bounties");
                if (data.getConfigurationSection("bounties") == null) { msg(sender, "No active bounties."); return true; }
                data.getConfigurationSection("bounties").getKeys(false).stream()
                    .sorted((a,b) -> Double.compare(data.getDouble("bounties."+b), data.getDouble("bounties."+a)))
                    .limit(10).forEach(id -> {
                        OfflinePlayer target = Bukkit.getOfflinePlayer(UUID.fromString(id));
                        msg(sender, target.getName() + ": " + String.format(Locale.US, "$%.2f", data.getDouble("bounties."+id)));
                    });
                return true;
            }
            if (!playerOnly(sender)) return true;
            if (args.length != 2) { msg(sender, "Usage: /bounty <player> <amount>"); return true; }
            Player from = (Player)sender, target = findPlayer(args[0]);
            if (target == null) { msg(sender, "Target must be online to place a bounty."); return true; }
            if (target.equals(from)) { msg(sender, "You cannot place a bounty on yourself."); return true; }
            double amount;
            try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException ex) { msg(sender, "Enter a valid amount."); return true; }
            if (!Double.isFinite(amount) || amount < 100 || amount > 1_000_000) { msg(sender, "Bounties must be between $100 and $1,000,000."); return true; }
            if (balance(from.getUniqueId()) < amount) { msg(sender, "You do not have enough money."); return true; }
            balance(from.getUniqueId(), balance(from.getUniqueId()) - amount);
            data.set(bountyKey(target.getUniqueId()), bounty(target.getUniqueId()) + amount);
            Bukkit.broadcastMessage(PREFIX + ChatColor.YELLOW + from.getName() + " placed a $" + String.format(Locale.US, "%.2f", amount) + " bounty on " + target.getName() + "!");
            saveData(); return true;
        }
        if (cmd.equals("stats")) {
            if (args.length > 1) { msg(sender, "Usage: /stats [player]"); return true; }
            Player target = args.length == 1 ? findPlayer(args[0]) : (sender instanceof Player ? (Player)sender : null);
            if (target == null) { msg(sender, "Player must be online, or run /stats in-game."); return true; }
            UUID id = target.getUniqueId();
            msg(sender, ChatColor.GOLD + target.getName() + ChatColor.GRAY + " | Kills: " + stat(id,"kills") + " | Deaths: " + stat(id,"deaths") + " | K/D: " + String.format(Locale.US,"%.2f", stat(id,"kills") / (double)Math.max(1,stat(id,"deaths"))) + " | Bounty: $" + String.format(Locale.US,"%.2f",bounty(id)));
            return true;
        }
        if (cmd.equals("melonite")) {
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("melonite.admin")) { msg(sender, "No permission."); return true; }
                reloadConfig(); msg(sender, "Configuration reloaded."); return true;
            }
            msg(sender, "Melonite SMP commands: /balance, /pay, /bounty, /stats");
            return true;
        }
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        stat(victim.getUniqueId(), "deaths", stat(victim.getUniqueId(), "deaths") + 1);
        Player killer = victim.getKiller();
        if (killer != null && !killer.equals(victim)) {
            UUID kid = killer.getUniqueId(), vid = victim.getUniqueId();
            stat(kid, "kills", stat(kid, "kills") + 1);
            double reward = getConfig().getDouble("economy.kill-reward", KILL_REWARD);
            balance(kid, balance(kid) + reward);
            double posted = bounty(vid);
            if (posted > 0) {
                balance(kid, balance(kid) + posted);
                data.set(bountyKey(vid), null);
                Bukkit.broadcastMessage(PREFIX + ChatColor.GOLD + killer.getName() + " claimed " + String.format(Locale.US, "$%.2f", posted) + " bounty by eliminating " + victim.getName() + "!");
            }
            msg(killer, "PvP reward: +" + String.format(Locale.US, "$%.2f", reward));
        }
        saveData();
    }
}