package com.mg4.baslangic.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.mg4.baslangic.R;
import com.mg4.baslangic.model.AppInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppPickerAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final List<AppInfo> all = new ArrayList<>();
    private final List<AppInfo> filtered = new ArrayList<>();

    public AppPickerAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<AppInfo> apps) {
        all.clear();
        if (apps != null) {
            all.addAll(apps);
        }
        filter("");
    }

    public void filter(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(new Locale("tr", "TR"));
        filtered.clear();
        if (needle.isEmpty()) {
            filtered.addAll(all);
        } else {
            for (AppInfo app : all) {
                if (app.label.toLowerCase(new Locale("tr", "TR")).contains(needle)
                        || app.packageName.toLowerCase(Locale.ROOT).contains(needle)) {
                    filtered.add(app);
                }
            }
        }
        notifyDataSetChanged();
    }

    public AppInfo getApp(int position) {
        return filtered.get(position);
    }

    @Override
    public int getCount() {
        return filtered.size();
    }

    @Override
    public Object getItem(int position) {
        return filtered.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_app_picker, parent, false);
        }
        AppInfo app = filtered.get(position);
        ImageView icon = view.findViewById(R.id.icon);
        TextView label = view.findViewById(R.id.label);
        TextView pkg = view.findViewById(R.id.pkg);

        if (app.icon != null) {
            icon.setImageDrawable(app.icon);
        } else {
            icon.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        label.setText(app.label);
        pkg.setText(app.packageName);
        return view;
    }
}
