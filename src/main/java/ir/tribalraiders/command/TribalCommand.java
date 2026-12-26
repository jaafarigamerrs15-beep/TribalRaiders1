package ir.tribalraiders.command;

import ir.tribalraiders.TribalRaidersPlugin;
import ir.tribalraiders.camp.CampManager;
import ir.tribalraiders.config.ConfigManager;
import ir.tribalraiders.entity.TribeEntityManager;
import ir.tribalraiders.item.MaskManager;
import ir.tribalraiders.mission.MissionManager;
import ir.tribalraiders.model.CampData;
import ir.tribalraiders.model.TribeType;
import ir.tribalraiders.raid.TerritoryRaidManager;
import ir.tribalraiders.reputation.ReputationManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TribalCommand implements CommandExecutor, TabCompleter {

    private final TribalRaidersPlugin plugin;
    private final ConfigManager config;
    private final TribeEntityManager entityManager;
    private final CampManager campManager;
    private final MaskManager maskManager;
    private final TerritoryRaidManager raidManager;
    private final ReputationManager reputationManager;

    public TribalCommand(TribalRaidersPlugin plugin, ConfigManager config, TribeEntityManager entityManager,
                         CampManager campManager, MaskManager maskManager, TerritoryRaidManager raidManager,
                         ReputationManager reputationManager, MissionManager missionManager) {
        this.plugin = plugin;
        this.config = config;
        this.entityManager = entityManager;
        this.campManager = campManager;
        this.maskManager = maskManager;
        this.raidManager = raidManager;
        this.reputationManager = reputationManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("tribalraiders.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadAll();
                sender.sendMessage(Component.text("TribalRaiders configs reloaded.", NamedTextColor.GREEN));
            }
            case "spawn" -> {
                if (!(sender instanceof Player p) || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /tribal spawn <tribe>", NamedTextColor.YELLOW));
                    return true;
                }
                TribeType t = TribeType.fromString(args[1]);
                if (t == null) { sender.sendMessage(Component.text("Invalid tribe.", NamedTextColor.RED)); return true; }
                for (int i = 0; i < 4; i++) {
                    entityManager.spawnMember(p.getLocation().add(i - 1.5, 0, 2), t, false, null, null);
                }
                sender.sendMessage(Component.text("Spawned a " + t.getDefaultName() + " squad.", NamedTextColor.GREEN));
            }
            case "boss" -> {
                if (!(sender instanceof Player p) || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /tribal boss <tribe>", NamedTextColor.YELLOW));
                    return true;
                }
                TribeType t = TribeType.fromString(args[1]);
                if (t == null) { sender.sendMessage(Component.text("Invalid tribe.", NamedTextColor.RED)); return true; }
                entityManager.spawnMember(p.getLocation().add(0, 0, 2), t, true, null, null);
                sender.sendMessage(Component.text("Spawned " + t.getDefaultName() + " Chief.", NamedTextColor.GOLD));
            }
            case "mask" -> {
                if (!(sender instanceof Player p) || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /tribal mask <tribe> [player]", NamedTextColor.YELLOW));
                    return true;
                }
                TribeType t = TribeType.fromString(args[1]);
                if (t == null) { sender.sendMessage(Component.text("Invalid tribe.", NamedTextColor.RED)); return true; }
                Player target = (args.length >= 3) ? Bukkit.getPlayer(args[2]) : p;
                if (target == null) { sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED)); return true; }
                target.getInventory().addItem(maskManager.createTribalMask(t));
                sender.sendMessage(Component.text("Gave " + t.getDefaultName() + " Mask to " + target.getName(), NamedTextColor.GREEN));
            }
            case "camp" -> {
                if (!(sender instanceof Player p) || args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /tribal camp <create <tribe> | remove>", NamedTextColor.YELLOW));
                    return true;
                }
                if (args[1].equalsIgnoreCase("create") && args.length >= 3) {
                    TribeType t = TribeType.fromString(args[2]);
                    if (t == null) { sender.sendMessage(Component.text("Invalid tribe.", NamedTextColor.RED)); return true; }
                    CampData c = campManager.createCamp(p.getLocation(), t);
                    sender.sendMessage(Component.text("Building " + t.getDefaultName() + " camp (" + c.getId() + ")...", NamedTextColor.GREEN));
                } else if (args[1].equalsIgnoreCase("remove")) {
                    boolean removed = campManager.removeNearestCamp(p.getLocation(), 50);
                    sender.sendMessage(Component.text(removed ? "Removed nearest camp data." : "No camp within 50 blocks.", NamedTextColor.YELLOW));
                }
            }
            case "raid" -> {
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /tribal raid <player> [tribe]", NamedTextColor.YELLOW));
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED)); return true; }
                TribeType t = (args.length >= 3) ? TribeType.fromString(args[2]) : campManager.pickWeightedTribe();
                if (t == null) t = TribeType.WILD;
                raidManager.triggerTerritoryRaid(target, t);
                sender.sendMessage(Component.text("Triggered " + t.getDefaultName() + " territory raid on " + target.getName(), NamedTextColor.GOLD));
            }
            case "locate" -> {
                if (!(sender instanceof Player p)) return true;
                TribeType t = (args.length >= 2) ? TribeType.fromString(args[1]) : null;
                CampData found = campManager.findNearestCamp(p.getLocation(), t);
                if (found == null) {
                    sender.sendMessage(Component.text("No matching camp found in this world.", NamedTextColor.RED));
                } else {
                    sender.sendMessage(Component.text("Nearest " + found.getTribe().getDefaultName()
                            + " camp: X=" + found.getX() + " Y=" + found.getY() + " Z=" + found.getZ(), NamedTextColor.AQUA));
                }
            }
            case "info" -> {
                sender.sendMessage(Component.text("=== TribalRaiders Info ===", NamedTextColor.GOLD));
                sender.sendMessage(Component.text("Active Camps: " + campManager.getAllCamps().size(), NamedTextColor.YELLOW));
                sender.sendMessage(Component.text("Active Tribal Entities: " + entityManager.countActiveTribalEntities(), NamedTextColor.YELLOW));
                if (sender instanceof Player p) {
                    for (TribeType t : TribeType.values()) {
                        sender.sendMessage(Component.text("  " + t.getDefaultName() + " Rep: "
                                + reputationManager.getReputation(p.getUniqueId(), t), t.getChatColor()));
                    }
                }
            }
            case "killall" -> {
                int removed = entityManager.killAllTribalEntities();
                sender.sendMessage(Component.text("Removed " + removed + " tribal entities.", NamedTextColor.GREEN));
            }
            case "debug" -> {
                boolean next = !config.isDebug();
                config.setDebug(next);
                sender.sendMessage(Component.text("Debug mode: " + next, NamedTextColor.AQUA));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender s) {
        s.sendMessage(Component.text("=== TribalRaiders Commands ===", NamedTextColor.GOLD));
        s.sendMessage(Component.text("/tribal spawn <tribe> - Spawn a tribal squad", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal boss <tribe> - Spawn a tribal Chief", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal mask <tribe> [player] - Give custom tribal mask", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal camp create <tribe> | remove - Manage camps", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal raid <player> [tribe] - Trigger territory raid", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal locate [tribe] - Locate nearest camp", NamedTextColor.YELLOW));
        s.sendMessage(Component.text("/tribal info | killall | reload | debug", NamedTextColor.YELLOW));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("help", "reload", "spawn", "boss", "mask", "camp", "raid", "locate", "info", "killall", "debug");
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("camp")) return List.of("create", "remove");
            if (args[0].equalsIgnoreCase("raid")) {
                List<String> names = new ArrayList<>();
                for (Player p : Bukkit.getOnlinePlayers()) names.add(p.getName());
                return names;
            }
            return Arrays.stream(TribeType.values()).map(Enum::name).toList();
        }
        if (args.length == 3 && (args[0].equalsIgnoreCase("camp") || args[0].equalsIgnoreCase("raid"))) {
            return Arrays.stream(TribeType.values()).map(Enum::name).toList();
        }
        return List.of();
    }
}
