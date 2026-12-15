package com.uxplima.heads.adapter.inbound.command;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

public interface FaceTools {

    Optional<Player> online(String name);

    List<Component> preview(UUID reader, String name);

    void refresh(Player player);

    void welcome(Player player);
}
