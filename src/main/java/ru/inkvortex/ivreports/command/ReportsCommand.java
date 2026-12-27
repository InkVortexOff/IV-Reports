package ru.inkvortex.ivreports.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.inkvortex.ivreports.IVReportsPlugin;
import ru.inkvortex.ivreports.service.ReportManager;
import ru.inkvortex.ivreports.service.ReportService;
import ru.inkvortex.ivreports.util.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ReportsCommand implements CommandExecutor, TabCompleter {

    private final IVReportsPlugin plugin;

    public ReportsCommand(IVReportsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase();
        if ("report".equals(name)) {
            return handleReport(sender, args);
        }
        if ("reports".equals(name)) {
            return handleReports(sender, args);
        }
        return handleAdmin(sender, args);
    }

    private boolean handleReport(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            plugin.getSettings().send(sender, "player-only");
            return true;
        }
        if (!sender.hasPermission("ivreports.use")) {
            plugin.getSettings().send(sender, "no-permission");
            return true;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return true;
        }
        Player player = (Player) sender;
        String target = args[0];
        String reason = Text.join(args, 1);
        int min = plugin.getSettings().getMinReasonLength();
        int max = plugin.getSettings().getMaxReasonLength();
        if (reason.length() < min) {
            plugin.getSettings().send(sender, "reason-short", "min", String.valueOf(min));
            return true;
        }
        if (reason.length() > max) {
            plugin.getSettings().send(sender, "reason-long", "max", String.valueOf(max));
            return true;
        }
        if (target.length() > 16 || !target.matches("[A-Za-z0-9_]{1,16}")) {
            plugin.getSettings().send(sender, "unknown-player", "target", target);
            return true;
        }
        if (!player.hasPermission("ivreports.bypass.cooldown")
                && plugin.getManager().isOnCooldown(player.getUniqueId(), plugin.getSettings().getCooldownSeconds())) {
            long left = plugin.getManager().cooldownLeft(player.getUniqueId(), plugin.getSettings().getCooldownSeconds());
            plugin.getSettings().send(sender, "cooldown", "time", String.valueOf(left));
            return true;
        }
        plugin.getService().submit(player, target, reason);
        return true;
    }

    private boolean handleReports(CommandSender sender, String[] args) {
        if (!sender.hasPermission("ivreports.staff")) {
            plugin.getSettings().send(sender, "no-permission");
            return true;
        }
        ReportService service = plugin.getService();
        if (args.length == 0) {
            service.sendQueueStaff(sender, "open", 1);
            return true;
        }
        String sub = args[0].toLowerCase();
        if ("help".equals(sub)) {
            sendHelp(sender);
            return true;
        }
        if ("approve".equals(sub) || "deny".equals(sub)) {
            if (!sender.hasPermission("ivreports.manage")) {
                plugin.getSettings().send(sender, "no-permission");
                return true;
            }
            if (args.length < 2) {
                sendHelp(sender);
                return true;
            }
            long id;
            try {
                id = Long.parseLong(args[1]);
            } catch (NumberFormatException exception) {
                plugin.getSettings().send(sender, "report-not-found", "id", args[1]);
                return true;
            }
            String comment = args.length > 2 ? Text.join(args, 2) : "";
            service.decide(sender, id, "approve".equals(sub), comment);
            return true;
        }
        if ("all".equals(sub) || "open".equals(sub) || "approved".equals(sub) || "denied".equals(sub)) {
            int page = 1;
            if (args.length > 1) {
                try {
                    page = Integer.parseInt(args[1]);
                } catch (NumberFormatException ignored) {
                }
            }
            service.sendQueueStaff(sender, sub, Math.max(1, page));
            return true;
        }
        if (sub.startsWith("#")) {
            long id;
            try {
                id = Long.parseLong(sub.substring(1));
            } catch (NumberFormatException exception) {
                plugin.getSettings().send(sender, "report-not-found", "id", sub.substring(1));
                return true;
            }
            service.sendDetail(sender, id);
            return true;
        }
        try {
            service.sendQueueStaff(sender, "open", Integer.parseInt(sub));
            return true;
        } catch (NumberFormatException ignored) {
        }
        service.sendQueueStaff(sender, "open", 1);
        return true;
    }

    private boolean handleAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("ivreports.admin")) {
            plugin.getSettings().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            sendHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase();
        if ("reload".equals(sub)) {
            plugin.reloadConfig();
            plugin.getSettings().load(plugin.getConfig());
            plugin.getSettings().send(sender, "reloaded");
            return true;
        }
        if ("stats".equals(sub)) {
            plugin.getService().stats(sender);
            return true;
        }
        if ("purge".equals(sub)) {
            int days = 30;
            if (args.length > 1) {
                try {
                    days = Math.max(1, Integer.parseInt(args[1]));
                } catch (NumberFormatException ignored) {
                }
            }
            plugin.getService().purge(sender, days);
            return true;
        }
        sendHelp(sender);
        return true;
    }

    private void sendHelp(CommandSender sender) {
        for (String line : plugin.getSettings().lines("help")) {
            sender.sendMessage(line);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        String name = command.getName().toLowerCase();
        if ("report".equals(name)) {
            if (args.length == 1) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (online.getName().startsWith(args[0])) {
                        result.add(online.getName());
                    }
                }
            }
            return result;
        }
        if ("reports".equals(name)) {
            if (args.length == 1) {
                for (String sub : Arrays.asList("open", "all", "approved", "denied", "approve", "deny", "help")) {
                    if (sub.startsWith(args[0].toLowerCase())) {
                        result.add(sub);
                    }
                }
            } else if (args.length == 2 && ("approve".equalsIgnoreCase(args[0]) || "deny".equalsIgnoreCase(args[0]))) {
                result.add("<id>");
            }
            return result;
        }
        if (args.length == 1) {
            for (String sub : Arrays.asList("reload", "stats", "purge", "help")) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    result.add(sub);
                }
            }
        }
        return result;
    }
}
