package dev.ftb.mods.ftblibrary.client.gui.input;


import net.minecraft.util.Util;

public class MouseButton {
    private static final MouseButton[] BUTTONS = Util.make(new MouseButton[16], array -> {
        for (var i = 0; i < array.length; i++) {
            array[i] = new MouseButton(i);
        }
    });
    public static final MouseButton LEFT = get(0);
    public static final MouseButton RIGHT = get(1);
    public static final MouseButton MIDDLE = get(2);
    public static final MouseButton BACK = get(3);
    public static final MouseButton NEXT = get(4);

    public final int id;

    private MouseButton(int b) {
        id = b;
    }

    public static MouseButton get(int i) {
        return i >= 0 && i < BUTTONS.length ? BUTTONS[i] : BUTTONS[BUTTONS.length - 1];
    }

    /**
     * Convert the raw SDL3 mouse button id used by Minecraft 26.3 mouse events
     * (1=left, 2=middle, 3=right, 4=X1, 5=X2) into the GLFW-style logical ids
     * this library uses internally (0=left, 1=right, 2=middle, 3=back, 4=next).
     * Without this translation every click is shifted by one button on 26.3.
     */
    public static MouseButton fromSDL(int button) {
        return switch (button) {
            case 1 -> LEFT;
            case 2 -> MIDDLE;
            case 3 -> RIGHT;
            case 4 -> BACK;
            case 5 -> NEXT;
            default -> get(button);
        };
    }

    public int hashCode() {
        return id;
    }

    public boolean isLeft() {
        return id == LEFT.id;
    }

    public boolean isRight() {
        return id == RIGHT.id;
    }

    public boolean isMiddle() {
        return id == MIDDLE.id;
    }

    public int getId() {
        return id;
    }
}
