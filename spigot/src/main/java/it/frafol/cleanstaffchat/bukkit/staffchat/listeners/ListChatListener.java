package it.frafol.cleanstaffchat.bukkit.staffchat.listeners;

import com.google.common.collect.Lists;
import it.frafol.cleanstaffchat.bukkit.CleanStaffChat;
import it.frafol.cleanstaffchat.bukkit.enums.SpigotConfig;
import it.frafol.cleanstaffchat.bukkit.enums.SpigotDiscordConfig;
import it.frafol.cleanstaffchat.bukkit.enums.SpigotMessages;
import it.frafol.cleanstaffchat.bukkit.objects.DiscordBridge;
import it.frafol.cleanstaffchat.bukkit.objects.PlayerCache;
import me.TechsCode.UltraPermissions.UltraPermissions;
import me.TechsCode.UltraPermissions.UltraPermissionsAPI;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryMode;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Answers "/stafflist" in the configured Discord channel (LuckPerms and UltraPermissions). */
public class ListChatListener extends ListenerAdapter {

    public final CleanStaffChat PLUGIN;

    public ListChatListener(CleanStaffChat plugin) {
        this.PLUGIN = plugin;
    }

    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (!event.getMessage().getContentDisplay().equalsIgnoreCase("/stafflist")) return;
        if (!SpigotDiscordConfig.DISCORD_ENABLED.get(Boolean.class)) return;
        final String channelId = SpigotDiscordConfig.STAFFLIST_CHANNEL_ID.get(String.class);
        if (channelId == null || channelId.trim().isEmpty() || channelId.equalsIgnoreCase("none")) return;
        if (!event.getChannel().getId().equalsIgnoreCase(channelId.trim())) return;

        final List<UUID> list = onlineStaff();
        final StringBuilder sb = new StringBuilder();
        sb.append((SpigotMessages.DISCORDLIST_HEADER.color() + "\n").replace("%online%", String.valueOf(list.size())));
        if (list.isEmpty()) sb.append(SpigotMessages.DISCORDLIST_NONE.get(String.class)).append("\n");

        if (PLUGIN.getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            appendLuckPerms(sb, list);
        } else if (PLUGIN.getServer().getPluginManager().isPluginEnabled("UltraPermissions")) {
            appendUltraPermissions(sb, list);
        } else {
            return;
        }

        sb.append(SpigotMessages.DISCORDLIST_FOOTER.get(String.class).replace("%online%", String.valueOf(list.size())));
        send(event, sb.toString());
    }

    /** Online staff passing show/bypass/vanish filters, deduplicated. */
    private List<UUID> onlineStaff() {
        final List<UUID> list = Lists.newArrayList();
        for (Player players : PLUGIN.getServer().getOnlinePlayers()) {
            if (!players.hasPermission(SpigotConfig.STAFFLIST_SHOW_PERMISSION.get(String.class))) continue;
            if (SpigotConfig.STAFFLIST_BYPASS.get(Boolean.class)
                    && players.hasPermission(SpigotConfig.STAFFLIST_BYPASS_PERMISSION.get(String.class))) continue;
            if (PLUGIN.isVanished(players.getUniqueId())) continue;
            if (!list.contains(players.getUniqueId())) list.add(players.getUniqueId());
        }
        return list;
    }

    private void appendLuckPerms(StringBuilder sb, List<UUID> list) {
        final LuckPerms api = LuckPermsProvider.get();
        if (SpigotConfig.SORTING_LIST_ENABLE.get(Boolean.class)) {
            final List<UUID> sortedList = new ArrayList<>();
            for (String groups : SpigotConfig.SORTING_LIST.getStringList()) {
                for (UUID uuid : list) {
                    if (sortedList.contains(uuid)) continue;
                    final User user = api.getUserManager().getUser(uuid);
                    if (user == null) continue;
                    final Group group = api.getGroupManager().getGroup(groups);
                    if (user.getInheritedGroups(QueryOptions.builder(QueryMode.CONTEXTUAL).build()).contains(group)) {
                        sortedList.add(uuid);
                    }
                }
            }
            list.removeAll(sortedList);
            sortedList.addAll(list);
            list.clear();
            list.addAll(sortedList);
        } else if (SpigotConfig.SORTING.get(Boolean.class)) {
            list.sort((o1, o2) -> {
                final User user1 = api.getUserManager().getUser(o1);
                final User user2 = api.getUserManager().getUser(o2);
                final Group group1 = user1 == null ? null : api.getGroupManager().getGroup(user1.getPrimaryGroup());
                final Group group2 = user2 == null ? null : api.getGroupManager().getGroup(user2.getPrimaryGroup());
                if (group1 == null || group2 == null) return 0;
                if (group1.getWeight().isEmpty() || group2.getWeight().isEmpty()) return 0;
                // Major weight on top, as documented in config.yml.
                return Integer.compare(group2.getWeight().getAsInt(), group1.getWeight().getAsInt());
            });
        }

        for (UUID uuids : list) {
            final Player players = PLUGIN.getServer().getPlayer(uuids);
            if (players == null) continue;
            final User user = api.getUserManager().getUser(players.getUniqueId());
            if (user == null) continue;
            final Group group = api.getGroupManager().getGroup(user.getPrimaryGroup());
            final String isAFK = PlayerCache.getAfk().contains(uuids) ? SpigotMessages.DISCORDLIST_AFK.color() : "";
            final String userPrefix;
            if (group == null || group.getDisplayName() == null) {
                userPrefix = Objects.requireNonNullElse(user.getCachedData().getMetaData().getPrimaryGroup(), "");
            } else {
                userPrefix = group.getDisplayName();
            }
            sb.append(line(userPrefix, players.getName(), isAFK));
        }
    }

    private void appendUltraPermissions(StringBuilder sb, List<UUID> list) {
        final UltraPermissionsAPI api = UltraPermissions.getAPI();
        if (SpigotConfig.SORTING_LIST_ENABLE.get(Boolean.class)) {
            final List<UUID> sortedList = new ArrayList<>();
            for (String groups : SpigotConfig.SORTING_LIST.getStringList()) {
                final Optional<me.TechsCode.UltraPermissions.storage.objects.Group> group = api.getGroups().name(groups);
                if (group.isEmpty()) continue;
                for (UUID uuid : list) {
                    if (sortedList.contains(uuid)) continue;
                    if (api.getUsers().uuid(uuid).isEmpty()) continue;
                    if (api.getUsers().uuid(uuid).get().getActiveGroups().contains(group.get())) {
                        sortedList.add(uuid);
                    }
                }
            }
            list.removeAll(sortedList);
            sortedList.addAll(list);
            list.clear();
            list.addAll(sortedList);
        } else if (SpigotConfig.SORTING.get(Boolean.class)) {
            list.sort((o1, o2) -> {
                if (api.getUsers().uuid(o1).isEmpty() || api.getUsers().uuid(o2).isEmpty()) return 0;
                final me.TechsCode.UltraPermissions.storage.objects.Group group1 = bestGroup(api.getUsers().uuid(o1).get());
                final me.TechsCode.UltraPermissions.storage.objects.Group group2 = bestGroup(api.getUsers().uuid(o2).get());
                if (group1 == null || group2 == null) return 0;
                return Integer.compare(group1.getPriority(), group2.getPriority());
            });
        }

        for (UUID uuids : list) {
            final Player players = PLUGIN.getServer().getPlayer(uuids);
            if (players == null) continue;
            if (api.getUsers().uuid(players.getUniqueId()).isEmpty()) continue;
            final me.TechsCode.UltraPermissions.storage.objects.User user = api.getUsers().uuid(players.getUniqueId()).get();
            final me.TechsCode.UltraPermissions.storage.objects.Group group = bestGroup(user);
            final String isAFK = PlayerCache.getAfk().contains(uuids) ? SpigotMessages.DISCORDLIST_AFK.color() : "";
            final String userPrefix = group == null || group.getName() == null ? "" : group.getName();
            sb.append(line(userPrefix, players.getName(), isAFK));
        }
    }

    private static me.TechsCode.UltraPermissions.storage.objects.Group bestGroup(
            me.TechsCode.UltraPermissions.storage.objects.User user) {
        final List<me.TechsCode.UltraPermissions.storage.objects.Group> groups = user.getActiveGroups().bestToWorst();
        return groups.isEmpty() ? null : groups.get(0);
    }

    private String line(String userGroup, String playerName, String isAFK) {
        return (SpigotMessages.DISCORDLIST_FORMAT.get(String.class) + "\n")
                .replace("%usergroup%", PlayerCache.color(userGroup))
                .replace("%player%", playerName)
                .replace("%afk%", isAFK)
                .replace("%server%", "")
                .replace("§7(§d§7)", "")
                .replace("()", "");
    }

    private void send(MessageReceivedEvent event, String text) {
        if (SpigotDiscordConfig.USE_EMBED.get(Boolean.class)) {
            final EmbedBuilder embed = new EmbedBuilder();
            embed.setTitle(SpigotDiscordConfig.STAFFLIST_EMBED_TITLE.get(String.class), null);
            embed.setDescription(text);
            embed.setColor(DiscordBridge.parseColor(SpigotDiscordConfig.EMBEDS_STAFFCHATCOLOR.get(String.class)));
            embed.setFooter(SpigotDiscordConfig.EMBEDS_FOOTER.get(String.class), null);
            event.getChannel().sendMessageEmbeds(embed.build()).queue();
        } else {
            event.getMessage().reply(text).queue();
        }
    }
}
