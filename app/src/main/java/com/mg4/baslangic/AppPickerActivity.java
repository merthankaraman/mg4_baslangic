package com.mg4.baslangic;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import com.mg4.baslangic.model.AppInfo;
import com.mg4.baslangic.model.AppRepository;
import com.mg4.baslangic.ui.AppPickerAdapter;

import java.util.List;

/** Belirli bir uygulamayı seçmek için tam ekran liste. */
public class AppPickerActivity extends Activity {

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_PACKAGE = "package";
    public static final String EXTRA_LABEL = "label";

    private AppPickerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_picker);

        TextView titleView = findViewById(R.id.pickerTitle);
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title != null && !title.isEmpty()) {
            titleView.setText(title);
        }

        findViewById(R.id.btnCancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        ListView list = findViewById(R.id.list);
        EditText search = findViewById(R.id.search);
        adapter = new AppPickerAdapter(this);
        list.setAdapter(adapter);

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppInfo app = adapter.getApp(position);
                Intent result = new Intent();
                result.putExtra(EXTRA_PACKAGE, app.packageName);
                result.putExtra(EXTRA_LABEL, app.label);
                setResult(RESULT_OK, result);
                finish();
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> apps = AppRepository.load(AppPickerActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        adapter.setItems(apps);
                    }
                });
            }
        }, "mg4-picker").start();
    }
}
