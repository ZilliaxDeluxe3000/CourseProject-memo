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

public class AddMemoActivity extends AppCompatActivity {

    private EditText etTitle, etContent;
    private Spinner spinnerCategory;
    private RadioGroup rgPriority;
    private CheckBox cbReminder;
    private Button btnSelectDate, btnSelectTime, btnSave, btnCancel;
    private TextView tvSelectedDateTime;
    private View datetimeContainer;

    private DatabaseHelper dbHelper;
    private AlarmManager alarmManager;
    private Calendar selectedDateTime;
    private long memoId = -1;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_memo);

        initViews();
        initData();
        setupListeners();
        checkEditMode();
    }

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

    private void initData() {
        dbHelper = new DatabaseHelper(this);
        alarmManager = new AlarmManager(this);
        selectedDateTime = Calendar.getInstance();

        // 设置分类下拉框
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

    private void setupListeners() {
        // 提醒开关
        cbReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            datetimeContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });

        // 日期选择
        btnSelectDate.setOnClickListener(v -> showDatePicker());

        // 时间选择
        btnSelectTime.setOnClickListener(v -> showTimePicker());

        // 保存按钮
        btnSave.setOnClickListener(v -> saveMemo());

        // 取消按钮
        btnCancel.setOnClickListener(v -> finish());
    }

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

    private void loadMemoData() {
        Memo memo = dbHelper.getMemoById(memoId);
        if (memo != null) {
            etTitle.setText(memo.getTitle());
            etContent.setText(memo.getContent());

            // 设置分类
            String[] categories = getResources().getStringArray(R.array.categories);
            for (int i = 0; i < categories.length; i++) {
                if (categories[i].equals(memo.getCategory())) {
                    spinnerCategory.setSelection(i);
                    break;
                }
            }

            // 设置优先级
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


            // 设置提醒时间
            if (memo.getReminderTime() > 0) {
                cbReminder.setChecked(true);
                selectedDateTime.setTimeInMillis(memo.getReminderTime());
                updateDateTimeDisplay();
            }
        }
    }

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

    private void updateDateTimeDisplay() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        String dateTimeText = "提醒时间: " + sdf.format(selectedDateTime.getTime());
        tvSelectedDateTime.setText(dateTimeText);
    }

    private void saveMemo() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (title.isEmpty()) {
            etTitle.setError("请输入标题");
            etTitle.requestFocus();
            return;
        }

        if (content.isEmpty()) {
            etContent.setError("请输入内容");
            etContent.requestFocus();
            return;
        }

        String category = spinnerCategory.getSelectedItem().toString();
        String priority = getSelectedPriority();
        long reminderTime = cbReminder.isChecked() ? selectedDateTime.getTimeInMillis() : 0;

        Memo memo = new Memo();
        memo.setTitle(title);
        memo.setContent(content);
        memo.setCategory(category);
        memo.setPriority(priority);
        memo.setReminderTime(reminderTime);
        memo.setCreateTime(System.currentTimeMillis());
        memo.setUpdateTime(System.currentTimeMillis());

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
            // 设置提醒闹钟
            if (reminderTime > 0) {
                // 【关键修改】用系统自带的 AlarmManager 检查权限
                android.app.AlarmManager systemAlarmManager =
                        (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (!systemAlarmManager.canScheduleExactAlarms()) {
                        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        startActivity(intent);
                        Toast.makeText(this, "请允许精确闹钟权限，否则提醒将无法准时触发", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                        return;
                    }
                }
                // 权限通过后，用你自己的 AlarmManager 设置闹钟
                alarmManager.setAlarm(memo.getId(), reminderTime, title, content);
            } else if (isEditMode) {
                // 用你自己的 AlarmManager 取消闹钟
                alarmManager.cancelAlarm(memo.getId());
            }

            Toast.makeText(this, getString(R.string.save_success), Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show();
        }
    }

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
