package it.frafol.cleanstaffchat.bungee.staffchat.listeners;

import com.google.common.collect.Lists;
import de.myzelyam.api.vanish.BungeeVanishAPI;
import it.frafol.cleanstaffchat.bungee.CleanStaffChat;
import it.frafol.cleanstaffchat.bungee.enums.BungeeConfig;
import it.frafol.cleanstaffchat.bungee.enums.BungeeDiscordConfig;
import it.frafol.cleanstaffchat.bungee.enums.BungeeMessages;
import it.frafol.cleanstaffchat.bungee.objects.DiscordBridge;
import it.frafol.cleanstaffchat.bungee.objects.PlayerCache;
import me.TechsCode.UltraPermissions.UltraPermissionsAPI;
import me.TechsCode.UltraPermissions.bungee.UltraPermissionsBungee;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryMode;
import net.luckperms.api.query.QueryOptions;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Answers /stafflist on Discord. Works with LuckPerms or UltraPermissions. */
public class ListChatListener extends ListenerAdapter {

    public final CleanStaffChat PLUGIN;

    public ListChatListener(CleanStaffChat plugin) {
        this.PLUGIN = plugin;
    }

    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (!event.getMessage().getContentDisplay().equalsIgnoreCase("/stafflist")) return;
        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class)) return;
        if (!BungeeConfig.STAFFLIST_MODULE.get(Boolean.class)) return;

        final String channelId = BungeeDiscordConfig.STAFFLIST_CHANNEL_ID.get(String.class);
        if (channelId == null || channelId.isBlank() || channelId.equalsIgnoreCase("none")) return;
        if (!event.getChannel().getId().equalsIgnoreCase(channelId.trim())) return;

        // Online staff only, vanished excluded up front so no sorting branch can re-add them.
        List<UUID> list = Lists.newArrayList();
        for (ProxiedPlayer players : PLUGIN.getProxy().getPlayers()) {
            if (!players.hasPermission(BungeeConfig.STAFFLIST_SHOW_PERMISSION.get(String.class))) continue;
            if (BungeeConfig.STAFFLIST_BYPASS.get(Boolean.class)
                    && players.hasPermission(BungeeConfig.STAFFLIST_BYPASS_PERMISSION.get(String.class))) continue;
            if (PLUGIN.isPremiumVanish() && BungeeVanishAPI.getInvisiblePlayers().contains(players.getUniqueId())) continue;
            list.add(players.getUniqueId());
        }

        final StringBuilder sb = new StringBuilder();
        sb.append((BungeeMessages.DISCORDLIST_HEADER.color() + "\n")
                .replace("%online%", String.valueOf(list.size())));
        if (list.isEmpty()) {
            sb.append((BungeeMessages.DISCORDLIST_NONE.color() + "\n")
                    .replace("%prefix%", BungeeMessages.PREFIX.color()));
        }

        if (PLUGIN.getProxy().getPluginManager().getPlugin("LuckPerms") != null) {
            appendLuckPerms(sb, list);
        } else if (PLUGIN.getProxy().getPluginManager().getPlugin("UltraPermissions") != null) {
            appendUltraPermissions(sb, list);
        } else {
            return;
        }

        sb.append(BungeeMessages.DISCORDLIST_FOOTER.get(String.class)
                .replace("%online%", String.valueOf(list.size())));
        if (BungeeDiscordConfig.USE_EMBED.get(Boolean.class)) {
            EmbedBuilder embed = new EmbedBuilder();
            embed.setTitle(BungeeDiscordConfig.STAFFLIST_EMBED_TITLE.get(String.class), null);
            embed.setDescription(sb.toString());
            embed.setColor(DiscordBridge.parseColor(BungeeDiscordConfig.EMBEDS_STAFFCHATCOLOR.get(String.class)));
            embed.setFooter(BungeeDiscordConfig.EMBEDS_FOOTER.get(String.class), null);
            event.getChannel().sendMessageEmbeds(embed.build()).queue();
        } else event.getMessage().reply(sb.toString()).queue();
    }

    private void appendLuckPerms(StringBuilder sb, List<UUID> list) {
        final LuckPerms api = LuckPermsProvider.get();
        List<UUID> ordered = list;

        if (BungeeConfig.SORTING_LIST_ENABLE.get(Boolean.class)) {
            List<UUID> sortedList = new ArrayList<>();
            for (String groups : BungeeConfig.SORTING_LIST.getStringList()) {
                Group group = api.getGroupManager().getGroup(groups);
                if (group == null) continue;
                for (UUID uuid : list) {
                    if (sortedList.contains(uuid)) continue;
                    User user = api.getUserManager().getUser(uuid);
                    if (user == null) continue;
                    if (user.getInheritedGroups(QueryOptions.builder(QueryMode.CONTEXTUAL).build()).contains(group)) {
                        sortedList.add(uuid);
                    }
                }
            }
            List<UUID> rest = new ArrayList<>(list);
            rest.removeAll(sortedList);
            sortedList.addAll(rest);
            ordered = sortedList;
        } else if (BungeeConfig.SORTING.get(Boolean.class)) {
            ordered = new ArrayList<>(list);
            ordered.sort((o1, o2) -> {
                User user1 = api.getUserManager().getUser(o1);
                User user2 = api.getUserManager().getUser(o2);
                Group group1 = user1 == null ? null : api.getGroupManager().getGroup(user1.getPrimaryGroup());
                Group group2 = user2 == null ? null : api.getGroupManager().getGroup(user2.getPrimaryGroup());
                if (group1 == null || group2 == null) return 0;
                if (group1.getWeight().isEmpty() || group2.getWeight().isEmpty()) return 0;
                // Major weight at the top, as documented in config.yml.
                return Integer.compare(group2.getWeight().getAsInt(), group1.getWeight().getAsInt());
            });
        }

        for (UUID uuids : ordered) {
            ProxiedPlayer players = PLUGIN.getProxy().getPlayer(uuids);
            if (players == null || players.getServer() == null) continue;
            User user = api.getUserManager().getUser(uuids);
            if (user == null) continue;
            Group group = api.getGroupManager().getGroup(user.getPrimaryGroup());
            String isAFK = PlayerCache.getAfk().contains(uuids) ? BungeeMessages.DISCORDLIST_AFK.color() : "";
            String userGroup;
            if (group == null || group.getDisplayName() == null) {
                userGroup = Objects.requireNonNullElse(user.getCachedData().getMetaData().getPrimaryGroup(), "");
            } else {
                userGroup = group.getDisplayName();
            }
            sb.append((BungeeMessages.DISCORDLIST_FORMAT.get(String.class) + "\n")
                    .replace("%usergroup%", PlayerCache.translateHex(userGroup))
                    .replace("%player%", players.getName())
                    .replace("%afk%", isAFK)
                    .replace("%server%", players.getServer().getInfo().getName()));
        }
    }

    private void appendUltraPermissions(StringBuilder sb, List<UUID> list) {
        final UltraPermissionsAPI api = UltraPermissionsBungee.getAPI();
        List<UUID> ordered = list;

        if (BungeeConfig.SORTING_LIST_ENABLE.get(Boolean.class)) {
            List<UUID> sortedList = new ArrayList<>();
            for (String groups : BungeeConfig.SORTING_LIST.getStringList()) {
                Optional<me.TechsCode.UltraPermissions.storage.objects.Group> group = api.getGroups().name(groups);
                if (group.isEmpty()) continue;
                for (UUID uuid : list) {
                    if (sortedList.contains(uuid)) continue;
                    if (api.getUsers().uuid(uuid).isEmpty()) continue;
                    if (api.getUsers().uuid(uuid).get().getActiveGroups().contains(group.get())) {
                        sortedList.add(uuid);
                    }
                }
            }
            List<UUID> rest = new ArrayList<>(list);
            rest.removeAll(sortedList);
            sortedList.addAll(rest);
            ordered = sortedList;
        } else if (BungeeConfig.SORTING.get(Boolean.class)) {
            ordered = new ArrayList<>(list);
            ordered.sort((o1, o2) -> {
                me.TechsCode.UltraPermissions.storage.objects.Group group1 = bestGroup(api, o1);
                me.TechsCode.UltraPermissions.storage.objects.Group group2 = bestGroup(api, o2);
                if (group1 == null || group2 == null) return 0;
                return Integer.compare(group1.getPriority(), group2.getPriority());
            });
        }

        for (UUID uuids : ordered) {
            ProxiedPlayer players = PLUGIN.getProxy().getPlayer(uuids);
            if (players == null || players.getServer() == null) continue;
            if (api.getUsers().uuid(uuids).isEmpty()) continue;
            me.TechsCode.UltraPermissions.storage.objects.Group group = bestGroup(api, uuids);
            String isAFK = PlayerCache.getAfk().contains(uuids) ? BungeeMessages.DISCORDLIST_AFK.color() : "";
            String userGroup = group == null || group.getName() == null ? "" : group.getName();
            sb.append((BungeeMessages.DISCORDLIST_FORMAT.get(String.class) + "\n")
                    .replace("%usergroup%", PlayerCache.translateHex(userGroup))
                    .replace("%player%", players.getName())
                    .replace("%afk%", isAFK)
                    .replace("%server%", players.getServer().getInfo().getName()));
        }
    }

    private static me.TechsCode.UltraPermissions.storage.objects.Group bestGroup(UltraPermissionsAPI api, UUID uuid) {
        if (api.getUsers().uuid(uuid).isEmpty()) return null;
        final List<me.TechsCode.UltraPermissions.storage.objects.Group> groups =
                api.getUsers().uuid(uuid).get().getActiveGroups().bestToWorst();
        return groups.isEmpty() ? null : groups.get(0);
    }
}
