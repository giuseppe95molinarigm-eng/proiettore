package it.proiettore.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Schermata iniziale: sei app, impostazioni e nient'altro. Nessun servizio in background. */
public class HomeActivity extends Activity {

    /** Nome mostrato, colore del riquadro, nomi (minuscoli) con cui l'app puo' presentarsi. */
    private static final String[][] APPS = {
        {"Netflix", "#B20710", "netflix"},
        {"Disney+", "#0B3FA8", "disney+", "disney plus"},
        {"Prime Video", "#006FA6", "prime video", "amazon prime video"},
        {"HBO Max", "#5B2BBF", "hbo max", "max"},
        {"RaiPlay", "#1F4E79", "raiplay", "rai play"},
        {"MUBI", "#3A3F47", "mubi"},
    };

    private static final class App {
        final String label;
        final Intent intent;

        App(String label, Intent intent) {
            this.label = label;
            this.intent = intent;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0E1116"));
        root.setPadding(dp(48), dp(27), dp(48), dp(27));
        root.setClipToPadding(false);

        LinearLayout row = null;
        for (int i = 0; i < APPS.length; i++) {
            if (i % 3 == 0) {
                row = row();
                root.addView(row, new LinearLayout.LayoutParams(-1, dp(150)));
            }
            final String[] app = APPS[i];
            row.addView(tile(app[0], app[1], 26, new View.OnClickListener() {
                @Override public void onClick(View v) { openApp(app); }
            }), cell());
        }

        LinearLayout tools = row();
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(76));
        p.topMargin = dp(16);
        root.addView(tools, p);
        tools.addView(tile("Impostazioni", "#232933", 18, new View.OnClickListener() {
            @Override public void onClick(View v) { start(new Intent(Settings.ACTION_SETTINGS)); }
        }), cell());
        tools.addView(tile("Altre app", "#232933", 18, new View.OnClickListener() {
            @Override public void onClick(View v) { showAll(); }
        }), cell());

        setContentView(root);
        ((LinearLayout) root.getChildAt(0)).getChildAt(0).requestFocus();
    }

    /** Siamo la home: il tasto Indietro non deve chiuderla. */
    @Override
    public void onBackPressed() { }

    private void openApp(String[] app) {
        List<App> installed = installedApps();
        for (int n = 2; n < app.length; n++) {
            for (App a : installed) {
                if (a.label.trim().toLowerCase(Locale.ROOT).equals(app[n])) {
                    start(a.intent);
                    return;
                }
            }
        }
        Toast.makeText(this, app[0] + " non è installata: la cerco nel Play Store",
                Toast.LENGTH_LONG).show();
        start(new Intent(Intent.ACTION_VIEW,
                Uri.parse("market://search?c=apps&q=" + Uri.encode(app[0]))));
    }

    /** App avviabili, prima quelle con interfaccia TV, senza doppioni. */
    private List<App> installedApps() {
        PackageManager pm = getPackageManager();
        List<App> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        seen.add(getPackageName());
        String[] categories = {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER};
        for (String category : categories) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                if (!seen.add(r.activityInfo.packageName)) continue;
                Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(category)
                        .setClassName(r.activityInfo.packageName, r.activityInfo.name);
                result.add(new App(r.loadLabel(pm).toString(), launch));
            }
        }
        return result;
    }

    private void showAll() {
        final List<App> apps = installedApps();
        Collections.sort(apps, new Comparator<App>() {
            @Override public int compare(App a, App b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).label;
        new AlertDialog.Builder(this).setTitle("Altre app")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        start(apps.get(which).intent);
                    }
                }).show();
    }

    private void start(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "Impossibile aprire", Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setClipToPadding(false);
        row.setClipChildren(false);
        return row;
    }

    private LinearLayout.LayoutParams cell() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.setMargins(dp(8), dp(8), dp(8), dp(8));
        return p;
    }

    private View tile(String text, String color, int size, View.OnClickListener action) {
        final GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(color));
        bg.setCornerRadius(dp(10));
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(bg);
        t.setFocusable(true);
        t.setOnClickListener(action);
        t.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean focused) {
                bg.setStroke(focused ? dp(4) : 0, Color.WHITE);
            }
        });
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
