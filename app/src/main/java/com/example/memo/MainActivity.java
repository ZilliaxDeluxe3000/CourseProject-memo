package com.example.memo;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ListView lvMemos;
    private EditText etSearch;
    private RadioGroup rgCategory;
    private TextView tvMemoCount;
    private FloatingActionButton fabAdd;
    private ImageButton btnSettings;
    private View emptyView;

    private MemoAdapter memoAdapter;
    private List<Memo> memoList;
    private List<Memo> filteredMemoList;
    private DatabaseHelper dbHelper;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        initData();
        setupListeners();
        loadMemos();

        // 【核心修复】Android 13+ 动态申请通知权限 + 激活系统识别
        activateNotificationPermission();
    }

    private void initViews() {
        lvMemos = findViewById(R.id.lv_memos);
        etSearch = findViewById(R.id.et_search);
        rgCategory = findViewById(R.id.rg_category);
        tvMemoCount = findViewById(R.id.tv_memo_count);
        fabAdd = findViewById(R.id.fab_add);
        btnSettings = findViewById(R.id.btn_settings);
        emptyView = findViewById(R.id.empty_view);
    }

    private void initData() {
        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("memo", MODE_PRIVATE);

        memoList = new ArrayList<>();
        filteredMemoList = new ArrayList<>();
        memoAdapter = new MemoAdapter(this, filteredMemoList);
        lvMemos.setAdapter(memoAdapter);
    }

    private void setupListeners() {
        // 添加备忘录
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddMemoActivity.class);
            startActivityForResult(intent, 100);
        });

        // 设置页面
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        // 搜索功能
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterMemos();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // 分类筛选
        rgCategory.setOnCheckedChangeListener((group, checkedId) -> filterMemos());

        // 列表项点击
        lvMemos.setOnItemClickListener((parent, view, position, id) -> {
            Memo memo = filteredMemoList.get(position);
            Intent intent = new Intent(MainActivity.this, AddMemoActivity.class);
            intent.putExtra("memo_id", memo.getId());
            startActivityForResult(intent, 101);
        });

        // 设置适配器的删除和编辑监听器
        memoAdapter.setOnMemoActionListener(new MemoAdapter.OnMemoActionListener() {
            @Override
            public void onEdit(Memo memo) {
                Intent intent = new Intent(MainActivity.this, AddMemoActivity.class);
                intent.putExtra("memo_id", memo.getId());
                startActivityForResult(intent, 101);
            }

            @Override
            public void onDelete(Memo memo) {
                showDeleteConfirmDialog(memo);
            }
        });
    }

    private void loadMemos() {
        memoList = dbHelper.getAllMemos();
        filterMemos();
        updateMemoCount();
    }

    private void filterMemos() {
        filteredMemoList.clear();
        String searchText = etSearch.getText().toString().toLowerCase().trim();
        String selectedCategory = getSelectedCategory();

        for (Memo memo : memoList) {
            boolean matchesSearch = searchText.isEmpty() ||
                    memo.getTitle().toLowerCase().contains(searchText) ||
                    memo.getContent().toLowerCase().contains(searchText);

            boolean matchesCategory = selectedCategory.equals("全部") ||
                    memo.getCategory().equals(selectedCategory);

            if (matchesSearch && matchesCategory) {
                filteredMemoList.add(memo);
            }
        }

        memoAdapter.notifyDataSetChanged();
        updateEmptyView();
        updateMemoCount();
    }

    private String getSelectedCategory() {
        int checkedId = rgCategory.getCheckedRadioButtonId();

        if (checkedId == R.id.rb_work) {
            return getString(R.string.category_work);
        } else if (checkedId == R.id.rb_study) {
            return getString(R.string.category_study);
        } else if (checkedId == R.id.rb_other) {
            return getString(R.string.category_other);
        } else {
            return "全部";
        }
    }

    private void updateEmptyView() {
        if (filteredMemoList.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            lvMemos.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            lvMemos.setVisibility(View.VISIBLE);
        }
    }

    private void updateMemoCount() {
        String countText = "共" + filteredMemoList.size() + "条备忘录";
        tvMemoCount.setText(countText);
    }

    private void showDeleteConfirmDialog(Memo memo) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.confirm_delete))
                .setMessage(getString(R.string.delete_memo_message))
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                    if (dbHelper.deleteMemo(memo.getId())) {
                        loadMemos();
                        Toast.makeText(this, getString(R.string.delete_success), Toast.LENGTH_SHORT).show();

                        // 取消相关的闹钟提醒
                        AlarmManager alarmManager = new AlarmManager(this);
                        alarmManager.cancelAlarm(memo.getId());
                    }
                })
                .setNegativeButton(getString(R.string.no), null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && (requestCode == 100 || requestCode == 101)) {
            loadMemos();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMemos();
    }

    // ============================================================
    // 通知权限相关方法（Android 13+ 必须）
    // ============================================================

    /**
     * 激活通知权限：Android 13+ 动态申请 + 发送测试通知让系统识别
     */
    private void activateNotificationPermission() {
        // Android 13+ (API 33) 需要动态申请通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                // 申请通知权限（系统会弹窗让用户选择）
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
                return; // 等用户授权后再发测试通知
            }
        }

        // 已有权限（或 Android 13 以下），直接发送测试通知
        sendTestNotification();
    }

    /**
     * 发送一条测试通知，让系统识别你的应用会发通知
     * 这样设置里的"不会发送通知"就会变成"允许通知"
     */
    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                // 1. 创建通知通道
                NotificationChannel channel = new NotificationChannel(
                        "test_channel",
                        "测试通道",
                        NotificationManager.IMPORTANCE_HIGH
                );
                NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (manager != null) {
                    manager.createNotificationChannel(channel);

                    // 2. 构建测试通知
                    NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "test_channel")
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle("通知权限已激活")
                            .setContentText("应用已具备发送提醒的能力")
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setAutoCancel(true);

                    // 3. 发送（ID 用 999 特殊标记，不和闹钟冲突）
                    manager.notify(999, builder.build());

                    // 4. 1秒后自动取消，不影响界面观感
                    new Handler().postDelayed(() -> {
                        try {
                            manager.cancel(999);
                        } catch (Exception e) {
                            // 忽略取消时的异常
                        }
                    }, 1000);
                }
            } catch (Exception e) {
                // 如果 R.drawable.ic_notification 不存在，可以忽略
                e.printStackTrace();
            }
        }
    }

    /**
     * 处理权限申请结果
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 用户允许了，发送测试通知激活系统识别
                sendTestNotification();
                Toast.makeText(this, "通知权限已开启", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "未授予通知权限，提醒功能可能无法使用", Toast.LENGTH_SHORT).show();
            }
        }
    }
}