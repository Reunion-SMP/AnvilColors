package com.jeff_media.anvilcolors.utils;

import com.jeff_media.anvilcolors.data.Color;
import com.jeff_media.anvilcolors.data.ItalicsMode;
import com.jeff_media.anvilcolors.data.RenameResult;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.permissions.Permissible;
import org.bukkit.plugin.Plugin;

import java.util.regex.Pattern;

public class Formatter {
    private final Plugin plugin;

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY_SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private static final MiniMessage COLOR_ONLY_MINI_MESSAGE = MiniMessage.builder()
            .tags(TagResolver.builder()
                    .resolver(StandardTags.color())
                    // we have to allow <reset> to make ItalicsMode.REMOVE work
                    // there is no way to only allow <italic>
                    .resolver(StandardTags.reset())
                    .resolver(StandardTags.gradient())
                    .resolver(StandardTags.rainbow())
                    .build())
            .build();

    // Matches opening/closing/self-closing tags, including ones with arguments that
    // contain characters like '.', '/' or ' ' (e.g. <sprite:blocks:block/stone>)
    private static final Pattern TAG_PATTERN = Pattern.compile("<[/!?]?[a-zA-Z#][^<>]*>");

    public Formatter(Plugin plugin) {
        this.plugin = plugin;
    }

    public RenameResult colorize(Permissible permissible, String input, ItalicsMode italicsMode) {

        int colors = 0;
        if (italicsMode == ItalicsMode.REMOVE) {
            // since we can't add <!italic> if the player doesn't have the formatting
            // permission as COLOR_ONLY_MINI_MESSAGE doesn't allow decorations, we'll
            // instead just add a <reset> tag right before
            input = "<reset>" + input;
        }

        for (Color color : Color.list()) {
            if (hasPermission(permissible, color.getPermission())) {
                RenameResult result = color.transform(input, italicsMode == ItalicsMode.FORCE);
                input = result.getColoredName();
                colors += result.getReplacedColorsCount();
            }
        }

        return new RenameResult(input, colors);
    }

    private boolean hasPermission(Permissible permissible, String permission) {
        return !plugin.getConfig().getBoolean("require-permissions") || permissible == null
                || permissible.hasPermission(permission);
    }

    public static String colorize(String s) {
        // Convert legacy color codes to MiniMessage format
        Component component = LEGACY_SERIALIZER.deserialize(s);
        return MINI_MESSAGE.serialize(component);
    }

    /**
     * Converts a string containing MiniMessage tags into a Component. Unlike a
     * legacy string, a Component keeps object components such as {@code <head>}
     * and {@code <sprite>} intact.
     *
     * @param input           Text with MiniMessage tags (&amp; codes should already
     *                        have been converted by {@link #colorize})
     * @param allowFormatting Whether all tags are allowed, or only color tags
     * @param italicsMode     The configured italics mode
     * @return The parsed component
     */
    public static Component toComponent(String input, boolean allowFormatting, ItalicsMode italicsMode) {
        MiniMessage mm = allowFormatting ? MINI_MESSAGE : COLOR_ONLY_MINI_MESSAGE;
        Component component;
        try {
            component = mm.deserialize(input);
        } catch (Exception e) {
            // If there's an error parsing the MiniMessage tags, use the input as plain text
            component = Component.text(input);
        }
        if (italicsMode == ItalicsMode.REMOVE) {
            component = component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
        }
        return component;
    }

    /**
     * Checks if the input string contains valid MiniMessage tags
     *
     * @param input Text to check for MiniMessage tags
     * @return true if the text contains valid MiniMessage tags
     */
    public static boolean containsMiniMessageTags(String input) {
        return TAG_PATTERN.matcher(input).find();
    }
}