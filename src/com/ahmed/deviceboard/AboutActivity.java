package com.ahmed.deviceboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ScrollView;

import com.ahmed.deviceboard.draw.Snap;

/** «عن التطبيق»: the logo, this build, and how to reach him. Same shape in every app he ships. */
public class AboutActivity extends Activity implements AboutView.Listener {

    private AboutView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF08080A);
        sv.setFillViewport(true);
        view = new AboutView(this);
        view.setListener(this);
        sv.addView(view);
        setContentView(sv);

        Snap s = new Snap();
        s.installedVersion = Perms.versionName(this);
        s.logo = logo();
        view.setSnap(s);
    }

    /** the app's own launcher icon, drawn into a bitmap so the canvas can place it */
    private Bitmap logo() {
        try {
            Drawable d = getPackageManager().getApplicationIcon(getPackageName());
            int size = Math.round(96 * getResources().getDisplayMetrics().density);
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            d.setBounds(0, 0, size, size);
            d.draw(c);
            // an icon that drew nothing would leave an empty square: fall back to the drawn mark
            int[] probe = {size / 2, size / 4, size * 3 / 4};
            for (int i : probe) {
                if ((bmp.getPixel(i, size / 2) >>> 24) > 8) return bmp;
            }
            return null;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override public void onBack() { finish(); }

    @Override public void onPhone() {
        try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:01270180195"))); }
        catch (Throwable ignore) { }
    }

    @Override public void onMail() {
        try { startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:ebnalex@gmail.com"))); }
        catch (Throwable ignore) { }
    }

    @Override public void onRepo() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/tefaalexandria/my-pro-panel")));
        } catch (Throwable ignore) { }
    }
}
