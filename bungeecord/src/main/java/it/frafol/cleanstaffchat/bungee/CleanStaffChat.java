package it.frafol.cleanstaffchat.bungee;

import com.imaginarycode.minecraft.redisbungee.RedisBungeeAPI;
import de.myzelyam.api.vanish.BungeeVanishAPI;
import it.frafol.cleanstaffchat.bungee.channel.ChannelCommand;
import it.frafol.cleanstaffchat.bungee.channel.ChannelListener;
import it.frafol.cleanstaffchat.bungee.channel.ChannelMuteCommand;
import it.frafol.cleanstaffchat.bungee.channel.ChannelToggleCommand;
import it.frafol.cleanstaffchat.bungee.channel.ChatChannel;
import it.frafol.cleanstaffchat.bungee.enums.*;
import it.frafol.cleanstaffchat.bungee.general.commands.MuteChatCommand;
import it.frafol.cleanstaffchat.bungee.hooks.RedisListener;
import it.frafol.cleanstaffchat.bungee.objects.LibertyBansUtil;
import it.frafol.cleanstaffchat.bungee.objects.SwitchUtil;
import it.frafol.cleanstaffchat.bungee.objects.TextFile;
import it.frafol.cleanstaffchat.bungee.staffchat.commands.DebugCommand;
import it.frafol.cleanstaffchat.bungee.staffchat.commands.ReloadCommand;
import it.frafol.cleanstaffchat.bungee.staffchat.listeners.ListChatListener;
import it.frafol.cleanstaffchat.bungee.staffchat.listeners.JoinListener;
import it.frafol.cleanstaffchat.bungee.staffchat.listeners.ServerListener;
import litebans.api.Database;
import lombok.Getter;
import lombok.SneakyThrows;
import net.byteflux.libby.BungeeLibraryManager;
import net.byteflux.libby.Library;
import net.byteflux.libby.relocation.Relocation;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.internal.utils.JDALogger;
import net.kyori.adventure.platform.bungeecord.BungeeAudiences;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.scheduler.ScheduledTask;
import org.simpleyaml.configuration.file.YamlFile;
import ru.vyarus.yaml.updater.YamlUpdater;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Getter
public class CleanStaffChat extends Plugin {

    private JDA jda;
    private String discordToken;
    private ScheduledTask jdaTask;
    private boolean activityWarningShown;
    private final List<ChannelListener> channelListeners = new ArrayList<>();
    private ListChatListener staffListListener;

    @Getter
    public BungeeAudiences bungeeAudiences;

    private TextFile configTextFile;
    private TextFile messagesTextFile;
    private TextFile discordTextFile;
    private TextFile aliasesTextFile;
    private TextFile redisTextFile;
    private TextFile serversTextFile;
    private TextFile versionTextFile;

    @Getter
    private boolean update = false;

    @Getter
    private String updatedVersion = "";

    public boolean updated = false;

    private final boolean getSpicord = getProxy().getPluginManager().getPlugin("Spicord") != null;

    @Getter
    public static CleanStaffChat instance;

    @SneakyThrows
    @Override
    public void onEnable() {

        instance = this;

        BungeeLibraryManager bungeeLibraryManager = new BungeeLibraryManager(this);

        Library yaml;
        final Relocation yamlrelocation = new Relocation("yaml", "it{}frafol{}libs{}yaml");
        yaml = Library.builder()
                .groupId("me{}carleslc{}Simple-YAML")
                .artifactId("Simple-Yaml")
                .version("1.8.4")
                .url("https://github.com/Carleslc/Simple-YAML/releases/download/1.8.4/Simple-Yaml-1.8.4.jar")
                .relocate(yamlrelocation)
                .build();

        final Relocation updaterrelocation = new Relocation("updater", "it{}frafol{}libs{}updater");
        Library updater = Library.builder()
                .groupId("ru{}vyarus")
                .artifactId("yaml-config-updater")
                .version("1.4.2")
                .relocate(updaterrelocation)
                .build();

        final Relocation kotlin = new Relocation("kotlin", "it{}frafol{}libs{}kotlin");
        Library discord = Library.builder()
                .groupId("net{}dv8tion")
                .artifactId("JDA")
                .version("6.7.0")
                .relocate(kotlin)
                .url("https://github.com/discord-jda/JDA/releases/download/v6.7.0/JDA-6.7.0-withDependencies-min.jar")
                .build();

        Library adventureKey = Library.builder()
                .groupId("net{}kyori")
                .artifactId("adventure-key")
                .version("4.17.0")
                .build();

        Library examinationApi = Library.builder()
                .groupId("net{}kyori")
                .artifactId("examination-api")
                .version("1.3.0")
                .build();

        Library examinationString = Library.builder()
                .groupId("net{}kyori")
                .artifactId("examination-string")
                .version("1.3.0")
                .build();

        Library adventureApi = Library.builder()
                .groupId("net{}kyori")
                .artifactId("adventure-api")
                .version("4.17.0")
                .build();

        Library miniMessage = Library.builder()
                .groupId("net{}kyori")
                .artifactId("adventure-text-minimessage")
                .version("4.17.0")
                .build();

        Library legacySerializer = Library.builder()
                .groupId("net{}kyori")
                .artifactId("adventure-text-serializer-legacy")
                .version("4.17.0")
                .build();

        bungeeLibraryManager.addMavenCentral();
        bungeeLibraryManager.addJitPack();
        bungeeLibraryManager.loadLibrary(updater);
        bungeeLibraryManager.loadLibrary(examinationApi);
        bungeeLibraryManager.loadLibrary(examinationString);
        bungeeLibraryManager.loadLibrary(adventureKey);
        bungeeLibraryManager.loadLibrary(adventureApi);
        bungeeLibraryManager.loadLibrary(legacySerializer);
        bungeeLibraryManager.loadLibrary(miniMessage);
        bungeeLibraryManager.loadLibrary(discord);
        bungeeLibraryManager.loadLibrary(yaml);

        getLogger().info("""
                
                §d  ___  __    ____    __    _  _    ___   ___\s
                 / __)(  )  ( ___)  /__\\  ( \\( )  / __) / __)
                ( (__  )(__  )__)  /(__)\\  )  (   \\__ \\( (__\s
                 \\___)(____)(____)(__)(__)(_)\\_)  (___/ \\___)
                """);

        getLogger().info("Server version: " + getProxy().getVersion());
        checkIncompatibilities();

        loadFiles();
        updateConfig();
        getLogger().info("§7Configurations loaded §dsuccessfully§7!");

        if (BungeeConfig.UPDATE_CHECK.get(Boolean.class)) {
            getProxy().getScheduler().schedule(this, this::UpdateChecker, 0, 1, TimeUnit.HOURS);
        }

        startJDA();

        getProxy().getPluginManager().registerCommand(this, new ReloadCommand());
        getProxy().getPluginManager().registerCommand(this, new DebugCommand(this));
        getProxy().getPluginManager().registerListener(this, new DebugCommand(this));

        if (BungeeConfig.STAFFLIST_MODULE.get(Boolean.class)) {
            registerStaffList();
        }

        for (ChatChannel channel : ChatChannel.values()) {
            registerChannel(channel);
        }

        registerStaffExtras();

        if (BungeeConfig.MUTECHAT_MODULE.get(Boolean.class)) {
            registerMuteChat();
        }

        if (BungeeConfig.WORKAROUND_KICK.get(Boolean.class)) {
            getProxy().getPluginManager().registerListener(this, new SwitchUtil(this));
        }

        if (BungeeRedis.REDIS_ENABLE.get(Boolean.class) && getProxy().getPluginManager().getPlugin("RedisBungee") == null) {
            getLogger().severe("RedisBungee was not found, the RedisBungee hook won't work.");
        }

        if (BungeeRedis.REDIS_ENABLE.get(Boolean.class) && getProxy().getPluginManager().getPlugin("RedisBungee") != null) {
            registerRedisBungee();
            getLogger().info("§7Hooked into RedisBungee §dsuccessfully§7!");
        }

        if (isPremiumVanish()) {
            getLogger().info("§7Hooked into PremiumVanish §dsuccessfully§7!");
        }

        if (BungeeConfig.STATS.get(Boolean.class)) {
            new Metrics(this, 16449);
            getLogger().info("§7Metrics loaded §asuccessfully§7!");
        }

        syncDiscordListeners();
        getProxy().registerChannel("cleansc:cancel");
        getLogger().info("§7Plugin successfully §denabled§7!");
    }

    public YamlFile getConfigTextFile() {
        return getInstance().configTextFile.getConfig();
    }

    public YamlFile getMessagesTextFile() {
        return getInstance().messagesTextFile.getConfig();
    }

    public YamlFile getDiscordTextFile() {
        return getInstance().discordTextFile.getConfig();
    }

    public YamlFile getAliasesTextFile() {
        return getInstance().aliasesTextFile.getConfig();
    }

    public YamlFile getRedisTextFile() {
        return getInstance().redisTextFile.getConfig();
    }

    public YamlFile getServersTextFile() {
        return getInstance().serversTextFile.getConfig();
    }

    public YamlFile getVersionTextFile() {
        return getInstance().versionTextFile.getConfig();
    }

    private void checkIncompatibilities() {
        if (getSpicord) {
            getLogger().severe("Spicord found, this plugin is completely unsupported and you won't receive any support.");
        }
    }

    private boolean getLiteBans() {
        return getProxy().getPluginManager().getPlugin("LiteBans") != null;
    }

    private boolean getLibertyBans() {
        return getProxy().getPluginManager().getPlugin("LibertyBans") != null;
    }

    public boolean isMuted(ProxiedPlayer player) {
        if (getLiteBans()) return Database.get().isPlayerMuted(player.getUniqueId(), (player.getSocketAddress() instanceof java.net.InetSocketAddress ? ((java.net.InetSocketAddress) player.getSocketAddress()).getAddress().getHostAddress() : null));
        if (getLibertyBans()) return LibertyBansUtil.isMuted(player.getUniqueId());
        return false;
    }

    @Override
    public void onDisable() {
        getLogger().info("§7Deleting §dinstances§7...");

        if (jdaTask != null) jdaTask.cancel();
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }

        instance = null;
        configTextFile = null;

        getProxy().unregisterChannel("cleansc:cancel");
        getLogger().info("§7Successfully §ddisabled§7.");
    }

    public void startJDA() {
        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class) || jda != null) return;

        final String token = BungeeDiscordConfig.DISCORD_TOKEN.get(String.class);
        if (token == null || token.isBlank()) {
            getLogger().severe("Discord is enabled but the token in discord.yml is empty, Discord hook skipped.");
            return;
        }

        try {
            disableFallbackLogger();
            jda = JDABuilder.createDefault(token).enableIntents(GatewayIntent.MESSAGE_CONTENT).build();
            discordToken = token;
        } catch (ExceptionInInitializerError | RuntimeException e) {
            jda = null;
            getLogger().severe("Invalid Discord configuration, please check your discord.yml file.");
            getLogger().severe("Make sure you are not using any strange forks (like Aegis).");
            return;
        }

        updateJDATask();
        syncDiscordListeners();
        getLogger().info("§7Hooked into Discord §dsuccessfully§7!");
    }

    private void stopJDA() {
        if (jdaTask != null) {
            jdaTask.cancel();
            jdaTask = null;
        }
        if (jda != null) {
            jda.shutdownNow();
            jda = null;
        }
        discordToken = null;
    }

    /**
     * Applies discord.yml changes after /screload: starts Discord when it was enabled,
     * stops it (inbound and outbound) when it was disabled, restarts it when the token
     * changed, and (re)registers the Discord listeners according to the module toggles.
     */
    public void reloadDiscord() {
        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class)) {
            stopJDA();
            return;
        }
        final String token = BungeeDiscordConfig.DISCORD_TOKEN.get(String.class);
        if (jda != null && token != null && !token.equals(discordToken)) stopJDA();
        if (jda == null) startJDA();
        else syncDiscordListeners();
    }

    private void syncDiscordListeners() {
        if (jda == null) return;
        for (ChannelListener listener : channelListeners) {
            jda.removeEventListener(listener);
        }
        if (staffListListener != null) jda.removeEventListener(staffListListener);
        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class)) return;

        for (int i = 0; i < channelListeners.size(); i++) {
            final ChatChannel channel = ChatChannel.values()[i];
            if (channel.isEnabled() && channel.settings.discordModule.get(Boolean.class)) {
                jda.addEventListener(channelListeners.get(i));
            }
        }
        // Staff list on Discord only needs its own module and channel id, not the staffchat one.
        if (staffListListener != null && BungeeConfig.STAFFLIST_MODULE.get(Boolean.class)) {
            jda.addEventListener(staffListListener);
        }
    }

    private void disableFallbackLogger() {
        try {
            JDALogger.setFallbackLoggerEnabled(false);
        } catch (NoSuchMethodError ignored) {}
    }

    private void UpdateChecker() {
        new UpdateCheck(this).getVersion(version -> {
            if (compareVersions(getDescription().getVersion(), version) < 0) {
                if (BungeeConfig.AUTO_UPDATE.get(Boolean.class) && !updated) {
                    autoUpdate();
                    return;
                }
                if (!updated) {
                    update = true;
                    updatedVersion = version;
                    getLogger().warning("§eThere is a new update available, download it on SpigotMC!");
                }
            }
            if (compareVersions(getDescription().getVersion(), version) > 0) {
                getLogger().warning("§eYou are using a development version, please report any bugs!");
            }
        });
    }

    /** Compares dotted versions numerically ("2.0.0" is newer than "1.17.9"). */
    static int compareVersions(String first, String second) {
        final String[] a = first.split("\\.");
        final String[] b = second.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            final int left = i < a.length ? versionPart(a[i]) : 0;
            final int right = i < b.length ? versionPart(b[i]) : 0;
            if (left != right) return Integer.compare(left, right);
        }
        return 0;
    }

    private static int versionPart(String part) {
        try {
            return Integer.parseInt(part.replaceAll("\\D", ""));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void updateConfig() {
        if (getDescription().getVersion().equals(BungeeVersion.VERSION.get(String.class))) return;

        getLogger().info("§7Creating new §dconfigurations§7...");
        final String[] files = {"config.yml", "messages.yml", "discord.yml", "redis.yml", "aliases.yml", "servers.yml"};
        try {
            for (String file : files) {
                updateConfigFile(file);
            }
        } catch (Exception exception) {
            // Never block enabling because of the config update: keep the existing files
            // and do not mark the version as updated, so it is retried on the next start.
            getLogger().severe("Could not update configuration files, keeping the existing ones: " + exception.getMessage());
            return;
        }
        try {
            versionTextFile.getConfig().set("version", getDescription().getVersion());
            versionTextFile.getConfig().save();
        } catch (IOException exception) {
            getLogger().severe("Could not save version.yml: " + exception.getMessage());
            return;
        }
        loadFiles();
    }

    /** Merges new keys from the bundled default file; no network access involved. */
    private void updateConfigFile(String fileName) throws IOException {
        final File target = new File(getDataFolder(), fileName);
        if (!target.exists()) return;
        final File bundled = new File(getDataFolder(), fileName + ".bundled");
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(fileName)) {
            if (in == null) throw new IOException("Bundled " + fileName + " not found in the jar");
            Files.copy(in, bundled.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            YamlUpdater.create(target, bundled).backup(true).update();
        } finally {
            Files.deleteIfExists(bundled.toPath());
        }
    }

    @SuppressWarnings("removal")
    private void registerRedisBungee() {
        final RedisBungeeAPI redisBungeeAPI = RedisBungeeAPI.getRedisBungeeApi();
        getProxy().getPluginManager().registerListener(this, new RedisListener(this));
        for (ChatChannel channel : ChatChannel.values()) {
            redisBungeeAPI.registerPubSubChannels(channel.redisMessageChannel);
            redisBungeeAPI.registerPubSubChannels(channel.redisMuteChannel);
        }
        redisBungeeAPI.registerPubSubChannels(RedisListener.STAFF_AFK_CHANNEL);
        redisBungeeAPI.registerPubSubChannels(RedisListener.STAFF_OTHER_CHANNEL);
    }

    private void registerChannel(ChatChannel channel) {
        if (!channel.isEnabled()) {
            channelListeners.add(new ChannelListener(this, channel));
            return;
        }

        registerCommand(channel.aliases.main, labels -> new ChannelCommand(this, channel, labels));
        registerCommand(channel.aliases.mute, labels -> new ChannelMuteCommand(channel, labels));
        registerCommand(channel.aliases.toggle, labels -> new ChannelToggleCommand(channel, labels));

        final ChannelListener listener = new ChannelListener(this, channel);
        channelListeners.add(listener);
        getProxy().getPluginManager().registerListener(this, listener);
    }

    private void registerStaffExtras() {
        if (!ChatChannel.STAFF.isEnabled()) return;

        registerCommand(BungeeCommandsConfig.STAFFCHAT_AFK, labels -> new it.frafol.cleanstaffchat.bungee.staffchat.commands.AFKCommand());
        getProxy().getPluginManager().registerListener(this, new JoinListener(this));
        getProxy().getPluginManager().registerListener(this, new ServerListener(this));
    }

    private void registerCommand(BungeeCommandsConfig alias, java.util.function.Function<List<String>, Command> factory) {
        final List<String> labels = alias.getStringList();
        if (labels.isEmpty()) return;
        getProxy().getPluginManager().registerCommand(this, factory.apply(labels));
    }

    private void registerMuteChat() {
        getProxy().getPluginManager().registerCommand(this, new MuteChatCommand());
        getProxy().getPluginManager().registerListener(this, new it.frafol.cleanstaffchat.bungee.general.listeners.ChatListener(this));
    }

    private void registerStaffList() {

        if (getProxy().getPluginManager().getPlugin("LuckPerms") == null && getProxy().getPluginManager().getPlugin("UltraPermissions") == null) {
            getLogger().warning("You need LuckPerms or UltraPermissions to use StaffList.");
            return;
        }

        getProxy().getPluginManager().registerCommand(this, new it.frafol.cleanstaffchat.bungee.staffchat.commands.StaffListCommand());
        staffListListener = new ListChatListener(this);
    }

    private void loadFiles() {

        configTextFile = new TextFile(getDataFolder().toPath(), "config.yml");
        messagesTextFile = new TextFile(getDataFolder().toPath(), "messages.yml");
        discordTextFile = new TextFile(getDataFolder().toPath(), "discord.yml");
        aliasesTextFile = new TextFile(getDataFolder().toPath(), "aliases.yml");
        redisTextFile = new TextFile(getDataFolder().toPath(), "redis.yml");
        serversTextFile = new TextFile(getDataFolder().toPath(), "servers.yml");
        versionTextFile = new TextFile(getDataFolder().toPath(), "version.yml");

    }

    private void updateJDATask() {
        if (jdaTask != null) jdaTask.cancel();
        jdaTask = getProxy().getScheduler().schedule(this, this::updateJDA, 1L, 30L, TimeUnit.SECONDS);
    }

    public void updateJDA() {

        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class) || jda == null) {
            return;
        }

        final String activity = BungeeDiscordConfig.DISCORD_ACTIVITY.get(String.class);
        final String activityType = BungeeDiscordConfig.DISCORD_ACTIVITY_TYPE.get(String.class);
        if (activity == null || activity.isEmpty() || activityType == null || activityType.equalsIgnoreCase("NULL")) return;

        Activity.ActivityType type;
        try {
            type = Activity.ActivityType.valueOf(activityType.toUpperCase());
        } catch (IllegalArgumentException exception) {
            if (!activityWarningShown) {
                activityWarningShown = true;
                getLogger().warning("Invalid Discord activity type in discord.yml: " + activityType);
            }
            return;
        }
        if (type == Activity.ActivityType.STREAMING) {
            // Streaming activities require a URL, which discord.yml does not provide.
            if (!activityWarningShown) {
                activityWarningShown = true;
                getLogger().warning("Discord activity type STREAMING needs a URL and is not supported, using PLAYING instead.");
            }
            type = Activity.ActivityType.PLAYING;
        }

        final int online = isPremiumVanish()
                ? getProxy().getOnlineCount() - BungeeVanishAPI.getInvisiblePlayers().size()
                : getProxy().getOnlineCount();
        jda.getPresence().setActivity(Activity.of(type,
                activity.replace("%players%", String.valueOf(online))));
    }

    public void autoUpdate() {
        try {
            String fileUrl = "https://github.com/frafol/CleanStaffChat/releases/download/release/CleanStaffChat.jar";
            String destination = "./plugins/";

            String fileName = getFileNameFromUrl(fileUrl);
            File outputFile = new File(destination, fileName);

            downloadFile(fileUrl, outputFile);
            updated = true;
            getLogger().warning("CleanStaffChat successfully updated, a restart is required.");

        } catch (IOException ignored) {
            getLogger().severe("Error while updating CleanStaffChat, please report this error on https://dsc.gg/futuredevelopment.");
        }
    }

    private String getFileNameFromUrl(String fileUrl) {
        int slashIndex = fileUrl.lastIndexOf('/');
        if (slashIndex != -1 && slashIndex < fileUrl.length() - 1) {
            return fileUrl.substring(slashIndex + 1);
        }
        throw new IllegalArgumentException("Invalid file URL");
    }

    private void downloadFile(String fileUrl, File outputFile) throws IOException {
        URL url = new URL(fileUrl);
        try (InputStream inputStream = url.openStream()) {
            Files.copy(inputStream, outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public boolean isPremiumVanish() {
        if (BungeeConfig.PREMIUMVANISH.get(Boolean.class)) {
            return getProxy().getPluginManager().getPlugin("PremiumVanish") != null;
        }
        return false;
    }

    public boolean isInBlockedStaffChatServer(ProxiedPlayer player) {
        return ChatChannel.STAFF.isBlocked(player);
    }

    public boolean isInBlockedAdminChatServer(ProxiedPlayer player) {
        return ChatChannel.ADMIN.isBlocked(player);
    }

    public boolean isInBlockedDonorChatServer(ProxiedPlayer player) {
        return ChatChannel.DONOR.isBlocked(player);
    }
}
