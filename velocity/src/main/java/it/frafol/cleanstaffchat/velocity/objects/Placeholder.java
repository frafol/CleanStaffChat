package it.frafol.cleanstaffchat.velocity.objects;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;


@Getter
public class Placeholder {
    private final String key;
    private final String value;
    /** True for player-written content, which must never be parsed as MiniMessage. */
    private final boolean userContent;

    public Placeholder(String key, String value) {
        this(key, value, false);
    }

    private Placeholder(String key, String value, boolean userContent) {
        this.key = "%" + key + "%";
        this.value = value;
        this.userContent = userContent;
    }

    /** A placeholder holding text written by a player (or a Discord user). */
    public static Placeholder user(String key, String value) {
        return new Placeholder(key, value, true);
    }

    public static String stripToDiscord(String input) {
        if (input == null || input.isEmpty()) return "";
        Component component;
        if (input.contains("<") && input.contains(">")) {
            try {
                component = MiniMessage.miniMessage().deserialize(input);
            } catch (Exception e) {
                component = LegacyComponentSerializer.legacyAmpersand().deserialize(input);
            }
        } else component = LegacyComponentSerializer.legacyAmpersand().deserialize(input);
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
