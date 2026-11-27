package dev.ftb.mods.ftblibrary.client.gui.input;

import dev.ftb.mods.ftblibrary.platform.client.PlatformClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

public record Key(KeyEvent event) {
    /**
     * Compare against a key <b>scancode</b>. In Minecraft 26.3 {@link KeyEvent#key()} carries the SDL scancode
     * (that is what {@code InputConstants.KEY_*} and {@code SDLScancode.SDL_SCANCODE_*} hold), while
     * {@link KeyEvent#keycode()} carries the SDL keycode ({@code SDLKeycode.SDLK_*}). Mixing the two up - as the
     * original 26.3 port did for Enter/Backspace - silently breaks the shortcut, so always pass a scancode here.
     */
    public boolean is(int scancode) {
        return event.key() == scancode;
    }

    public InputConstants.Key getInputMapping() {
        return InputConstants.getKey(event);
    }

    public boolean esc() {
        return event.isEscape();
    }

    public boolean escOrInventory() {
        // arch expect
        //noinspection ConstantValue
        return esc() || matches(Minecraft.getInstance().options.keyInventory);
    }

    public boolean enter() {
        return is(InputConstants.KEY_RETURN);
    }

    public boolean backspace() {
        return is(InputConstants.KEY_BACKSPACE);
    }

    public boolean cut() {
        return event.isCut();
    }

    public boolean paste() {
        return event.isPaste();
    }

    public boolean copy() {
        return event.isCopy();
    }

    public boolean selectAll() {
        return event.isSelectAll();
    }

    public boolean deselectAll() {
        return is(InputConstants.KEY_D) && event.hasControlDown() && !event.hasShiftDown() && !event.hasAltDown();
    }

    public KeyModifiers modifiers() {
        return new KeyModifiers(event.modifiers());
    }

    public boolean matches(KeyMapping keyMapping) {
        return PlatformClient.get().input().matches(keyMapping, event);
    }
}
