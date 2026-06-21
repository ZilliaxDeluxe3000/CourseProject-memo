package com.example.memo;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;

/**
 * 设置页面活动
 */
public class SettingsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private Switch switchNotification, switchAutoBackup;
    private LinearLayout layoutBackupRestore, layoutClearData, layoutAbout;
    private TextView tvStorageInfo, tvVersionInfo;

    private SharedPreferences sharedPreferences;
    private com.example.memo.DatabaseHelper dbHelper;
    private com.example.memo.BackupManager backupManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        initViews();
        initData();
        setupListeners();
        loadSettings();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        switchNotification = findViewById(R.id.switch_notification);
        switchAutoBackup = findViewById(R.id.switch_auto_backup);
        layoutBackupRestore = findViewById(R.id.layout_backup_restore);
        layoutClearData = findViewById(R.id.layout_clear_data);
        layoutAbout = findViewById(R.id.layout_about);
        tvStorageInfo = findViewById(R.id.tv_storage_info);
        tvVersionInfo = findViewById(R.id.tv_version_info);
    }

    private void initData() {
        sharedPreferences = getSharedPreferences("memo", MODE_PRIVATE);
        dbHelper = new com.example.memo.DatabaseHelper(this);
        backupManager = new com.example.memo.BackupManager(this);

        // 设置版本信息
        try {
            String versionName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            tvVersionInfo.setText("版本 " + versionName);
        } catch (Exception e) {
            tvVersionInfo.setText("版本 1.0.0");
        }

        updateStorageInfo();
    }

    private void setupListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());

        // 通知开关
        switchNotification.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSettingBoolean("notification_enabled", isChecked);
            if (isChecked) {
                Toast.makeText(this, "通知已开启", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "通知已关闭", Toast.LENGTH_SHORT).show();
            }
        });

        // 自动备份开关
        switchAutoBackup.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSettingBoolean("auto_backup_enabled", isChecked);
            if (isChecked) {
                backupManager.scheduleAutoBackup();
                Toast.makeText(this, "自动备份已开启", Toast.LENGTH_SHORT).show();
            } else {
                backupManager.cancelAutoBackup();
                Toast.makeText(this, "自动备份已关闭", Toast.LENGTH_SHORT).show();
            }
        });

        // 备份与恢复
        layoutBackupRestore.setOnClickListener(v -> showBackupRestoreDialog());

        // 清除数据
        layoutClearData.setOnClickListener(v -> showClearDataDialog());

        // 关于
        layoutAbout.setOnClickListener(v -> showAboutDialog());
    }

    private void loadSettings() {
        // 加载通知设置
        boolean notificationEnabled = sharedPreferences.getBoolean("notification_enabled", true);
        switchNotification.setChecked(notificationEnabled);

        // 加载自动备份设置
        boolean autoBackupEnabled = sharedPreferences.getBoolean("auto_backup_enabled", false);
        switchAutoBackup.setChecked(autoBackupEnabled);
    }

    private void saveSettingBoolean(String key, boolean value) {
        sharedPreferences.edit().putBoolean(key, value).apply();
    }

    private void updateStorageInfo() {
        // 计算数据库大小
        File dbFile = getDatabasePath("memo_database.db");
        long dbSize = dbFile.exists() ? dbFile.length() : 0;

        // 计算备份文件大小
        long backupSize = backupManager.getBackupSize();

        // 总存储使用量
        long totalSize = dbSize + backupSize;

        String storageText = String.format("数据库: %s | 备份: %s | 总计: %s",
                formatFileSize(dbSize),
                formatFileSize(backupSize),
                formatFileSize(totalSize));

        tvStorageInfo.setText(storageText);
    }

    private String formatFileSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        } else {
            return String.format("%.1f MB", size / (1024.0 * 1024.0));
        }
    }

    private void showBackupRestoreDialog() {
        String[] options = {"备份数据", "恢复数据", "查看备份历史"};

        new AlertDialog.Builder(this)
                .setTitle("备份与恢复")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            performBackup();
                            break;
                        case 1:
                            showRestoreDialog();
                            break;
                        case 2:
                            showBackupHistory();
                            break;
                    }
                })
                .show();
    }

    private void performBackup() {
        backupManager.createBackup(new com.example.memo.BackupManager.BackupCallback() {
            @Override
            public void onSuccess(String backupPath) {
                runOnUiThread(() -> {
                    Toast.makeText(SettingsActivity.this, "备份成功: " + backupPath, Toast.LENGTH_LONG).show();
                    updateStorageInfo();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(SettingsActivity.this, "备份失败: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showRestoreDialog() {
        String[] backupFiles = backupManager.getBackupFiles();

        if (backupFiles.length == 0) {
            Toast.makeText(this, "没有找到备份文件", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("选择要恢复的备份")
                .setItems(backupFiles, (dialog, which) -> {
                    String selectedBackup = backupFiles[which];
                    confirmRestore(selectedBackup);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void confirmRestore(String backupFile) {
        new AlertDialog.Builder(this)
                .setTitle("确认恢复")
                .setMessage("恢复备份将覆盖当前所有数据，此操作不可撤销。确定要继续吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    backupManager.restoreBackup(backupFile, new com.example.memo.BackupManager.BackupCallback() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                Toast.makeText(SettingsActivity.this, "恢复成功", Toast.LENGTH_SHORT).show();
                                updateStorageInfo();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(SettingsActivity.this, "恢复失败: " + error, Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showBackupHistory() {
        String[] backupFiles = backupManager.getBackupFiles();

        if (backupFiles.length == 0) {
            Toast.makeText(this, "没有备份历史", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder historyText = new StringBuilder();
        for (String file : backupFiles) {
            historyText.append(file).append("\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("备份历史")
                .setMessage(historyText.toString())
                .setPositiveButton("确定", null)
                .show();
    }

    private void showClearDataDialog() {
        new AlertDialog.Builder(this)
                .setTitle("清除数据")
                .setMessage("此操作将删除所有备忘录数据，且不可恢复。确定要继续吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    clearAllData();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void clearAllData() {
        // 清除数据库
        dbHelper.clearAllData();

        // 清除SharedPreferences中的部分数据（保留设置）
        SharedPreferences.Editor editor = sharedPreferences.edit();
        // 这里可以选择性地清除某些数据
        editor.apply();

        Toast.makeText(this, "数据已清除", Toast.LENGTH_SHORT).show();
        updateStorageInfo();
    }

    private void showAboutDialog() {
        String aboutText = "备忘录 v1.0\n\n" +
                "本应用核心功能包括：\n" +
                "• 支持工作、学习、其他三种分类\n" +
                "• 高、中、低三级优先级管理\n" +
                "• 定时提醒与本地通知\n" +
                "• 数据备份与恢复（JSON格式）\n" +
                "• 关键词搜索与分类筛选\n\n" +
                "开发者：纪小健\n" +
                "学号：202312447\n" +
                "感谢使用";

        new AlertDialog.Builder(this)
                .setTitle("关于应用")
                .setMessage(aboutText)
                .setPositiveButton("确定", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStorageInfo();
    }
}
