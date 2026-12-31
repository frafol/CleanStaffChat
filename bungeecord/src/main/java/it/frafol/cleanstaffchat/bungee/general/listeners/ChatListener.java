package it.frafol.cleanstaffchat.bungee.general.listeners;

import it.frafol.cleanstaffchat.bungee.CleanStaffChat;
import it.frafol.cleanstaffchat.bungee.channel.ChannelListener;
import it.frafol.cleanstaffchat.bungee.enums.BungeeConfig;
import it.frafol.cleanstaffchat.bungee.enums.BungeeMessages;
import it.frafol.cleanstaffchat.bungee.objects.PlayerCache;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

public class ChatListener implements Listener {

    public final CleanStaffChat PLUGIN;

    public ChatListener(CleanStaffChat plugin) {
        this.PLUGIN = plugin;
    }

    // HIGH: channel listeners (LOW) claim their messages first, so a staff/donor message
    // delivered while global chat is muted does not also produce the muted error.
    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(ChatEvent event) {
        if (event.isCancelled() || ChannelListener.isHandled(event)) return;
        if (!(event.getSender() instanceof ProxiedPlayer player)) return;
        if (player.getServer() == null) return;
        Server server = player.getServer();
        if (PlayerCache.getMutedservers().contains(server.getInfo().getName()) || PlayerCache.getMutedservers().contains("all")) {
            if (player.hasPermission(BungeeConfig.MUTECHAT_BYPASS_PERMISSION.get(String.class))) return;
            if (event.getMessage().startsWith("/")) return;
            player.sendMessage(TextComponent.fromLegacy(BungeeMessages.STAFFCHAT_MUTED_ERROR.color()
                    .replace("%prefix%", BungeeMessages.GLOBALPREFIX.color())));
            event.setCancelled(true);
        }
    }
}
