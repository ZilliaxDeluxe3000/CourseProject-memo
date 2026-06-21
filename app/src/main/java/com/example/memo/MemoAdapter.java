package com.example.memo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 备忘录列表适配器
 * 功能：将 Memo 数据列表绑定到 ListView 的每个列表项
 * 每个列表项显示：优先级指示色块、标题、分类标签、内容预览、更新日期、编辑/删除按钮
 */
public class MemoAdapter extends BaseAdapter {

    private Context context;
    private List<Memo> memoList;
    private OnMemoActionListener listener;
    private SimpleDateFormat dateFormat;

    public MemoAdapter(Context context, List<Memo> memoList) {
        this.context = context;
        this.memoList = memoList;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    }

    /** 列表项操作回调接口（编辑/删除） */
    public interface OnMemoActionListener {
        void onEdit(Memo memo);
        void onDelete(Memo memo);
    }

    public void setOnMemoActionListener(OnMemoActionListener listener) {
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return memoList.size();
    }

    @Override
    public Object getItem(int position) {
        return memoList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return memoList.get(position).getId();
    }

    /**
     * 为每个列表项创建/复用 View 并绑定数据
     * 使用 ViewHolder 模式优化 ListView 滑动性能
     */
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        // 如果 convertView 为 null，则创建新视图并绑定 ViewHolder
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_memo, parent, false);

            holder = new ViewHolder();
            holder.priorityIndicator = convertView.findViewById(R.id.priority_indicator);
            holder.tvTitle = convertView.findViewById(R.id.tv_title);
            holder.tvCategory = convertView.findViewById(R.id.tv_category);
            holder.tvContent = convertView.findViewById(R.id.tv_content);
            holder.tvDate = convertView.findViewById(R.id.tv_date);
            holder.btnEdit = convertView.findViewById(R.id.btn_edit);
            holder.btnDelete = convertView.findViewById(R.id.btn_delete);

            convertView.setTag(holder);
        } else {
            // 复用已有视图
            holder = (ViewHolder) convertView.getTag();
        }

        final Memo memo = memoList.get(position);

        // 根据优先级设置指示色块颜色
        int priorityColor;
        switch (memo.getPriority()) {
            case "高":
                priorityColor = context.getResources().getColor(R.color.priority_high);
                break;
            case "中":
                priorityColor = context.getResources().getColor(R.color.priority_medium);
                break;
            case "低":
                priorityColor = context.getResources().getColor(R.color.priority_low);
                break;
            default:
                priorityColor = context.getResources().getColor(R.color.priority_medium);
                break;
        }
        holder.priorityIndicator.setBackgroundColor(priorityColor);

        // 设置标题、内容、分类、日期
        holder.tvTitle.setText(memo.getTitle());
        holder.tvContent.setText(memo.getContent());
        holder.tvCategory.setText(memo.getCategory());

        // 根据分类设置标签背景色
        int categoryColor;
        switch (memo.getCategory()) {
            case "工作":
                categoryColor = context.getResources().getColor(R.color.category_work);
                break;
            case "学习":
                categoryColor = context.getResources().getColor(R.color.category_study);
                break;
            default:
                categoryColor = context.getResources().getColor(R.color.category_other);
                break;
        }
        holder.tvCategory.getBackground().setTint(categoryColor);

        String dateStr = dateFormat.format(new Date(memo.getUpdateTime()));
        holder.tvDate.setText(dateStr);

        // 编辑按钮点击事件
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(memo);
            }
        });

        // 删除按钮点击事件
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(memo);
            }
        });

        return convertView;
    }

    /** ViewHolder 静态内部类，缓存列表项中的子 View 引用 */
    private static class ViewHolder {
        View priorityIndicator;
        TextView tvTitle;
        TextView tvCategory;
        TextView tvContent;
        TextView tvDate;
        ImageButton btnEdit;
        ImageButton btnDelete;
    }
}