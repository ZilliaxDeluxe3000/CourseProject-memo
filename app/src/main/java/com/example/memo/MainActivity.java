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

/**
 * 主界面
 * 功能：展示所有备忘录列表，提供搜索、分类筛选、添加、编辑、删除功能
 */
public class MainActivity extends AppCompatActivity {

    // UI 组件
    private ListView lvMemos;
    private EditText etSearch;
    private RadioGroup rgCategory;
    private TextView tvMemoCount;
    private FloatingActionButton fabAdd;
    private ImageButton btnSettings;
    private View emptyView;

    // 数据和适配器
    private MemoAdapter memoAdapter;
    private List<Memo> memoList;              // 数据库全量数据
    private List<Memo> filteredMemoList;      // 过滤后的数据（显示用）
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

        // Android 13+ 动态申请通知权限 + 发送测试通知激活系统识别
        activateNotificationPermission();
    }

    /** 初始化 UI 组件 */
    private void initViews() {
        lvMemos = findViewById(R.id.lv_memos);
        etSearch = findViewById(R.id.et_search);
        rgCategory = findViewById(R.id.rg_category);
        tvMemoCount = findViewById(R.id.tv_memo_count);
        fabAdd = findViewById(R.id.fab_add);
        btnSettings = findViewById(R.id.btn_settings);
        emptyView = findViewById(R.id.empty_view);
    }

    /** 初始化数据和适配器 */
    private void initData() {
        dbHelper = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("memo", MODE_PRIVATE);

        memoList = new ArrayList<>();
        filteredMemoList = new ArrayList<>();
        memoAdapter = new MemoAdapter(this, filteredMemoList);
        lvMemos.setAdapter(memoAdapter);
    }

    /** 设置所有事件监听器 */
    private void setupListeners() {
        // 悬浮按钮：跳转到添加页面
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddMemoActivity.class);
            startActivityForResult(intent, 100);
        });

        // 设置按钮：跳转到设置页面
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        // 搜索框：实时过滤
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

        // 分类筛选：点击切换显示不同分类的备忘录
        rgCategory.setOnCheckedChangeListener((group, checkedId) -> filterMemos());

        // 点击列表项：跳转到编辑页面
        lvMemos.setOnItemClickListener((parent, view, position, id) -> {
            Memo memo = filteredMemoList.get(position);
            Intent intent = new Intent(MainActivity.this, AddMemoActivity.class);
            intent.putExtra("memo_id", memo.getId());
            startActivityForResult(intent, 101);
        });

        // 适配器的编辑/删除回调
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

    /** 从数据库加载所有备忘录数据 */
    private void loadMemos() {
        memoList = dbHelper.getAllMemos();
        filterMemos();
        updateMemoCount();
    }

    /** 根据搜索关键词和分类筛选数据 */
    private void filterMemos() {
        filteredMemoList.clear();
        String searchText = etSearch.getText().toString().toLowerCase().trim();
        String selectedCategory = getSelectedCategory();

        for (Memo memo : memoList) {
            // 标题或内容包含搜索关键词
            boolean matchesSearch = searchText.isEmpty() ||
                    memo.getTitle().toLowerCase().contains(searchText) ||
                    memo.getContent().toLowerCase().contains(searchText);

            // 分类匹配（"全部"时不过滤）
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

    /** 获取当前选中的分类 */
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

    /** 更新空视图：数据为空时显示提示，否则显示列表 */
    private void updateEmptyView() {
        if (filteredMemoList.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            lvMemos.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            lvMemos.setVisibility(View.VISIBLE);
        }
    }

    /** 更新备忘录计数 */
    private void updateMemoCount() {
        String countText = "共" + filteredMemoList.size() + "条备忘录";
        tvMemoCount.setText(countText);
    }

    /** 显示删除确认对话框 */
    private void showDeleteConfirmDialog(Memo memo) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.confirm_delete))
                .setMessage(getString(R.string.delete_memo_message))
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> {
                    if (dbHelper.deleteMemo(memo.getId())) {
                        loadMemos();
                        Toast.makeText(this, getString(R.string.delete_success), Toast.LENGTH_SHORT).show();

                        // 同时取消该备忘录对应的闹钟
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
     * 激活通知权限
     * Android 13+ (API 33) 需要动态申请 POST_NOTIFICATIONS 权限
     * 权限通过后发送一条测试通知，让系统将本应用标记为"会发送通知的应用"
     */
    private void activateNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
                return;
            }
        }
        sendTestNotification();
    }

    /** 发送测试通知，让系统识别应用会发通知 */
    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                NotificationChannel channel = new NotificationChannel(
                        "test_channel",
                        "测试通道",
                        NotificationManager.IMPORTANCE_HIGH
                );
                NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (manager != null) {
                    manager.createNotificationChannel(channel);

                    NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "test_channel")
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle("通知权限已激活")
                            .setContentText("应用已具备发送提醒的能力")
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setAutoCancel(true);

                    manager.notify(999, builder.build());

                    // 1秒后自动取消
                    new Handler().postDelayed(() -> {
                        try {
                            manager.cancel(999);
                        } catch (Exception e) {
                            // ignore
                        }
                    }, 1000);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    /** 处理权限申请结果 */
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1001) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                sendTestNotification();
                Toast.makeText(this, "通知权限已开启", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "未授予通知权限，提醒功能可能无法使用", Toast.LENGTH_SHORT).show();
            }
        }
    }
}