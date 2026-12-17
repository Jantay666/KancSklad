package ru.kancsklad.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Ui;

/** Линейный график изменения цены для экрана «История цен». Рисуется на Canvas, без библиотек. */
public class PriceChartView extends View {

    private final List<Double> prices = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint();

    public PriceChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        line.setColor(context.getColor(R.color.blue));
        line.setStrokeWidth(Ui.dp(context, 2.5f));
        line.setStyle(Paint.Style.STROKE);
        dot.setColor(context.getColor(R.color.blue));
        text.setColor(context.getColor(R.color.text_secondary));
        text.setTextSize(Ui.dp(context, 11));
        grid.setColor(context.getColor(R.color.line));
    }

    public void setData(List<Double> values, List<String> captions) {
        prices.clear();
        prices.addAll(values);
        labels.clear();
        labels.addAll(captions);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (prices.isEmpty()) {
            return;
        }
        float pad = Ui.dp(getContext(), 24);
        float w = getWidth() - 2 * pad;
        float h = getHeight() - 2 * pad;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double p : prices) {
            min = Math.min(min, p);
            max = Math.max(max, p);
        }
        if (max - min < 0.01) {
            max = min + 1;
        }
        canvas.drawLine(pad, pad + h, pad + w, pad + h, grid);
        canvas.drawLine(pad, pad, pad + w, pad, grid);

        float prevX = 0;
        float prevY = 0;
        int n = prices.size();
        for (int i = 0; i < n; i++) {
            float x = n == 1 ? pad + w / 2 : pad + w * i / (n - 1);
            float y = (float) (pad + h - (prices.get(i) - min) / (max - min) * h);
            if (i > 0) {
                canvas.drawLine(prevX, prevY, x, y, line);
            }
            canvas.drawCircle(x, y, Ui.dp(getContext(), 4), dot);
            String price = Format.number(prices.get(i));
            canvas.drawText(price, Math.min(x, getWidth() - text.measureText(price)), y - Ui.dp(getContext(), 8), text);
            String label = labels.get(i);
            float lx = Math.max(0, Math.min(x - text.measureText(label) / 2, getWidth() - text.measureText(label)));
            canvas.drawText(label, lx, getHeight() - Ui.dp(getContext(), 4), text);
            prevX = x;
            prevY = y;
        }
    }
}
