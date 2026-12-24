package com.cfilemanager;

import android.content.Intent;
import android.provider.Settings;

public class MirrorTool {

    static void open(MainActivity a) {
        try {
            a.startActivity(new Intent(
                "android.settings.CAST_SETTINGS"));
        } catch (Exception e) {
            try {
                a.startActivity(new Intent(
                    Settings.ACTION_WIRELESS_DISPLAY_SETTINGS));
            } catch (Exception e2) {
                a.toast("Cast இல்ல மேதாவி 😢");
            }
        }
    }
}
