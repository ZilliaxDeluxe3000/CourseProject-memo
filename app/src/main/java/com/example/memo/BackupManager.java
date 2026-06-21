package com.example.memo;

import android.content.Context;
import android.os.AsyncTask;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 备份管理器
 */
public class BackupManager {

    private Context context;
    private DatabaseHelper dbHelper;
    private SimpleDateFormat dateFormat;

    public BackupManager(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
        this.dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
    }

    public interface BackupCallback {
        void onSuccess(String message);
        void onError(String error);
    }

    /**
     * 创建备份
     */
    public void createBackup(BackupCallback callback) {
        new BackupTask(callback, true).execute();
    }

    /**
     * 恢复备份
     */
    public void restoreBackup(String backupFileName, BackupCallback callback) {
        new BackupTask(callback, false).execute(backupFileName);
    }

    /**
     * 获取备份文件列表
     */
    public String[] getBackupFiles() {
        File backupDir = getBackupDirectory();
        if (!backupDir.exists()) {
            return new String[0];
        }

        File[] files = backupDir.listFiles((dir, name) -> name.endsWith(".json"));
        if (files == null) {
            return new String[0];
        }

        String[] fileNames = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            fileNames[i] = files[i].getName();
        }

        return fileNames;
    }

    /**
     * 获取备份文件总大小
     */
    public long getBackupSize() {
        File backupDir = getBackupDirectory();
        if (!backupDir.exists()) {
            return 0;
        }

        File[] files = backupDir.listFiles();
        if (files == null) {
            return 0;
        }

        long totalSize = 0;
        for (File file : files) {
            totalSize += file.length();
        }

        return totalSize;
    }

    /**
     * 安排自动备份
     */
    public void scheduleAutoBackup() {
        // 这里可以使用WorkManager或AlarmManager来安排定期备份
        // 为简化示例，这里只是一个占位方法
    }

    /**
     * 取消自动备份
     */
    public void cancelAutoBackup() {
        // 取消定期备份任务
    }

    private File getBackupDirectory() {
        File backupDir = new File(context.getExternalFilesDir(null), "backups");
        if (!backupDir.exists()) {
            backupDir.mkdirs();
        }
        return backupDir;
    }

    private class BackupTask extends AsyncTask<String, Void, String> {
        private BackupCallback callback;
        private boolean isBackup;
        private String errorMessage;

        public BackupTask(BackupCallback callback, boolean isBackup) {
            this.callback = callback;
            this.isBackup = isBackup;
        }

        @Override
        protected String doInBackground(String... params) {
            try {
                if (isBackup) {
                    return performBackup();
                } else {
                    performRestore(params[0]);
                    return "恢复成功";
                }
            } catch (Exception e) {
                errorMessage = e.getMessage();
                return null;
            }
        }

        @Override
        protected void onPostExecute(String result) {
            if (result != null) {
                callback.onSuccess(result);
            } else {
                callback.onError(errorMessage != null ? errorMessage : "操作失败");
            }
        }

        private String performBackup() throws JSONException, IOException {
            // 获取所有备忘录数据
            List<Memo> memos = dbHelper.getAllMemos();

            // 创建JSON对象
            JSONObject backupData = new JSONObject();
            backupData.put("version", "1.0");
            backupData.put("timestamp", System.currentTimeMillis());
            backupData.put("count", memos.size());

            // 添加备忘录数据
            JSONArray memosArray = new JSONArray();
            for (Memo memo : memos) {
                JSONObject memoJson = new JSONObject();
                memoJson.put("id", memo.getId());
                memoJson.put("title", memo.getTitle());
                memoJson.put("content", memo.getContent());
                memoJson.put("category", memo.getCategory());
                memoJson.put("priority", memo.getPriority());
                memoJson.put("importanceRating", memo.getImportanceRating());
                memoJson.put("reminderTime", memo.getReminderTime());
                memoJson.put("createTime", memo.getCreateTime());
                memoJson.put("updateTime", memo.getUpdateTime());
                memosArray.put(memoJson);
            }
            backupData.put("memos", memosArray);

            // 保存到文件
            String fileName = "backup_" + dateFormat.format(new Date()) + ".json";
            File backupFile = new File(getBackupDirectory(), fileName);

            FileOutputStream fos = new FileOutputStream(backupFile);
            fos.write(backupData.toString(2).getBytes());
            fos.close();

            return backupFile.getAbsolutePath();
        }

        private void performRestore(String backupFileName) throws JSONException, IOException {
            File backupFile = new File(getBackupDirectory(), backupFileName);
            if (!backupFile.exists()) {
                throw new IOException("备份文件不存在");
            }

            // 读取备份文件
            FileInputStream fis = new FileInputStream(backupFile);
            byte[] data = new byte[(int) backupFile.length()];
            fis.read(data);
            fis.close();

            String jsonString = new String(data);
            JSONObject backupData = new JSONObject(jsonString);

            // 清除现有数据
            dbHelper.clearAllData();

            // 恢复备忘录数据
            JSONArray memosArray = backupData.getJSONArray("memos");
            for (int i = 0; i < memosArray.length(); i++) {
                JSONObject memoJson = memosArray.getJSONObject(i);

                Memo memo = new Memo();
                memo.setTitle(memoJson.getString("title"));
                memo.setContent(memoJson.getString("content"));
                memo.setCategory(memoJson.getString("category"));
                memo.setPriority(memoJson.getString("priority"));
                memo.setImportanceRating((float) memoJson.getDouble("importanceRating"));
                memo.setReminderTime(memoJson.getLong("reminderTime"));
                memo.setCreateTime(memoJson.getLong("createTime"));
                memo.setUpdateTime(memoJson.getLong("updateTime"));

                dbHelper.insertMemo(memo);
            }
        }
    }
}
