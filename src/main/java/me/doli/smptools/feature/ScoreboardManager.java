package me.doli.smptools.feature;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import me.doli.smptools.Feature;
import me.doli.smptools.SMPTools;
import me.doli.smptools.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-player sidebar from config.yml (scoreboard.title / scoreboard.lines). */
public final class ScoreboardManager implements Listener {

    private static final String OBJECTIVE = "smptools";

    private final SMPTools plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();

    public ScoreboardManager(SMPTools plugin) {
        this.plugin = plugin;
    }

    public void start() {
        long interval = Math.max(1, plugin.getConfig().getLong("scoreboard.update-ticks", 20));
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, interval, interval);
    }

    public void refresh() {
        update();
    }

    private void update() {
        boolean on = plugin.features().on(Feature.SCOREBOARD);
        if (!on) {
            if (!boards.isEmpty()) {
                Scoreboard main = Bukkit.getScoreboardManager().getMainScoreboard();
                for (UUID id : boards.keySet()) {
                    Player p = Bukkit.getPlayer(id);
                    if (p != null && p.getScoreboard() == boards.get(id)) p.setScoreboard(main);
                }
                boards.clear();
            }
            return;
        }
        String title = plugin.getConfig().getString("scoreboard.title", "<green>SMP");
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines");
        for (Player p : Bukkit.getOnlinePlayers()) render(p, title, lines);
    }

    private void render(Player p, String title, List<String> lines) {
        Scoreboard board = boards.computeIfAbsent(p.getUniqueId(), id -> Bukkit.getScoreboardManager().getNewScoreboard());
        if (p.getScoreboard() != board) p.setScoreboard(board);
        Objective obj = board.getObjective(OBJECTIVE);
        if (obj == null) {
            obj = board.registerNewObjective(OBJECTIVE, Criteria.DUMMY, Text.c(title));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
            obj.numberFormat(NumberFormat.blank());
        }
        obj.displayName(Text.c(Text.placeholders(title, p)));
        int size = Math.min(lines.size(), 15);
        for (String entry : board.getEntries()) {
            int idx = entry.startsWith("line") ? parse(entry.substring(4)) : -1;
            if (idx < 0 || idx >= size) board.resetScores(entry);
        }
        for (int i = 0; i < size; i++) {
            Score score = obj.getScore("line" + i);
            score.setScore(size - i);
            score.customName(Text.c(Text.placeholders(lines.get(i), p)));
        }
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        boards.remove(e.getPlayer().getUniqueId());
    }
}
