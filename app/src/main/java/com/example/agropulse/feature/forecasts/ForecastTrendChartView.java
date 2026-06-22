package com.example.agropulse.feature.forecasts;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.agropulse.R;

import java.util.Locale;

/**
 * Лёгкий график «Динамика прогноза» (краткосрочный прогноз роста, FR-031):
 * светлые столбцы + линия тренда с подписями значений и двухстрочными метками недель.
 *
 * <p>Реализован на Canvas, чтобы не добавлять внешних библиотек графиков.
 * Данные задаются через {@link #setData(float[], String[], String[])}.
 */
public class ForecastTrendChartView extends View {

    private float[] values = {6.2f, 6.9f, 7.6f, 8.1f, 8.4f};
    private String[] weekLabels = {"Неделя 18", "Неделя 19", "Неделя 20", "Неделя 21", "Неделя 22"};
    private String[] weekRanges = {"27 апр – 3 мая", "4 – 10 мая", "11 – 17 мая", "18 – 24 мая", "25 – 31 мая"};
    private String unit = "т/га";

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint weekPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rangePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ForecastTrendChartView(Context context) {
        super(context);
        init();
    }

    public ForecastTrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ForecastTrendChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        int forest = ContextCompat.getColor(getContext(), R.color.forest_700);
        int textPrimary = ContextCompat.getColor(getContext(), R.color.text_primary);
        int textMuted = ContextCompat.getColor(getContext(), R.color.text_muted);
        int stroke = ContextCompat.getColor(getContext(), R.color.panel_stroke);

        gridPaint.setColor(stroke);
        gridPaint.setStrokeWidth(dp(1));

        barPaint.setColor(ContextCompat.getColor(getContext(), R.color.mist_100));
        barPaint.setStyle(Paint.Style.FILL);

        linePaint.setColor(forest);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.5f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        pointPaint.setColor(forest);
        pointPaint.setStyle(Paint.Style.FILL);

        valuePaint.setColor(forest);
        valuePaint.setTextSize(sp(13));
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);

        axisPaint.setColor(textMuted);
        axisPaint.setTextSize(sp(10));
        axisPaint.setTextAlign(Paint.Align.RIGHT);

        weekPaint.setColor(textPrimary);
        weekPaint.setTextSize(sp(8.5f));
        weekPaint.setTextAlign(Paint.Align.CENTER);

        rangePaint.setColor(textMuted);
        rangePaint.setTextSize(sp(7.5f));
        rangePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(float[] values, String[] weekLabels, String[] weekRanges) {
        if (values != null && values.length > 0) {
            this.values = values;
        }
        if (weekLabels != null) {
            this.weekLabels = weekLabels;
        }
        if (weekRanges != null) {
            this.weekRanges = weekRanges;
        }
        invalidate();
    }

    public void setUnit(String unit) {
        if (unit != null) {
            this.unit = unit;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int n = values.length;
        if (n == 0) {
            return;
        }

        float plotLeft = dp(30);
        float plotRight = getWidth() - dp(8);
        float plotTop = dp(22);
        float plotBottom = getHeight() - dp(42);
        float plotHeight = plotBottom - plotTop;
        float plotWidth = plotRight - plotLeft;

        float niceMax = niceMax(maxValue());

        // Горизонтальная сетка + подписи оси Y.
        int steps = (int) (niceMax / 2);
        for (int i = 0; i <= steps; i++) {
            float v = i * 2f;
            float y = plotBottom - (v / niceMax) * plotHeight;
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint);
            canvas.drawText(String.valueOf((int) v), plotLeft - dp(6), y + sp(3.5f), axisPaint);
        }
        // Подпись единиц измерения над осью Y.
        Paint unitPaint = new Paint(axisPaint);
        unitPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(unit, dp(2), plotTop - dp(8), unitPaint);

        float slotWidth = plotWidth / n;
        float barWidth = slotWidth * 0.46f;

        // Столбцы.
        for (int i = 0; i < n; i++) {
            float cx = plotLeft + (i + 0.5f) * slotWidth;
            float barTop = plotBottom - (values[i] / niceMax) * plotHeight;
            RectF rect = new RectF(cx - barWidth / 2, barTop, cx + barWidth / 2, plotBottom);
            canvas.drawRoundRect(rect, dp(4), dp(4), barPaint);
        }

        // Линия тренда.
        Path path = new Path();
        for (int i = 0; i < n; i++) {
            float cx = plotLeft + (i + 0.5f) * slotWidth;
            float cy = plotBottom - (values[i] / niceMax) * plotHeight;
            if (i == 0) {
                path.moveTo(cx, cy);
            } else {
                path.lineTo(cx, cy);
            }
        }
        canvas.drawPath(path, linePaint);

        // Точки + значения + метки недель.
        for (int i = 0; i < n; i++) {
            float cx = plotLeft + (i + 0.5f) * slotWidth;
            float cy = plotBottom - (values[i] / niceMax) * plotHeight;
            canvas.drawCircle(cx, cy, dp(4), pointPaint);
            canvas.drawText(formatValue(values[i]), cx, cy - dp(9), valuePaint);

            if (i < weekLabels.length) {
                canvas.drawText(weekLabels[i], cx, plotBottom + dp(16), weekPaint);
            }
            if (i < weekRanges.length) {
                canvas.drawText(weekRanges[i], cx, plotBottom + dp(30), rangePaint);
            }
        }
    }

    private float maxValue() {
        float max = 0;
        for (float v : values) {
            max = Math.max(max, v);
        }
        return max;
    }

    private float niceMax(float max) {
        float m = (float) (Math.ceil(max / 2.0) * 2.0);
        return Math.max(m, 2f);
    }

    private String formatValue(float v) {
        return String.format(Locale.US, "%.1f", v).replace('.', ',');
    }

    private float dp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private float sp(float value) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
