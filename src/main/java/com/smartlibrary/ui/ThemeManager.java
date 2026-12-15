package com.smartlibrary.ui;

import javafx.scene.Scene;
import javafx.scene.control.Dialog;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Uygulama ve diyalog pencereleri için Açık / Koyu (Editorial Light / Dark) tema yöneticisi.
 */
public final class ThemeManager {

    private static final String LIGHT_CSS = "/css/styles.css";
    private static final String DARK_CSS = "/css/dark.css";

    private static boolean darkMode = false;
    private static final List<WeakReference<Scene>> SCENES = new ArrayList<>();
    private static final List<Consumer<Boolean>> LISTENERS = new ArrayList<>();

    private ThemeManager() {
    }

    public static synchronized boolean isDarkMode() {
        return darkMode;
    }

    public static synchronized void setDarkMode(boolean dark) {
        if (darkMode == dark) {
            return;
        }
        darkMode = dark;
        refreshScenes();
        notifyListeners();
    }

    public static synchronized void toggleTheme() {
        setDarkMode(!darkMode);
    }

    public static synchronized void applyToScene(Scene scene) {
        if (scene == null) {
            return;
        }
        boolean alreadyTracked = false;
        Iterator<WeakReference<Scene>> it = SCENES.iterator();
        while (it.hasNext()) {
            Scene tracked = it.next().get();
            if (tracked == null) {
                it.remove();
            } else if (tracked == scene) {
                alreadyTracked = true;
            }
        }
        if (!alreadyTracked) {
            SCENES.add(new WeakReference<>(scene));
        }
        applyStylesheets(scene.getStylesheets());
    }

    public static synchronized void applyToDialog(Dialog<?> dialog) {
        if (dialog != null && dialog.getDialogPane() != null) {
            applyStylesheets(dialog.getDialogPane().getStylesheets());
        }
    }

    public static synchronized void addListener(Consumer<Boolean> listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static synchronized void removeListener(Consumer<Boolean> listener) {
        LISTENERS.remove(listener);
    }

    private static void refreshScenes() {
        Iterator<WeakReference<Scene>> it = SCENES.iterator();
        while (it.hasNext()) {
            Scene scene = it.next().get();
            if (scene == null) {
                it.remove();
            } else {
                applyStylesheets(scene.getStylesheets());
            }
        }
    }

    private static void notifyListeners() {
        for (Consumer<Boolean> listener : List.copyOf(LISTENERS)) {
            listener.accept(darkMode);
        }
    }

    private static void applyStylesheets(List<String> stylesheets) {
        String lightUrl = resolveUrl(LIGHT_CSS);
        String darkUrl = resolveUrl(DARK_CSS);
        if (lightUrl != null && !stylesheets.contains(lightUrl)) {
            stylesheets.add(lightUrl);
        }
        if (darkUrl != null) {
            if (darkMode && !stylesheets.contains(darkUrl)) {
                stylesheets.add(darkUrl);
            } else if (!darkMode) {
                stylesheets.remove(darkUrl);
            }
        }
    }

    private static String resolveUrl(String resourcePath) {
        URL url = ThemeManager.class.getResource(resourcePath);
        return url != null ? url.toExternalForm() : null;
    }
}
