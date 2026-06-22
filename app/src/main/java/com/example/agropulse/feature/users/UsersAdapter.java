package com.example.agropulse.feature.users;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.agropulse.R;
import com.example.agropulse.data.api.dto.AdminUserDto;
import com.example.agropulse.databinding.ItemAddCardBinding;
import com.example.agropulse.databinding.ItemUserCardBinding;
import com.example.agropulse.util.Labels;

import java.util.ArrayList;
import java.util.List;

public class UsersAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_USER = 0;
    private static final int TYPE_ADD = 1;

    public interface OnUserAction {
        void onToggleBlock(AdminUserDto user);
    }

    public interface OnAdd {
        void onAdd();
    }

    private final List<AdminUserDto> items = new ArrayList<>();
    private final OnUserAction listener;
    private final OnAdd addListener;

    public UsersAdapter(OnUserAction listener, OnAdd addListener) {
        this.listener = listener;
        this.addListener = addListener;
    }

    public void setItems(List<AdminUserDto> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size() + 1;
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_USER : TYPE_ADD;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_ADD) {
            return new AddVH(ItemAddCardBinding.inflate(inflater, parent, false));
        }
        return new VH(ItemUserCardBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof VH) {
            ((VH) holder).bind(items.get(position), listener);
        } else if (holder instanceof AddVH) {
            AddVH add = (AddVH) holder;
            add.b.textAddCard.setText(R.string.users_add_card);
            add.b.getRoot().setOnClickListener(v -> addListener.onAdd());
        }
    }

    static class AddVH extends RecyclerView.ViewHolder {
        final ItemAddCardBinding b;

        AddVH(ItemAddCardBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        private final ItemUserCardBinding b;

        VH(ItemUserCardBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(AdminUserDto item, OnUserAction listener) {
            boolean blocked = "BLOCKED".equalsIgnoreCase(item.status);

            b.textUserInitials.setText(initials(item.fullName));
            b.textUserName.setText(item.fullName);
            b.textUserEmail.setText(item.email != null ? item.email : item.login);
            b.textUserRole.setText(Labels.roleRu(item.role));

            if (blocked) {
                b.textUserStatus.setText(R.string.users_status_blocked);
                b.textUserStatus.setBackgroundResource(R.drawable.bg_status_blocked);
                b.textUserStatus.setTextColor(b.getRoot().getContext().getColor(R.color.red_stat));
                b.btnBlockUser.setText(R.string.users_btn_unblock);
            } else {
                b.textUserStatus.setText(R.string.users_status_active);
                b.textUserStatus.setBackgroundResource(R.drawable.bg_status_active);
                b.textUserStatus.setTextColor(b.getRoot().getContext().getColor(R.color.forest_700));
                b.btnBlockUser.setText(R.string.users_btn_block);
            }

            b.btnBlockUser.setOnClickListener(v -> listener.onToggleBlock(item));
        }

        private String initials(String name) {
            if (name == null || name.isBlank()) {
                return "?";
            }
            String[] parts = name.trim().split("\\s+");
            if (parts.length >= 2) {
                return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
            }
            return name.substring(0, Math.min(2, name.length())).toUpperCase();
        }
    }
}
