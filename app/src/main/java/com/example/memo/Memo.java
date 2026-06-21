package com.example.memo;

public class Memo {
    private long id;
    private String title;
    private String content;
    private String category;
    private String priority;
    private float importanceRating;
    private long reminderTime;
    private long createTime;
    private long updateTime;

    public Memo() {}

    public Memo(String title, String content, String category, String priority) {
        this.title = title;
        this.content = content;
        this.category = category;
        this.priority = priority;
        this.createTime = System.currentTimeMillis();
        this.updateTime = System.currentTimeMillis();
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public float getImportanceRating() { return importanceRating; }
    public void setImportanceRating(float importanceRating) { this.importanceRating = importanceRating; }

    public long getReminderTime() { return reminderTime; }
    public void setReminderTime(long reminderTime) { this.reminderTime = reminderTime; }

    public long getCreateTime() { return createTime; }
    public void setCreateTime(long createTime) { this.createTime = createTime; }

    public long getUpdateTime() { return updateTime; }
    public void setUpdateTime(long updateTime) { this.updateTime = updateTime; }
}
