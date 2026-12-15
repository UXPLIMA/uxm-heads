package com.uxplima.heads.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.heads.adapter.outbound.BukkitWelcome;
import com.uxplima.heads.adapter.outbound.PluginSettings.Snapshot;
import com.uxplima.heads.adapter.outbound.ProfileTextures;
import com.uxplima.heads.application.PlayerFaces;

public final class SkinListener implements Listener {

    private final PlayerFaces faces;
    private final BukkitWelcome welcome;
    private final Supplier<Snapshot> settings;

    public SkinListener(PlayerFaces faces, BukkitWelcome welcome, Supplier<Snapshot> settings) {
        this.faces = Objects.requireNonNull(faces, "faces");
        this.welcome = Objects.requireNonNull(welcome, "welcome");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID id = event.getUniqueId();
        faces.arrived(
                id,
                event.getName(),
                ProfileTextures.of(event.getPlayerProfile()).orElse(null));
        awaitFace(id, settings.get().skins().waitAtLogin());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        faces.arrived(
                player.getUniqueId(),
                player.getName(),
                ProfileTextures.of(player.getPlayerProfile()).orElse(null));
        welcome.greet(player, !player.hasPlayedBefore());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        faces.left(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(PlayerConnectionCloseEvent event) {
        faces.left(event.getPlayerUniqueId());
    }

    private boolean awaitFace(UUID id, Duration wait) {
        if (wait.isZero() || wait.isNegative()) {
            return false;
        }
        try {
            faces.ready(id).get(wait.toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException noFaceInTime) {
            return false;
        }
    }
}
