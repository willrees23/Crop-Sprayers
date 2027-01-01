package com.github.willrees23;

import com.github.willrees23.command.CropSprayersCommand;
import com.github.willrees23.command.actions.CreateSubCommand;
import com.github.willrees23.command.actions.ListSubCommand;
import com.github.willrees23.command.actions.RemoveSubCommand;
import com.github.willrees23.command.parameters.CropSprayerParameterType;
import com.github.willrees23.config.DefaultConfig;
import com.github.willrees23.config.MessagesConfig;
import com.github.willrees23.sprayer.CropSprayer;
import com.github.willrees23.sprayer.CropSprayerManager;
import de.exlll.configlib.ConfigLib;
import de.exlll.configlib.YamlConfigurations;
import lombok.Getter;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import revxrsal.commands.Lamp;
import revxrsal.commands.bukkit.BukkitLamp;
import revxrsal.commands.bukkit.BukkitVisitors;
import revxrsal.commands.bukkit.actor.BukkitCommandActor;

import java.nio.file.Path;

public class CropSprayersPlugin extends JavaPlugin {

    @Getter
    private static CropSprayersPlugin instance;
    @Getter
    private CropSprayerManager cropSprayerManager;

    @Getter
    private Lamp<BukkitCommandActor> lamp;
    @Getter
    private DefaultConfig defaultConfig;
    @Getter
    private MessagesConfig messagesConfig;

    @Override
    public void onEnable() {
        instance = this;

        reloadAllConfigs();

        PluginManager pm = getServer().getPluginManager();
        cropSprayerManager = new CropSprayerManager();
        pm.registerEvents(cropSprayerManager, this);

        lamp = lampBuilder()
                .parameterTypes(types -> types.addParameterType(CropSprayer.class, new CropSprayerParameterType()))
                .build();
        lamp.register(new CropSprayersCommand(), new CreateSubCommand(), new RemoveSubCommand(), new ListSubCommand());

        // worlds are loaded before plugins enable, so saved locations resolve here
        cropSprayerManager.loadSprayers();
    }

    @Override
    public void onDisable() {
        // stops the tasks and clears the armour stands, but leaves the files in
        // place so every sprayer returns on the next start
        if (cropSprayerManager != null) {
            cropSprayerManager.stopSprayers();
        }

        if (lamp != null) {
            lamp.unregisterAllCommands();
        }
    }

    // Lamp reaches into server internals for its Brigadier support, which a new
    // Minecraft version can break (Spigot 26.4 does). plain Bukkit commands still
    // work there, so fall back to them rather than failing to enable
    private Lamp.Builder<BukkitCommandActor> lampBuilder() {
        try {
            return BukkitLamp.builder(this);
        } catch (LinkageError error) {
            getLogger().info("Brigadier commands are not supported on this server version, using standard commands.");
            // What BukkitLamp.builder sets up, less the Brigadier step.
            return Lamp.<BukkitCommandActor>builder()
                    .accept(BukkitVisitors.legacyColorCodes())
                    .accept(BukkitVisitors.bukkitSenderResolver())
                    .accept(BukkitVisitors.bukkitParameterTypes(false))
                    .accept(BukkitVisitors.bukkitExceptionHandler())
                    .accept(BukkitVisitors.bukkitPermissions())
                    .accept(BukkitVisitors.registrationHooks(this))
                    .accept(BukkitVisitors.pluginContextParameters(this));
        }
    }

    public void reloadAllConfigs() {
        reloadDefaultConfig();
        reloadMessagesConfig();
    }

    public void reloadDefaultConfig() {
        Path path = getDataFolder().toPath().resolve("config.yml");
        defaultConfig = YamlConfigurations.update(path, DefaultConfig.class, ConfigLib.BUKKIT_DEFAULT_PROPERTIES);
    }

    public void reloadMessagesConfig() {
        Path path = getDataFolder().toPath().resolve("messages.yml");
        messagesConfig = YamlConfigurations.update(path, MessagesConfig.class, ConfigLib.BUKKIT_DEFAULT_PROPERTIES);
    }

    public DefaultConfig sprayerConfig() {
        return defaultConfig;
    }
}
