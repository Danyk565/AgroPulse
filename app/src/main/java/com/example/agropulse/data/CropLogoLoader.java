package com.example.agropulse.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.example.agropulse.R;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Подгружает логотип культуры из бэкенда ({@code GET /v1/crops/{cropId}/logo}) в ImageView.
 *
 * <p>Без гонок в RecyclerView: к ImageView привязывается текущий сетевой вызов. При повторной
 * привязке строки предыдущий вызов отменяется, а ответ применяется только если он всё ещё
 * актуален для этой вьюшки. Так картинка одной строки не попадёт в переиспользованную другую.
 */
public final class CropLogoLoader {

    private CropLogoLoader() {
    }

    public static void load(String cropId, ImageView target, int fallbackRes) {
        // Отменяем предыдущий вызов, привязанный к этой вьюшке.
        Object prev = target.getTag(R.id.tag_crop_logo_call);
        if (prev instanceof Call) {
            ((Call<?>) prev).cancel();
        }

        if (cropId == null || cropId.isBlank()) {
            target.setTag(R.id.tag_crop_logo_call, null);
            target.setImageResource(fallbackRes);
            return;
        }

        target.setImageResource(fallbackRes); // плейсхолдер на время загрузки
        final Call<ResponseBody> call = ApiProvider.api().getCropLogo(cropId);
        target.setTag(R.id.tag_crop_logo_call, call);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> c, @NonNull Response<ResponseBody> response) {
                boolean current = target.getTag(R.id.tag_crop_logo_call) == call;
                if (!current) {
                    return; // строку уже переиспользовали под другую культуру
                }
                Bitmap bitmap = null;
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        byte[] bytes = response.body().bytes();
                        bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    } catch (Exception ignored) {
                        // оставляем плейсхолдер
                    }
                }
                if (bitmap != null) {
                    target.setImageBitmap(bitmap);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> c, @NonNull Throwable t) {
                // отменённые/устаревшие вызовы игнорируем; плейсхолдер уже стоит
            }
        });
    }
}
