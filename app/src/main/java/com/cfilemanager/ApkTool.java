package com.cfilemanager;

import android.content.Intent;
import java.io.File;

public class ApkTool {
    static void install(MainActivity a, String p) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(ShareTool.uri(a, new File(p)),
            "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        a.startActivity(i);
    }
}
