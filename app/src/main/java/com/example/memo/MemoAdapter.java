package com.example.memo;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 备忘录列表适配器
 */
public class MemoAdapter extends BaseAdapter {

    private Context context;
    private List<com.example.memo.Memo> memoList;
    private OnMemoActionListener listener;
    private SimpleDateFormat dateFormat;

    public MemoAdapter(Context context, List<com.example.memo.Memo> memoList) {
        this.context = context;
        this.memoList = memoList;
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    }

    public interface OnMemoActionListener {
        void onEdit(com.example.memo.Memo memo);
        void onDelete(com.example.memo.Memo memo);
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

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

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
            holder = (ViewHolder) convertView.getTag();
        }

        // 获取当前备忘录
        final com.example.memo.Memo memo = memoList.get(position);

        // 设置优先级指示器颜色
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

        // 设置标题和内容
        holder.tvTitle.setText(memo.getTitle());
        holder.tvContent.setText(memo.getContent());

        // 设置分类
        holder.tvCategory.setText(memo.getCategory());

        // 设置分类背景颜色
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

        // 设置日期
        String dateStr = dateFormat.format(new Date(memo.getUpdateTime()));
        holder.tvDate.setText(dateStr);


        // 设置按钮点击事件
        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEdit(memo);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(memo);
            }
        });

        return convertView;
    }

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
