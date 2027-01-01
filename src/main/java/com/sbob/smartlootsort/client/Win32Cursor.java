package com.sbob.smartlootsort.client;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

/**
 * Direct Win32 fallback for showing the arrow cursor on Windows. GLFW only re-applies the
 * cursor image when WindowFromPoint reports the game window under the pointer, which can
 * silently fail in fullscreen (overlays, focus/fullscreen transitions). The Win32 cursor
 * is shared, so the fallback only acts while the game window is the foreground window.
 */
final class Win32Cursor {
    private static final int IDC_ARROW = 32512;
    private static final Pointer ARROW = loadArrow();

    private Win32Cursor() {
    }

    private interface User32Ex extends Library {
        User32Ex INSTANCE = Native.load("user32", User32Ex.class);

        Pointer LoadCursorW(Pointer hInstance, Pointer lpCursorName);

        Pointer SetCursor(Pointer hCursor);

        Pointer GetForegroundWindow();
    }

    private static Pointer loadArrow() {
        try {
            return User32Ex.INSTANCE.LoadCursorW(null, Pointer.createConstant(IDC_ARROW));
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void showArrow(long window) {
        Pointer arrow = ARROW;
        if (arrow == null || window == 0L) {
            return;
        }
        try {
            Pointer foreground = User32Ex.INSTANCE.GetForegroundWindow();
            if (foreground == null || Pointer.nativeValue(foreground) != window) {
                return;
            }
            User32Ex.INSTANCE.SetCursor(arrow);
        } catch (Throwable ignored) {
            // Never let cursor handling break the client.
        }
    }
}
