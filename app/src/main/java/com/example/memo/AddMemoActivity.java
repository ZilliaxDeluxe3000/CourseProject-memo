package com.example.memo;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * 添加/编辑备忘录页面
 * 功能：提供表单界面用于新增备忘录或编辑已有备忘录
 * 包括标题、内容、分类、优先级、提醒时间等字段
 */
public class AddMemoActivity extends AppCompatActivity {

    // UI 组件
    private EditText etTitle, etContent;
    private Spinner spinnerCategory;
    private RadioGroup rgPriority;
    private CheckBox cbReminder;
    private Button btnSelectDate, btnSelectTime, btnSave, btnCancel;
    private TextView tvSelectedDateTime;
    private View datetimeContainer;

    // 业务逻辑组件
    private DatabaseHelper dbHelper;      // 数据库操作
    private AlarmManager alarmManager;    // 闹钟管理
    private Calendar selectedDateTime;    // 用户选择的提醒时间
    private long memoId = -1;             // 编辑模式下存储备忘录 ID
    private boolean isEditMode = false;   // 是否为编辑模式

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_memo);

        initViews();
        initData();
        setupListeners();
        checkEditMode();
    }

    /** 初始化所有 UI 组件 */
    private void initViews() {
        etTitle = findViewById(R.id.et_title);
        etContent = findViewById(R.id.et_content);
        spinnerCategory = findViewById(R.id.spinner_category);
        rgPriority = findViewById(R.id.rg_priority);
        cbReminder = findViewById(R.id.cb_reminder);
        btnSelectDate = findViewById(R.id.btn_select_date);
        btnSelectTime = findViewById(R.id.btn_select_time);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        tvSelectedDateTime = findViewById(R.id.tv_selected_datetime);
        datetimeContainer = findViewById(R.id.datetime_container);
    }

    /** 初始化数据：数据库、闹钟管理器、分类下拉框 */
    private void initData() {
        dbHelper = new DatabaseHelper(this);
        alarmManager = new AlarmManager(this);
        selectedDateTime = Calendar.getInstance();

        // 设置分类下拉框（工作/学习/其他）
        String[] categories = {
                getString(R.string.category_work),
                getString(R.string.category_study),
                getString(R.string.category_other)
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    /** 设置所有事件监听器 */
    private void setupListeners() {
        // 提醒开关：勾选时显示日期时间选择区域，取消时隐藏
        cbReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            datetimeContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        btnSelectDate.setOnClickListener(v -> showDatePicker());
        btnSelectTime.setOnClickListener(v -> showTimePicker());
        btnSave.setOnClickListener(v -> saveMemo());
        btnCancel.setOnClickListener(v -> finish());
    }

    /** 检查是否由主界面跳转过来编辑已有备忘录 */
    private void checkEditMode() {
        Intent intent = getIntent();
        if (intent.hasExtra("memo_id")) {
            memoId = intent.getLongExtra("memo_id", -1);
            if (memoId != -1) {
                isEditMode = true;
                loadMemoData();
                setTitle("编辑备忘录");
            }
        }
    }

    /** 从数据库加载已有备忘录数据，填充到界面中（编辑模式） */
    private void loadMemoData() {
        Memo memo = dbHelper.getMemoById(memoId);
        if (memo != null) {
            etTitle.setText(memo.getTitle());
            etContent.setText(memo.getContent());

            // 设置分类下拉框选中项
            String[] categories = getResources().getStringArray(R.array.categories);
            for (int i = 0; i < categories.length; i++) {
                if (categories[i].equals(memo.getCategory())) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }

            // 设置优先级单选按钮
            switch (memo.getPriority()) {
                case "高":
                    rgPriority.check(R.id.rb_high);
                    break;
                case "中":
                    rgPriority.check(R.id.rb_medium);
                    break;
                case "低":
                    rgPriority.check(R.id.rb_low);
                    break;
            }

            // 设置提醒时间（如果有）
            if (memo.getReminderTime() > 0) {
                cbReminder.setChecked(true);
                selectedDateTime.setTimeInMillis(memo.getReminderTime());
                updateDateTimeDisplay();
            }
        }
    }

    /** 弹出日期选择对话框 */
    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDateTime.set(Calendar.YEAR, year);
                    selectedDateTime.set(Calendar.MONTH, month);
                    selectedDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateTimeDisplay();
                },
                selectedDateTime.get(Calendar.YEAR),
                selectedDateTime.get(Calendar.MONTH),
                selectedDateTime.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    /** 弹出时间选择对话框 */
    private void showTimePicker() {
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedDateTime.set(Calendar.MINUTE, minute);
                    selectedDateTime.set(Calendar.SECOND, 0);
                    updateDateTimeDisplay();
                },
                selectedDateTime.get(Calendar.HOUR_OF_DAY),
                selectedDateTime.get(Calendar.MINUTE),
                true
        );
        timePickerDialog.show();
    }

    /** 更新界面上的提醒时间显示 */
    private void updateDateTimeDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        String dateTimeText = "提醒时间: " + sdf.format(selectedDateTime.getTime());
        tvSelectedDateTime.setText(dateTimeText);
    }

    /** 核心方法：保存备忘录到数据库，并设置闹钟提醒（如有） */
    private void saveMemo() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        // 输入校验：标题不能为空
        if (title.isEmpty()) {
            etTitle.setError("请输入标题");
            etTitle.requestFocus();
            return;
        }

        // 输入校验：内容不能为空
        if (content.isEmpty()) {
            etContent.setError("请输入内容");
            etContent.requestFocus();
            return;
        }

        String category = spinnerCategory.getSelectedItem().toString();
        String priority = getSelectedPriority();
        long reminderTime = cbReminder.isChecked() ? selectedDateTime.getTimeInMillis() : 0;

        // 构建备忘录对象
        Memo memo = new Memo();
        memo.setTitle(title);
        memo.setContent(content);
        memo.setCategory(category);
        memo.setPriority(priority);
        memo.setReminderTime(reminderTime);
        memo.setCreateTime(System.currentTimeMillis());
        memo.setUpdateTime(System.currentTimeMillis());

        // 执行插入或更新操作
        boolean success;
        if (isEditMode) {
            memo.setId(memoId);
            success = dbHelper.updateMemo(memo);
        } else {
            long id = dbHelper.insertMemo(memo);
            success = id > 0;
            memo.setId(id);
        }

        if (success) {
            // 如果设置了提醒时间，则设置闹钟
            if (reminderTime > 0) {
                // Android 12+ (API 31) 需要精确闹钟权限，先检查
                android.app.AlarmManager systemAlarmManager =
                        (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (!systemAlarmManager.canScheduleExactAlarms()) {
                        // 无权限时跳转到系统设置页面
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        startActivity(intent);
                        Toast.makeText(this, "请允许精确闹钟权限，否则提醒将无法准时触发", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                        return;
                    }
                }
                // 权限通过后设置闹钟
                alarmManager.setAlarm(memo.getId(), reminderTime, title, content);
            } else if (isEditMode) {
                // 编辑模式下取消提醒，则取消原有的闹钟
                alarmManager.cancelAlarm(memo.getId());
            }

            Toast.makeText(this, getString(R.string.save_success), Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

    /** 获取当前选中的优先级（高/中/低） */
    private String getSelectedPriority() {
        int checkedId = rgPriority.getCheckedRadioButtonId();
        if (checkedId == R.id.rb_high) {
            return getString(R.string.priority_high);
        } else if (checkedId == R.id.rb_medium) {
            return getString(R.string.priority_medium);
        } else {
            return getString(R.string.priority_low);
        }
    }
}