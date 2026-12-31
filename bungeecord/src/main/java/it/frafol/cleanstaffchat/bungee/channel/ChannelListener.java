package it.frafol.cleanstaffchat.bungee.channel;

import it.frafol.cleanstaffchat.bungee.CleanStaffChat;
import it.frafol.cleanstaffchat.bungee.enums.BungeeConfig;
import it.frafol.cleanstaffchat.bungee.enums.BungeeDiscordConfig;
import it.frafol.cleanstaffchat.bungee.enums.BungeeMessages;
import it.frafol.cleanstaffchat.bungee.objects.PlayerCache;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Chat listener for one {@link ChatChannel}: handles in-game chat (prefix symbol and talk mode)
 * and messages coming from the channel's Discord text channel.
 */
public class ChannelListener extends ListenerAdapter implements Listener {

    /**
     * Chat events already consumed by a channel. With the kick workaround the event is not
     * cancelled on the proxy, so this marker is what stops the other channel listeners (and
     * the global mutechat listener) from handling the same message a second time.
     */
    private static final Set<ChatEvent> HANDLED =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** IDs of the error replies this bot sent on Discord, so they are not treated as user text. */
    private static final Set<String> OWN_ERROR_MESSAGES = ConcurrentHashMap.newKeySet();

    private final CleanStaffChat plugin;
    private final ChatChannel channel;

    public ChannelListener(CleanStaffChat plugin, ChatChannel channel) {
        this.plugin = plugin;
        this.channel = channel;
    }

    public static boolean isHandled(ChatEvent event) {
        return HANDLED.contains(event);
    }

    // LOW so channels claim their messages before the global mutechat listener (HIGH) sees them.
    @EventHandler(priority = EventPriority.LOW)
    public void onChat(@NotNull ChatEvent event) {
        if (event.isCancelled() || HANDLED.contains(event)) return;
        if (!(event.getSender() instanceof ProxiedPlayer player)) return;
        final UUID uuid = player.getUniqueId();
        final String raw = event.getMessage();
        final String symbol = channel.settings.prefixSymbol.get(String.class);
        if (channel.settings.prefixModule.get(Boolean.class) && !symbol.isEmpty() && raw.startsWith(symbol)) {
            if (!channel.canUse(player)) return;
            HANDLED.add(event);
            cancelUnlessWorkaround(event);
            final String content = raw.substring(symbol.length());
            if (content.isBlank()) return;
            if (rejectIfBlocked(event, player)) return;
            ChannelMessenger.deliver(plugin, channel, player, content);
            return;
        }

        if (!channel.isTalking(uuid)) return;
        if (raw.startsWith("/")) return;
        // A prefix symbol of another channel wins over talk mode: that listener delivers it.
        if (matchesOtherChannelSymbol(player, raw)) return;
        if (!channel.settings.talkModule.get(Boolean.class)) {
            channel.reply(player, BungeeMessages.MODULE_DISABLED);
            return;
        }

        if (!channel.canUse(player)) {
            channel.setTalking(uuid, false);
            PlayerCache.sendChannelMessage(player, false);
            return;
        }

        HANDLED.add(event);
        cancelUnlessWorkaround(event);
        if (raw.isBlank()) return;
        if (rejectIfBlocked(event, player)) return;
        if (channel.isMuted()) {
            channel.reply(player, channel.texts.mutedError);
            return;
        }

        if (channel.hasCooldown() && PlayerCache.getCooldown().contains(uuid)) {
            channel.reply(player, BungeeMessages.DONORCHAT_COOLDOWN_MESSAGE);
            return;
        }

        ChannelMessenger.deliver(plugin, channel, player, raw);
    }

    private boolean matchesOtherChannelSymbol(ProxiedPlayer player, String raw) {
        for (ChatChannel other : ChatChannel.values()) {
            if (other == channel) continue;
            final String symbol = other.settings.prefixSymbol.get(String.class);
            if (other.settings.prefixModule.get(Boolean.class) && !symbol.isEmpty()
                    && raw.startsWith(symbol) && other.canUse(player)) {
                return true;
            }
        }
        return false;
    }

    /** Handles a player standing on a server where the channel is disabled. */
    private boolean rejectIfBlocked(ChatEvent event, ProxiedPlayer player) {
        if (!channel.isBlocked(player)) return false;
        event.setCancelled(true);
        PlayerCache.sendChannelMessage(player, false);
        channel.reply(player, channel.texts.mutedError);
        return true;
    }

    /** With the kick workaround the proxy must not cancel the message: the backend server does. */
    private void cancelUnlessWorkaround(ChatEvent event) {
        if (!BungeeConfig.WORKAROUND_KICK.get(Boolean.class)) event.setCancelled(true);
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        if (CleanStaffChat.getInstance() == null) return;
        if (!BungeeDiscordConfig.DISCORD_ENABLED.get(Boolean.class)) return;
        if (!channel.settings.discordModule.get(Boolean.class)) return;
        final String configuredId = channel.discord.channelId.get(String.class);
        if (configuredId == null || configuredId.isBlank()) return;
        if (!event.getChannel().getId().equalsIgnoreCase(configuredId.trim())) return;
        final Message message = event.getMessage();
        if (OWN_ERROR_MESSAGES.remove(message.getId())) return;
        if (event.getAuthor().getId().equals(event.getJDA().getSelfUser().getId())) return;
        final String content = message.getContentDisplay();
        if (content.isBlank()) return;

        if (event.getAuthor().isBot() && !BungeeDiscordConfig.FORWARD_BOT.get(Boolean.class)) return;
        if (channel.isMuted()) {
            rejectWith(message, BungeeMessages.STAFFCHAT_MUTED_ERROR_DISCORD);
            return;
        }

        final String authorId = event.getAuthor().getId();
        final boolean discordCooldown = channel.hasCooldown() && !BungeeConfig.COOLDOWN_BYPASS_DISCORD.get(Boolean.class);
        if (discordCooldown && PlayerCache.getCooldown_discord().contains(authorId)) {
            rejectWith(message, BungeeMessages.DONORCHAT_COOLDOWN_ERROR_DISCORD);
            return;
        }

        final Member member = event.getMember();
        final String username = member != null && member.getNickname() != null
                ? member.getNickname() : event.getAuthor().getName();
        final String line = channel.texts.fromDiscordFormat.color()
                .replace("%prefix%", channel.prefix())
                .replace("%user%", event.getAuthor().getName())
                .replace("%username%", username)
                .replace("%message%", content)
                .replace("&", "§");

        if (ChannelMessenger.isRedisEnabled()) ChannelMessenger.publish(channel.redisMessageChannel, line);
        else ChannelMessenger.broadcastLocal(channel, line);
        if (discordCooldown) {
            PlayerCache.getCooldown_discord().add(authorId);
            ProxyServer.getInstance().getScheduler().schedule(plugin,
                    () -> PlayerCache.getCooldown_discord().remove(authorId),
                    BungeeConfig.DONOR_TIMER.get(Integer.class), TimeUnit.SECONDS);
        }
    }

    private void rejectWith(Message message, BungeeMessages error) {
        message.reply(error.get(String.class)).queue(sent -> {
            OWN_ERROR_MESSAGES.add(sent.getId());
            ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
                OWN_ERROR_MESSAGES.remove(sent.getId());
                sent.delete().queue();
            }, 5, TimeUnit.SECONDS);
        });
        deleteLater(message);
    }

    private void deleteLater(Message message) {
        ProxyServer.getInstance().getScheduler().schedule(plugin, () -> message.delete().queue(), 5, TimeUnit.SECONDS);
    }
}
