package com.example.agropulse.util;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;

import com.example.agropulse.R;
import com.example.agropulse.feature.dashboard.AgronomistWorkspaceActivity;
import com.example.agropulse.feature.fields.FieldsActivity;
import com.example.agropulse.feature.forecasts.ForecastListActivity;
import com.example.agropulse.feature.profile.ProfileActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Единое поведение нижней навигации агронома (Главная/Поля/Прогноз/Профиль):
 * переключение между вкладками одним кликом, без «прыгающей» подсветки и без роста стека «назад».
 */
public final class BottomNavHelper {

    /** Свёрнута ли панель — запоминаем глобально, чтобы состояние не сбрасывалось при переходах. */
    private static boolean collapsed = false;

    private BottomNavHelper() {
    }

    public static void setup(AppCompatActivity activity, BottomNavigationView nav, int currentItemId) {
        setup(activity, nav, currentItemId, true);
    }

    /**
     * @param isTabRoot {@code true} — это корневой экран раздела (список); повторный тап по своей
     *                  вкладке ничего не делает. {@code false} — это вложенный экран (карточка):
     *                  тап по своей вкладке возвращает к списку раздела.
     */
    public static void setup(AppCompatActivity activity, BottomNavigationView nav,
                             int currentItemId, boolean isTabRoot) {
        // Когда true — подсветку выставляем программно, и это НЕ должно вызывать навигацию.
        final boolean[] suppress = {false};

        suppress[0] = true;
        nav.setSelectedItemId(currentItemId);
        suppress[0] = false;

        attachCollapseHandle(activity, nav);

        nav.setOnItemSelectedListener(item -> {
            if (suppress[0]) {
                return true; // программное выставление подсветки — без навигации
            }
            int id = item.getItemId();
            Class<?> target;
            if (id == currentItemId) {
                if (isTabRoot) {
                    return true; // уже в списке раздела
                }
                target = targetFor(id); // из карточки — назад к списку раздела
            } else {
                target = targetFor(id);
            }
            if (target == null) {
                return false;
            }
            Intent intent = new Intent(activity, target);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
            activity.overridePendingTransition(0, 0);
            // Возвращаем false: не переносим подсветку — мы уходим с этого экрана,
            // а на целевом экране подсветка выставится своя.
            return false;
        });

        // При каждом возврате на экран восстанавливаем правильную подсветку (без навигации).
        activity.getLifecycle().addObserver((LifecycleEventObserver) (source, event) -> {
            if (event == Lifecycle.Event.ON_RESUME) {
                suppress[0] = true;
                nav.setSelectedItemId(currentItemId);
                suppress[0] = false;
            }
        });
    }

    /**
     * Добавляет над панелью маленькую «ручку» со стрелкой: по нажатию панель
     * уезжает вниз / возвращается, чтобы не перекрывать контент. Состояние общее для всех экранов.
     */
    private static void attachCollapseHandle(AppCompatActivity activity, BottomNavigationView nav) {
        ViewGroup parent = (ViewGroup) nav.getParent();
        if (parent == null) {
            return;
        }
        Context ctx = activity;
        ImageView handle = new ImageView(ctx);
        handle.setImageResource(R.drawable.ic_nav_chevron);
        handle.setBackgroundResource(R.drawable.bg_nav_handle);
        handle.setScaleType(ImageView.ScaleType.CENTER);
        handle.setContentDescription(activity.getString(R.string.nav_toggle));
        handle.setElevation(dp(ctx, 6));

        int w = dp(ctx, 64);
        int h = dp(ctx, 26);
        if (parent instanceof CoordinatorLayout) {
            CoordinatorLayout.LayoutParams lp = new CoordinatorLayout.LayoutParams(w, h);
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            parent.addView(handle, lp);
        } else {
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h);
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            parent.addView(handle, lp);
        }

        // После разметки знаем высоту панели и системные отступы: ставим ручку над панелью,
        // а в свёрнутом виде — над системной навигацией телефона, чтобы её можно было нажать.
        nav.post(() -> {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) handle.getLayoutParams();
            lp.bottomMargin = nav.getHeight();
            handle.setLayoutParams(lp);
            if (collapsed) {
                nav.setTranslationY(nav.getHeight());
                handle.setTranslationY(collapsedHandleOffset(nav));
                handle.setRotation(180f);
            }
        });

        handle.setOnClickListener(v -> {
            int navH = nav.getHeight();
            if (collapsed) {
                nav.animate().translationY(0f).setDuration(200).start();
                handle.animate().translationY(0f).rotation(0f).setDuration(200).start();
            } else {
                nav.animate().translationY(navH).setDuration(200).start();
                handle.animate().translationY(collapsedHandleOffset(nav)).rotation(180f).setDuration(200).start();
            }
            collapsed = !collapsed;
        });
    }

    /** На сколько опустить ручку в свёрнутом виде: к краю панели, но не ниже системной навигации телефона. */
    private static int collapsedHandleOffset(BottomNavigationView nav) {
        int navH = nav.getHeight();
        int systemInset = 0;
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(nav);
        if (insets != null) {
            systemInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
        }
        int minGap = dp(nav.getContext(), 28);
        return Math.max(0, navH - Math.max(systemInset, minGap));
    }

    private static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }

    private static Class<?> targetFor(int id) {
        if (id == R.id.nav_home) {
            return AgronomistWorkspaceActivity.class;
        }
        if (id == R.id.nav_fields) {
            return FieldsActivity.class;
        }
        if (id == R.id.nav_forecast) {
            return ForecastListActivity.class;
        }
        if (id == R.id.nav_profile) {
            return ProfileActivity.class;
        }
        return null;
    }
}
