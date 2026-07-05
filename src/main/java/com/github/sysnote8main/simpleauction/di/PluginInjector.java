package com.github.sysnote8main.simpleauction.di;

import com.google.inject.Injector;
import org.jetbrains.annotations.NotNull;

/**
 * Injectorへの静的なアクセスポイント。
 *
 * 原則としてDI経由での注入を推奨するが、
 * GUIListener等のDIコンテナ外からInjectorにアクセスする必要がある場合に使用する。
 */
public final class PluginInjector {

    private static Injector injector;

    private PluginInjector() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Injectorを設定する (PluginModule構築時に一度だけ呼ばれる)。
     */
    public static void setInjector(@NotNull Injector injector) {
        PluginInjector.injector = injector;
    }

    /**
     * Injectorを取得する。
     *
     * @throws IllegalStateException setInjector() が未呼び出しの場合
     */
    public static @NotNull Injector getInjector() {
        if (injector == null) {
            throw new IllegalStateException("Injector has not been initialized");
        }
        return injector;
    }
}
