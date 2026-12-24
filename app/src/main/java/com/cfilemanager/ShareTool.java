package com.cfilemanager;

import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;

public class ShareTool {
    static Uri uri(MainActivity a, File f) {
        return FileProvider.getUriForFile(a,
            a.getPackageName() + ".provider", f);
    }

    static void share(MainActivity a, File f) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_STREAM, uri(a, f));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "Share"));
        } catch (Exception e) {
            a.toast("Share ஆகல: " + e.getMessage());
        }
    }
}
