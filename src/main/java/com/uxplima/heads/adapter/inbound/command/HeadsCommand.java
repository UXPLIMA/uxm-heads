package com.uxplima.heads.adapter.inbound.command;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.heads.adapter.outbound.PluginSettings;
import com.uxplima.heads.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = HeadsCommand.KEY, fallbackName = "uxmheads", description = "Draw players' faces in chat")
public final class HeadsCommand {

    public static final String KEY = "uxmheads";

    private static final UUID CONSOLE = new UUID(0L, 0L);

    private final PluginSettings settings;
    private final Messages messages;
    private final String version;
    private final Scheduler scheduler;
    private final Supplier<List<HealthCheck>> health;
    private final FaceTools faces;
    private final LanguageBranch language;
    private final LanguageOfAnotherPlayer another;

    public HeadsCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            Scheduler scheduler,
            Supplier<List<HealthCheck>> health,
            LanguageChoices choices,
            FaceTools faces) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.health = Objects.requireNonNull(health, "health");
        this.faces = Objects.requireNonNull(faces, "faces");
        this.language = new LanguageBranch(
                messages, choices, () -> settings.current().language().forcedLocale());
        this.another = new LanguageOfAnotherPlayer(
                messages, choices, () -> settings.current().language().forcedLocale());
    }

    @Subcommand("")
    @Permission("uxmheads.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "preview", fallbackName = "preview", description = "See a player's face as you would in chat")
    @Permission("uxmheads.admin.preview")
    public void preview(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        UUID reader = sender.bukkit() instanceof Player player ? player.getUniqueId() : CONSOLE;
        messages.send(sender.bukkit(), Keys.PREVIEW_HEADER, Text.placeholder("player", name));
        for (Component row : faces.preview(reader, name)) {
            messages.send(sender.bukkit(), Keys.PREVIEW_ROW, Text.component("row", row));
        }
    }

    @FromConfig(value = "refresh", fallbackName = "refresh", description = "Read a player's skin again")
    @Permission("uxmheads.admin.refresh")
    public void refresh(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        Optional<Player> player = faces.online(name);
        if (player.isEmpty()) {
            messages.send(sender.bukkit(), Keys.NOT_ONLINE, Text.placeholder("player", name));
            return;
        }
        faces.refresh(player.get());
        messages.send(
                sender.bukkit(),
                Keys.REFRESHED,
                Text.placeholder("player", player.get().getName()));
    }

    @FromConfig(value = "welcome", fallbackName = "welcome", description = "Send a player the welcome again")
    @Permission("uxmheads.admin.welcome")
    public void welcome(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        Optional<Player> player = faces.online(name);
        if (player.isEmpty()) {
            messages.send(sender.bukkit(), Keys.NOT_ONLINE, Text.placeholder("player", name));
            return;
        }
        faces.welcome(player.get());
        messages.send(
                sender.bukkit(),
                Keys.WELCOME_SENT,
                Text.placeholder("player", player.get().getName()));
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
    @Permission("uxmheads.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmheads.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission("uxmheads.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @Permission("uxmheads.language")
    @PlayerOnly
    public void language(Sender sender) {
        language.show(player(sender));
    }

    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @Permission("uxmheads.language")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String chosen) {
        language.set(player(sender), chosen);
    }

    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @Permission("uxmheads.language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        language.reset(player(sender));
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmheads.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String chosen) {
        another.set(sender.bukkit(), name, chosen);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmheads.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        another.reset(sender.bukkit(), name);
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    private static Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
