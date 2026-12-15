package com.uxplima.heads.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

import com.uxplima.heads.adapter.outbound.PluginSettings.Snapshot;
import com.uxplima.heads.application.PlayerFaces;
import com.uxplima.heads.domain.Face;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

public final class BukkitWelcome {

    private static final String PLAYER = "player";

    private static final Pattern ROW = Pattern.compile('<' + FaceRows.TAG + ":(\\d)>");

    private final Server server;
    private final Scheduler scheduler;
    private final Supplier<Snapshot> settings;
    private final Messages messages;
    private final Styler styler;
    private final FaceRows rows;
    private final PlayerFaces faces;
    private final Logger logger;
    private final Wallet wallet;

    public BukkitWelcome(
            Server server,
            Plugin plugin,
            Scheduler scheduler,
            Supplier<Snapshot> settings,
            Messages messages,
            Styler styler,
            FaceRows rows,
            PlayerFaces faces,
            Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.rows = Objects.requireNonNull(rows, "rows");
        this.faces = Objects.requireNonNull(faces, "faces");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.wallet = BridgedWallet.ofServer(
                Economies.vault(),
                System.getLogger(Objects.requireNonNull(plugin, "plugin").getName()));
    }

    public void greet(Player player, boolean first) {
        Objects.requireNonNull(player, "player");
        Snapshot now = settings.get();
        List<String> effects = now.welcome().effectsFor(first);
        if (!now.welcome().enabled() || effects.isEmpty()) {
            return;
        }
        Duration wait = now.skins().waitAtLogin();
        CompletableFuture<?> unused = faces.ready(player.getUniqueId())
                .copy()
                .orTimeout(Math.max(1, wait.toMillis()), TimeUnit.MILLISECONDS)
                .whenComplete((face, failure) ->
                        scheduler.entityLater(player, now.welcome().delay(), () -> run(player, effects)));
    }

    public void run(Player player, List<String> effects) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(effects, "effects");
        Optional<Face> face = faces.faceOf(player.getUniqueId());
        ActionContext context = contextFor(player, face);
        for (String line : effects) {
            Optional<String> named = NameFill.into(line, player.getName());
            if (named.isEmpty()) {
                logger.warn(
                        "This welcome line names the player and {} is not a name an account can have, so it was skipped: {}",
                        player.getName(),
                        line);
                continue;
            }
            try {
                ActionList.parse(List.of(rowsIn(named.get(), player, face))).run(context);
            } catch (IllegalArgumentException unreadable) {
                logger.warn(
                        "This welcome line cannot be read, so it did nothing: {} ({})", line, unreadable.getMessage());
            } catch (ActionCostException unaffordable) {
                logger.debug("This welcome line asked for a cost the player could not pay: {}", line);
            }
        }
    }

    private ActionContext contextFor(Player player, Optional<Face> face) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .words(path -> words(player, player, face, path))
                .perReader(
                        (reader, path) -> words(reader, player, face, path),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .player(player)
                .broadcast(server)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .playerSink(player::performCommand)
                .barShown((reader, bar) -> {})
                .wallet(wallet)
                .itemStore(ItemStore.inventory())
                .later(takesTheBarDown(player))
                .build();
    }

    private String words(Audience reader, Player subject, Optional<Face> face, String path) {
        UUID readerId = reader instanceof Player each ? each.getUniqueId() : subject.getUniqueId();
        return MiniMessage.miniMessage()
                .serialize(messages.render(
                        reader,
                        MessageKey.of(path, path),
                        Placeholder.unparsed(PLAYER, subject.getName()),
                        rows.tags(readerId, face)));
    }

    private String rowsIn(String named, Player player, Optional<Face> face) {
        Matcher row = ROW.matcher(named);
        return row.replaceAll(match ->
                Matcher.quoteReplacement(rows.source(player.getUniqueId(), face, Integer.parseInt(match.group(1)))));
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
