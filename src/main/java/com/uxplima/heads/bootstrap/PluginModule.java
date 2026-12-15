package com.uxplima.heads.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.IntStream;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;

import com.uxplima.heads.adapter.inbound.command.FaceTools;
import com.uxplima.heads.adapter.inbound.command.HeadsCommand;
import com.uxplima.heads.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.heads.adapter.inbound.listener.LanguageListener;
import com.uxplima.heads.adapter.inbound.listener.SkinListener;
import com.uxplima.heads.adapter.outbound.BukkitWelcome;
import com.uxplima.heads.adapter.outbound.FacePlaceholders;
import com.uxplima.heads.adapter.outbound.FaceRows;
import com.uxplima.heads.adapter.outbound.FolderSkinFiles;
import com.uxplima.heads.adapter.outbound.HttpAccountIds;
import com.uxplima.heads.adapter.outbound.HttpSkinDownloads;
import com.uxplima.heads.adapter.outbound.ImageIoSkinDecoder;
import com.uxplima.heads.adapter.outbound.PaperNameLookup;
import com.uxplima.heads.adapter.outbound.PluginHealth;
import com.uxplima.heads.adapter.outbound.PluginSettings;
import com.uxplima.heads.adapter.outbound.ProfileTextures;
import com.uxplima.heads.application.FaceLibrary;
import com.uxplima.heads.application.PlayerFaces;
import com.uxplima.heads.application.message.Keys;
import com.uxplima.heads.domain.Face;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final String SKINS = "skins";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable TaskHandle saveTask;

    private @Nullable HttpSkinDownloads downloads;
    private @Nullable HttpAccountIds accountIds;
    private @Nullable FolderSkinFiles skinFiles;
    private @Nullable FaceLibrary library;
    private @Nullable PlayerFaces faces;
    private @Nullable Runnable unpublish;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages messages = new Messages(styledCatalog(), resolver);
        this.messages = messages;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        PlayerFaces players = buildFaces(scheduler);
        Server server = plugin.getServer();
        FaceRows rows = new FaceRows(() -> settings.current().look(), BedrockDetector.resolving(server));
        BukkitWelcome welcome = new BukkitWelcome(
                server,
                plugin,
                scheduler,
                settings::current,
                messages,
                styler(),
                rows,
                players,
                plugin.getSLF4JLogger());

        server.getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        server.getPluginManager().registerEvents(new SkinListener(players, welcome, settings::current), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        publishPlaceholders(players, rows);
        catchUp(players);
        scheduler.async(this::sweepSkins);
        registerCommands(scheduler, messages, choices, tools(players, rows, welcome));
    }

    private PlayerFaces buildFaces(Scheduler scheduler) {
        Executor lane = scheduler::async;
        HttpSkinDownloads fetcher =
                new HttpSkinDownloads(() -> settings.current().skins().timeout());
        FolderSkinFiles kept =
                new FolderSkinFiles(plugin.getDataFolder().toPath().resolve(SKINS));
        FaceLibrary faceLibrary = new FaceLibrary(
                fetcher,
                new ImageIoSkinDecoder(),
                kept,
                lane,
                () -> settings.current().library());
        HttpAccountIds ids = new HttpAccountIds(
                HttpAccountIds.ACCOUNT_SERVICE, () -> settings.current().skins().timeout());
        PlayerFaces players = new PlayerFaces(
                faceLibrary,
                new PaperNameLookup(plugin.getServer(), ids),
                lane,
                () -> settings.current().players());
        this.downloads = fetcher;
        this.accountIds = ids;
        this.skinFiles = kept;
        this.library = faceLibrary;
        this.faces = players;
        return players;
    }

    private void publishPlaceholders(PlayerFaces players, FaceRows rows) {
        FacePlaceholders placeholders = new FacePlaceholders(players, rows);
        this.unpublish = PlaceholderExpansions.registered(
                        FacePlaceholders.IDENTIFIER,
                        new PlaceholderRegistry().fallback(placeholders).relational(placeholders),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
    }

    private void catchUp(PlayerFaces players) {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            players.arrived(
                    player.getUniqueId(),
                    player.getName(),
                    ProfileTextures.of(player.getPlayerProfile()).orElse(null));
        }
    }

    private void sweepSkins() {
        FolderSkinFiles kept = skinFiles;
        if (kept == null) {
            return;
        }
        try {
            int forgotten = kept.forgetUnusedFor(
                    Duration.ofDays(settings.current().skins().keepDays()));
            if (forgotten > 0) {
                plugin.getSLF4JLogger().info("Deleted {} kept skins nobody wore for a while.", forgotten);
            }
        } catch (IOException unreadable) {
            plugin.getSLF4JLogger().warn("Cannot clear old skins out of {}: {}", SKINS, unreadable.getMessage());
        }
    }

    private FaceTools tools(PlayerFaces players, FaceRows rows, BukkitWelcome welcome) {
        Server server = plugin.getServer();
        return new FaceTools() {
            @Override
            public Optional<Player> online(String name) {
                return Optional.ofNullable(server.getPlayerExact(name));
            }

            @Override
            public List<Component> preview(UUID reader, String name) {
                Optional<Face> face = online(name)
                        .map(player -> players.faceOf(player.getUniqueId()))
                        .orElseGet(() -> players.faceOfName(name));
                return IntStream.rangeClosed(1, Face.SIZE)
                        .mapToObj(row -> rows.component(reader, face, row))
                        .toList();
            }

            @Override
            public void refresh(Player player) {
                players.renew(
                        player.getUniqueId(),
                        player.getName(),
                        ProfileTextures.of(player.getPlayerProfile()).orElse(null));
            }

            @Override
            public void welcome(Player player) {
                welcome.run(player, settings.current().welcome().effectsFor(false));
            }
        };
    }

    private List<HealthCheck> healthChecks() {
        FaceLibrary faceLibrary = Objects.requireNonNull(library, "library");
        FolderSkinFiles kept = Objects.requireNonNull(skinFiles, "skinFiles");
        return List.of(
                PluginHealth.faces(faceLibrary::size, kept::count),
                PluginHealth.fetches(faceLibrary::lastFailure),
                PluginHealth.fallback(
                        () -> settings.current().look().fallback(),
                        () -> settings.current().skins().hosts()),
                PluginHealth.placeholders(() -> unpublish != null));
    }

    void shutdown() {
        Operands.forgetEverything();
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        store = null;
        if (downloads != null) {
            downloads.close();
            downloads = null;
        }
        if (accountIds != null) {
            accountIds.close();
            accountIds = null;
        }
        faces = null;
        library = null;
        skinFiles = null;
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(Scheduler scheduler, Messages messages, LanguageChoices choices, FaceTools tools) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices));

        if (commands.isEnabled(HeadsCommand.KEY, "uxmheads")) {
            AnnotatedCommands.register(
                    plugin,
                    new HeadsCommand(
                            settings,
                            messages,
                            plugin.getPluginMeta().getVersion(),
                            scheduler,
                            this::healthChecks,
                            choices,
                            tools),
                    resolvers,
                    scheduler);
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        refaceEverybody();
    }

    private void refaceEverybody() {
        FaceLibrary faceLibrary = library;
        PlayerFaces players = faces;
        if (faceLibrary == null || players == null) {
            return;
        }
        faceLibrary.forgetFaces();
        players.forgetNames();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            players.renew(
                    player.getUniqueId(),
                    player.getName(),
                    ProfileTextures.of(player.getPlayerProfile()).orElse(null));
        }
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
