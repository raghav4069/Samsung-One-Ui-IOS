package com.raghav.oneui95;

import android.view.View;

/** Implemented by MainActivity so home icons and drawer icons behave identically. */
interface AppHost {
    void launch(AppEntry e, View source);
    void showMenu(AppEntry e, View source);
}
