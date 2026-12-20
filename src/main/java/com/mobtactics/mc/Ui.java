package com.mobtactics.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Client-side helpers that rely on reflection because a few method names moved between versions. */
final class Ui {
    private static final String PREFIX = "\u00a76[Mob Tactics] \u00a7r";

    private Ui() {}

    /** Prints a line in the local chat (safe to call from any thread). */
    static void msg(String text) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> print(mc, text));
    }

    private static void print(Minecraft mc, String text) {
        Component c = Component.literal(PREFIX + text);
        try {
            Object[] owners = {mc.player, chatOf(mc)};
            for (Object owner : owners) {
                if (owner == null) continue;
                for (java.lang.reflect.Method m : owner.getClass().getMethods()) {
                    int n = m.getParameterCount();
                    Class<?>[] t = m.getParameterTypes();
                    String name = m.getName();
                    if (n == 1 && t[0].isAssignableFrom(Component.class) && (name.equals("sendSystemMessage") || name.equals("addMessage"))) {
                        m.invoke(owner, c);
                        return;
                    }
                    if (n == 2 && name.equals("displayClientMessage") && t[0].isAssignableFrom(Component.class) && t[1] == boolean.class) {
                        m.invoke(owner, c, false);
                        return;
                    }
                }
            }
            MobTactics.LOG.info("[chat] {}", text);
        } catch (Throwable t) {
            MobTactics.LOG.warn("Could not print chat message: {}", t.toString());
        }
    }

    private static Object chatOf(Minecraft mc) {
        try {
            java.lang.reflect.Field f = Minecraft.class.getDeclaredField("gui");
            f.setAccessible(true);
            Object gui = f.get(mc);
            return gui == null ? null : gui.getClass().getMethod("getChat").invoke(gui);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Opens a screen. setScreen lives on Minecraft or on Gui depending on the version. */
    static void open(Minecraft mc, Screen screen) {
        try {
            if (invoke(mc, screen)) return;
            java.lang.reflect.Field f = Minecraft.class.getDeclaredField("gui");
            f.setAccessible(true);
            Object gui = f.get(mc);
            if (gui != null && invoke(gui, screen)) return;
            MobTactics.LOG.warn("Could not find setScreen");
        } catch (Throwable t) {
            MobTactics.LOG.warn("Could not open screen", t);
        }
    }

    private static boolean invoke(Object owner, Screen screen) throws ReflectiveOperationException {
        for (java.lang.reflect.Method m : owner.getClass().getMethods()) {
            if (!m.getName().equals("setScreen") || m.getParameterCount() != 1) continue;
            if (!m.getParameterTypes()[0].isAssignableFrom(screen.getClass())) continue;
            m.invoke(owner, screen);
            return true;
        }
        return false;
    }
}
