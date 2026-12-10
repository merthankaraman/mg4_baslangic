package com.mg4.baslangic.model;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Cihazdaki başlatılabilir uygulamaları toplar. */
public final class AppRepository {

    private AppRepository() {
    }

    public static List<AppInfo> load(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(intent, 0);
        } catch (Exception e) {
            resolved = Collections.emptyList();
        }

        List<AppInfo> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null) {
                continue;
            }
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || pkg.equals(context.getPackageName())) {
                continue;
            }
            String activity = ri.activityInfo.name;
            String key = pkg + "/" + activity;
            if (!seen.add(key)) {
                continue;
            }

            CharSequence labelCs;
            try {
                labelCs = ri.loadLabel(pm);
            } catch (Exception e) {
                labelCs = ri.activityInfo.name;
            }
            String label = labelCs == null ? pkg : labelCs.toString().trim();
            if (label.isEmpty()) {
                label = pkg;
            }

            android.graphics.drawable.Drawable icon;
            try {
                icon = ri.loadIcon(pm);
            } catch (Exception e) {
                icon = null;
            }
            apps.add(new AppInfo(pkg, activity, label, icon));
        }

        final Collator collator = Collator.getInstance(Locale.getDefault());
        Collections.sort(apps, new Comparator<AppInfo>() {
            @Override
            public int compare(AppInfo a, AppInfo b) {
                int byLabel = collator.compare(a.label, b.label);
                if (byLabel != 0) {
                    return byLabel;
                }
                return a.packageName.compareTo(b.packageName);
            }
        });
        return apps;
    }
}
