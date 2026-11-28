package dev.ruma.tools;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;

import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Config;
import com.google.ar.core.Session;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import com.google.ar.core.exceptions.UnavailableException;

import java.util.Collections;
import java.util.List;

public final class ArMeasureActivity extends Activity {
    private GLSurfaceView surface;
    private Overlay overlay;
    private ArMeasureRenderer renderer;
    private Button mark, undo, closeOutline, height, result;
    private TextView status;
    volatile MeasureUnit unit = MeasureUnit.CM;
    private Button unitsButton;
    private Session session;
    private boolean installRequested, running, resumed;

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        unit = MeasureUnit.from(getIntent().getStringExtra("unit"));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        FrameLayout stage = new FrameLayout(this);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        surface.setPreserveEGLContextOnPause(true);
        renderer = new ArMeasureRenderer(this, getIntent().getBooleanExtra("outline", false));
        surface.setRenderer(renderer);
        stage.addView(surface);
        overlay = new Overlay(this);
        stage.addView(overlay);
        // Keep camera geometry and tap coordinates in the same view, including in landscape.
        overlay.setOnTouchListener(
                (v, event) -> {
                    if (event.getAction() == MotionEvent.ACTION_UP) {
                        float x = event.getX(), y = event.getY();
                        v.performClick();
                        surface.queueEvent(() -> renderer.mark(x, y));
                    }
                    return true;
                });
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        root.addView(stage, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(0xd918202d);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(button("Back", this::finish));
        TextView title = new TextView(this);
        title.setText("Live AR Measure");
        title.setTextColor(Color.WHITE);
        title.setTextSize(17);
        title.setGravity(Gravity.CENTER);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        unitsButton = button(unit.symbol, this::chooseUnit);
        unitsButton.setContentDescription("Measurement unit, " + unit.label);
        top.addView(unitsButton);
        header.addView(top);
        status = new TextView(this);
        status.setTextColor(Color.WHITE);
        status.setTextSize(16);
        status.setPadding(dp(12), dp(2), dp(12), dp(6));
        status.setGravity(Gravity.CENTER);
        status.setText("Starting AR camera…");
        header.addView(status);
        root.addView(header, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setBackgroundColor(0xd918202d);
        toolbar.setOrientation(LinearLayout.VERTICAL);
        toolbar.setGravity(Gravity.CENTER_HORIZONTAL);
        toolbar.setPadding(dp(8), dp(2), dp(8), dp(6));
        LinearLayout secondary = new LinearLayout(this);
        secondary.setGravity(Gravity.CENTER);
        toolbar.addView(secondary);
        undo = action(secondary, "Undo", renderer::undo);
        closeOutline = action(secondary, "Close outline", renderer::closeOutline);
        height = action(secondary, "Measure height", renderer::heightMode);
        mark = action(toolbar, "Mark point", renderer::markCenter);
        result = action(toolbar, "Use result", renderer::finishMeasure);
        for (Button primary : new Button[] {mark, result}) {
            primary.setMinWidth(dp(160));
            primary.setMinHeight(dp(56));
        }
        root.addView(toolbar, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        for (Button b : new Button[] {undo, closeOutline, height, result})
            b.setVisibility(View.GONE);
        mark.setEnabled(false);
        root.setOnApplyWindowInsetsListener(
                (v, insets) -> {
                    v.setPadding(
                            insets.getSystemWindowInsetLeft(),
                            insets.getSystemWindowInsetTop(),
                            insets.getSystemWindowInsetRight(),
                            insets.getSystemWindowInsetBottom());
                    return insets;
                });
        setContentView(root);
    }

    private void chooseUnit() {
        MeasureUnit[] values = MeasureUnit.values();
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++)
            labels[i] = values[i].label + " (" + values[i].symbol + ")";
        new android.app.AlertDialog.Builder(this)
                .setTitle("Measurement unit")
                .setSingleChoiceItems(
                        labels,
                        unit.ordinal(),
                        (dialog, index) -> {
                            unit = values[index];
                            unitsButton.setText(unit.symbol);
                            unitsButton.setContentDescription("Measurement unit, " + unit.label);
                            dialog.dismiss();
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private Button button(String label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private Button action(LinearLayout parent, String label, Runnable callback) {
        Button b = button(label, () -> surface.queueEvent(callback));
        parent.addView(b);
        return b;
    }

    @SuppressWarnings("deprecation")
    int rotation() {
        return getWindowManager().getDefaultDisplay().getRotation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (session != null) {
            startSession();
            return;
        }
        ArCoreApk.getInstance()
                .checkAvailabilityAsync(
                        this,
                        availability ->
                                runOnUiThread(
                                        () -> {
                                            if (!resumed || isFinishing() || session != null)
                                                return;
                                            if (availability.isUnsupported()) {
                                                unavailable();
                                                return;
                                            }
                                            try {
                                                if (ArCoreApk.getInstance()
                                                                .requestInstall(
                                                                        this, !installRequested)
                                                        == ArCoreApk.InstallStatus
                                                                .INSTALL_REQUESTED) {
                                                    installRequested = true;
                                                    return;
                                                }
                                                session = new Session(this);
                                                Config config = session.getConfig();
                                                config.setPlaneFindingMode(
                                                        Config.PlaneFindingMode
                                                                .HORIZONTAL_AND_VERTICAL);
                                                config.setFocusMode(Config.FocusMode.AUTO);
                                                if (session.isDepthModeSupported(
                                                        Config.DepthMode.AUTOMATIC))
                                                    config.setDepthMode(Config.DepthMode.AUTOMATIC);
                                                session.configure(config);
                                                startSession();
                                            } catch (UnavailableException | RuntimeException e) {
                                                unavailable();
                                            }
                                        }));
    }

    private void startSession() {
        try {
            session.resume();
            renderer.session(session);
            running = true;
            surface.onResume();
        } catch (CameraNotAvailableException | RuntimeException e) {
            unavailable();
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        surface.onPause();
        if (running) {
            session.pause();
            running = false;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (session != null) session.close();
        super.onDestroy();
    }

    void unavailable() {
        if (isFinishing()) return;
        setResult(RESULT_OK, new Intent());
        finish();
    }

    void measured(double area, double length, double width, double heightCm) {
        if (isFinishing()) return;
        Intent answer = new Intent().putExtra("area", area).putExtra("unit", unit.symbol);
        if (length > 0) answer.putExtra("length", length);
        if (width > 0) answer.putExtra("width", width);
        if (heightCm > 0) answer.putExtra("height", heightCm);
        setResult(RESULT_OK, answer);
        finish();
    }

    void display(
            String text,
            List<float[]> points,
            List<float[]> guides,
            boolean valid,
            boolean tracking,
            boolean hasPoints,
            boolean polygon,
            boolean done,
            boolean measuringHeight) {
        runOnUiThread(
                () -> {
                    if (!resumed || isFinishing()) return;
                    if (!text.contentEquals(status.getText())) status.setText(text);
                    overlay.points = points;
                    overlay.valid = valid;
                    overlay.guides = guides;
                    overlay.invalidate();
                    mark.setVisibility(!done || measuringHeight ? View.VISIBLE : View.GONE);
                    mark.setEnabled(tracking);
                    mark.setText(measuringHeight ? "Mark height" : "Mark point");
                    undo.setText(measuringHeight ? "Back to base" : "Undo");
                    undo.setVisibility(hasPoints ? View.VISIBLE : View.GONE);
                    closeOutline.setVisibility(polygon ? View.VISIBLE : View.GONE);
                    height.setVisibility(done && !measuringHeight ? View.VISIBLE : View.GONE);
                    result.setVisibility(done && !measuringHeight ? View.VISIBLE : View.GONE);
                });
    }

    private final class Overlay extends View {
        List<float[]> points = Collections.emptyList();
        List<float[]> guides = Collections.emptyList();
        private final android.graphics.DashPathEffect dashed =
                new android.graphics.DashPathEffect(new float[] {dp(5), dp(4)}, 0);
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean valid;

        Overlay(Context context) {
            super(context);
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float x = getWidth() / 2f, y = getHeight() / 2f;
            pen.setStrokeWidth(dp(3));
            pen.setColor(Color.BLACK);
            canvas.drawCircle(x, y, dp(8), pen);
            pen.setColor(valid ? 0xff76fff3 : Color.WHITE);
            canvas.drawCircle(x, y, dp(5), pen);
            pen.setStrokeWidth(dp(2));
            pen.setColor(Color.WHITE);
            pen.setPathEffect(dashed);
            for (int i = 0; i + 1 < guides.size(); i += 2) {
                float[] foot = guides.get(i), upper = guides.get(i + 1);
                canvas.drawLine(foot[0], foot[1], upper[0], upper[1], pen);
            }
            pen.setPathEffect(null);
            float[] previous = null;
            for (float[] point : points) {
                if (point != null) {
                    if (previous != null) {
                        pen.setColor(Color.BLACK);
                        pen.setStrokeWidth(dp(5));
                        canvas.drawLine(previous[0], previous[1], point[0], point[1], pen);
                        pen.setColor(0xff76fff3);
                        pen.setStrokeWidth(dp(3));
                        canvas.drawLine(previous[0], previous[1], point[0], point[1], pen);
                    }
                    pen.setColor(Color.WHITE);
                    canvas.drawCircle(point[0], point[1], dp(4), pen);
                }
                previous = point;
            }
        }
    }
}
