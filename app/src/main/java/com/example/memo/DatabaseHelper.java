package com.example.memo;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库帮助类
 * 功能：管理 SQLite 数据库的创建、升级以及 CRUD 操作
 * 表名：memos，存储所有备忘录数据
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "memo_database.db";
    private static final int DATABASE_VERSION = 1;

    // 表名和字段常量
    private static final String TABLE_MEMOS = "memos";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_CONTENT = "content";
    private static final String COLUMN_CATEGORY = "category";
    private static final String COLUMN_PRIORITY = "priority";
    private static final String COLUMN_IMPORTANCE_RATING = "importance_rating";
    private static final String COLUMN_REMINDER_TIME = "reminder_time";
    private static final String COLUMN_CREATE_TIME = "create_time";
    private static final String COLUMN_UPDATE_TIME = "update_time";

    /** 建表 SQL 语句 */
    private static final String CREATE_MEMOS_TABLE =
            "CREATE TABLE " + TABLE_MEMOS + " (" +
                    COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_TITLE + " TEXT NOT NULL, " +
                    COLUMN_CONTENT + " TEXT NOT NULL, " +
                    COLUMN_CATEGORY + " TEXT NOT NULL, " +
                    COLUMN_PRIORITY + " TEXT NOT NULL, " +
                    COLUMN_IMPORTANCE_RATING + " REAL DEFAULT 3.0, " +
                    COLUMN_REMINDER_TIME + " INTEGER DEFAULT 0, " +
                    COLUMN_CREATE_TIME + " INTEGER NOT NULL, " +
                    COLUMN_UPDATE_TIME + " INTEGER NOT NULL" +
                    ")";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /** 首次创建数据库时调用：执行建表语句 */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_MEMOS_TABLE);
    }

    /** 数据库升级时调用：删除旧表并重建 */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MEMOS);
        onCreate(db);
    }

    /**
     * 插入一条新的备忘录
     * @param memo 备忘录对象
     * @return 新记录的自增主键 ID，失败返回 -1
     */
    public long insertMemo(Memo memo) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_TITLE, memo.getTitle());
        values.put(COLUMN_CONTENT, memo.getContent());
        values.put(COLUMN_CATEGORY, memo.getCategory());
        values.put(COLUMN_PRIORITY, memo.getPriority());
        values.put(COLUMN_IMPORTANCE_RATING, memo.getImportanceRating());
        values.put(COLUMN_REMINDER_TIME, memo.getReminderTime());
        values.put(COLUMN_CREATE_TIME, memo.getCreateTime());
        values.put(COLUMN_UPDATE_TIME, memo.getUpdateTime());

        long id = db.insert(TABLE_MEMOS, null, values);
        db.close();
        return id;
    }

    /**
     * 更新一条已有的备忘录
     * @param memo 包含最新数据的备忘录对象（需包含 ID）
     * @return true 更新成功，false 更新失败
     */
    public boolean updateMemo(Memo memo) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_TITLE, memo.getTitle());
        values.put(COLUMN_CONTENT, memo.getContent());
        values.put(COLUMN_CATEGORY, memo.getCategory());
        values.put(COLUMN_PRIORITY, memo.getPriority());
        values.put(COLUMN_IMPORTANCE_RATING, memo.getImportanceRating());
        values.put(COLUMN_REMINDER_TIME, memo.getReminderTime());
        values.put(COLUMN_UPDATE_TIME, System.currentTimeMillis());

        int rowsAffected = db.update(TABLE_MEMOS, values,
                COLUMN_ID + " = ?", new String[]{String.valueOf(memo.getId())});
        db.close();
        return rowsAffected > 0;
    }

    /**
     * 根据 ID 删除一条备忘录
     * @param id 备忘录 ID
     * @return true 删除成功，false 删除失败
     */
    public boolean deleteMemo(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsAffected = db.delete(TABLE_MEMOS,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rowsAffected > 0;
    }

    /**
     * 获取所有备忘录（按更新时间降序排列）
     * @return 备忘录列表
     */
    public List<Memo> getAllMemos() {
        List<Memo> memoList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(TABLE_MEMOS, null, null, null, null, null,
                COLUMN_UPDATE_TIME + " DESC");

        if (cursor.moveToFirst()) {
            do {
                Memo memo = cursorToMemo(cursor);
                memoList.add(memo);
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return memoList;
    }

    /**
     * 根据 ID 查询单条备忘录
     * @param id 备忘录 ID
     * @return 备忘录对象，不存在则返回 null
     */
    public Memo getMemoById(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_MEMOS, null,
                COLUMN_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);

        Memo memo = null;
        if (cursor.moveToFirst()) {
            memo = cursorToMemo(cursor);
        }

        cursor.close();
        db.close();
        return memo;
    }

    /**
     * 从 Cursor 中读取数据，转换为 Memo 对象
     */
    private Memo cursorToMemo(Cursor cursor) {
        Memo memo = new Memo();
        memo.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
        memo.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE)));
        memo.setContent(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CONTENT)));
        memo.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)));
        memo.setPriority(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PRIORITY)));
        memo.setImportanceRating(cursor.getFloat(cursor.getColumnIndexOrThrow(COLUMN_IMPORTANCE_RATING)));
        memo.setReminderTime(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_REMINDER_TIME)));
        memo.setCreateTime(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_CREATE_TIME)));
        memo.setUpdateTime(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATE_TIME)));
        return memo;
    }

    /**
     * 清除所有数据（用于"清除数据"功能）
     */
    public void clearAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_MEMOS, null, null);
        db.close();
    }
}