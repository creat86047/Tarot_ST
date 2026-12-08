package com.example.tarot;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tarot.data.HistoryHelper;
import com.example.tarot.model.TarotCard;
import com.example.tarot.model.TarotReading;
import com.example.tarot.viewmodel.ReportViewModel;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ReportActivity extends BaseActivity {

    public static final String EXTRA_READING = "EXTRA_READING";
    public static final String EXTRA_FROM_HISTORY = "EXTRA_FROM_HISTORY";

    private TextView tvReportQuestion;
    private TextView tvReportStats;
    private RecyclerView rvReportCards;
    private EditText etAiPrompt;
    private EditText etPredictionText;
    private EditText etPredictionConfidence;
    private EditText etPredictionReviewNote;
    private RadioGroup rgPredictionOutcome;
    private LinearLayout predictionTrackingLayout;
    private LinearLayout predictionEntryLayout;
    private LinearLayout predictionReviewLayout;
    private TextView tvPredictionSaved;
    private TextView tvPredictionReviewState;
    private MaterialButton btnPredictionDeadline;
    private MaterialButton btnSavePrediction;
    private MaterialButton btnSavePredictionReview;
    private HistoryHelper historyHelper;
    private long selectedPredictionDeadlineMillis;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable deadlineRefresh = () -> {
        if (viewModel != null && predictionTrackingLayout != null) {
            TarotReading reading = viewModel.getReading();
            if (reading != null) renderPredictionTracking(reading);
        }
    };

    private ReportViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        setupEdgeToEdgePadding(findViewById(R.id.main));
        setupTopHeaderBar();

        viewModel = new ViewModelProvider(this).get(ReportViewModel.class);
        historyHelper = new HistoryHelper(this);
        selectedPredictionDeadlineMillis = savedInstanceState == null ? 0
                : savedInstanceState.getLong("prediction.deadline", 0);

        TarotReading intentReading = null;
        if (getIntent().hasExtra(EXTRA_READING)) {
            intentReading = getIntent().getParcelableExtra(EXTRA_READING);
            if (intentReading == null) {
                intentReading = (TarotReading) getIntent().getSerializableExtra(EXTRA_READING);
            }
        }

        viewModel.initialize(intentReading);

        boolean isFromHistory = getIntent().getBooleanExtra(EXTRA_FROM_HISTORY, false);

        tvReportQuestion = findViewById(R.id.tv_report_question);
        tvReportStats = findViewById(R.id.tv_report_stats);
        rvReportCards = findViewById(R.id.rv_report_cards);
        etAiPrompt = findViewById(R.id.et_ai_prompt);
        etPredictionText = findViewById(R.id.et_prediction_text);
        etPredictionConfidence = findViewById(R.id.et_prediction_confidence);
        etPredictionReviewNote = findViewById(R.id.et_prediction_review_note);
        rgPredictionOutcome = findViewById(R.id.rg_prediction_outcome);
        predictionTrackingLayout = findViewById(R.id.layout_prediction_tracking);
        predictionEntryLayout = findViewById(R.id.layout_prediction_entry);
        predictionReviewLayout = findViewById(R.id.layout_prediction_review);
        tvPredictionSaved = findViewById(R.id.tv_prediction_saved);
        tvPredictionReviewState = findViewById(R.id.tv_prediction_review_state);
        btnPredictionDeadline = findViewById(R.id.btn_prediction_deadline);
        btnSavePrediction = findViewById(R.id.btn_save_prediction);
        btnSavePredictionReview = findViewById(R.id.btn_save_prediction_review);

        MaterialButton btnCopyPrompt = findViewById(R.id.btn_copy_prompt);
        MaterialButton btnShare = findViewById(R.id.btn_share);
        MaterialButton btnNewReading = findViewById(R.id.btn_new_reading);

        TarotReading reading = viewModel.getReading();

        if (reading != null) {
            // 如果不是從歷史紀錄打開，則自動存入資料庫
            if (!isFromHistory) {
                historyHelper.insertReadingIfAbsent(reading);
            }

            tvReportQuestion.setText("占卜問題：" + reading.getQuestion());

            // Compute statistics via ViewModel Summary
            ReportViewModel.Summary summary = viewModel.getSummary();

            String stats = "牌陣：" + reading.getSpreadName() +
                    " | 統計：正位 " + summary.getUprightCount() + " 張 / 逆位 " + summary.getReversedCount() + " 張" +
                    " | 大牌 " + summary.getMajorCount() + " 張 / 小牌 " + summary.getMinorCount() + " 張";
            tvReportStats.setText(stats);

            // RecyclerView Setup
            DrawnCardAdapter adapter = new DrawnCardAdapter(reading.getPositionMeanings(), reading.getDrawnCards());
            rvReportCards.setLayoutManager(new LinearLayoutManager(this));
            rvReportCards.setAdapter(adapter);

            // Generate AI Prompt text via ViewModel
            String promptText = viewModel.generatePrompt();
            etAiPrompt.setText(promptText);
            renderPredictionTracking(reading);
        } else {
            predictionTrackingLayout.setVisibility(View.GONE);
        }

        btnPredictionDeadline.setOnClickListener(v -> showPredictionDeadlinePicker());
        btnSavePrediction.setOnClickListener(v -> savePrediction());
        btnSavePredictionReview.setOnClickListener(v -> savePredictionReview());

        // Button Listeners
        btnCopyPrompt.setOnClickListener(v -> copyPromptToClipboard());

        btnShare.setOnClickListener(v -> shareReportText());

        btnNewReading.setOnClickListener(v -> {
            Intent intent = new Intent(ReportActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putLong("prediction.deadline", selectedPredictionDeadlineMillis);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        TarotReading reading = viewModel == null ? null : viewModel.getReading();
        if (reading != null && predictionTrackingLayout != null) {
            renderPredictionTracking(reading);
        }
    }

    @Override
    protected void onPause() {
        mainHandler.removeCallbacks(deadlineRefresh);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (historyHelper != null) {
            historyHelper.close();
        }
        super.onDestroy();
    }

    private void showPredictionDeadlinePicker() {
        Calendar initial = Calendar.getInstance();
        if (selectedPredictionDeadlineMillis > 0) {
            initial.setTimeInMillis(selectedPredictionDeadlineMillis);
        } else {
            initial.add(Calendar.DAY_OF_MONTH, 7);
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (picker, year, month, day) -> {
            Calendar deadline = Calendar.getInstance();
            deadline.set(year, month, day, 23, 59, 59);
            deadline.set(Calendar.MILLISECOND, 999);
            selectedPredictionDeadlineMillis = deadline.getTimeInMillis();
            btnPredictionDeadline.setText(formatDate(selectedPredictionDeadlineMillis));
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void savePrediction() {
        TarotReading reading = viewModel.getReading();
        if (reading == null) return;

        String text = etPredictionText.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.prediction_error_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedPredictionDeadlineMillis <= System.currentTimeMillis()) {
            Toast.makeText(this, R.string.prediction_error_deadline, Toast.LENGTH_SHORT).show();
            return;
        }

        int confidence = -1;
        String confidenceText = etPredictionConfidence.getText().toString().trim();
        if (!confidenceText.isEmpty()) {
            try {
                confidence = Integer.parseInt(confidenceText);
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.prediction_error_confidence, Toast.LENGTH_SHORT).show();
                return;
            }
            if (confidence < 0 || confidence > 100) {
                Toast.makeText(this, R.string.prediction_error_confidence, Toast.LENGTH_SHORT).show();
                return;
            }
        }

        boolean saved = reading.recordPrediction(text, selectedPredictionDeadlineMillis,
                confidence, System.currentTimeMillis());
        if (!saved) {
            Toast.makeText(this, R.string.prediction_error_record, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!historyHelper.updatePrediction(reading)) {
            reading.clearUnreviewedPrediction();
            syncReadingFromHistory(reading);
            Toast.makeText(this, R.string.prediction_error_save, Toast.LENGTH_SHORT).show();
            return;
        }
        renderPredictionTracking(reading);
        Toast.makeText(this, R.string.prediction_saved_toast, Toast.LENGTH_SHORT).show();
    }

    private void savePredictionReview() {
        TarotReading reading = viewModel.getReading();
        if (reading == null || rgPredictionOutcome.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, R.string.prediction_error_select_outcome, Toast.LENGTH_SHORT).show();
            return;
        }

        int checkedId = rgPredictionOutcome.getCheckedRadioButtonId();
        String outcome;
        if (checkedId == R.id.rb_prediction_occurred) {
            outcome = TarotReading.OUTCOME_OCCURRED;
        } else if (checkedId == R.id.rb_prediction_not_occurred) {
            outcome = TarotReading.OUTCOME_NOT_OCCURRED;
        } else {
            outcome = TarotReading.OUTCOME_UNCLEAR;
        }

        boolean recorded = reading.recordPredictionOutcome(outcome,
                etPredictionReviewNote.getText().toString(), System.currentTimeMillis());
        if (!recorded) {
            Toast.makeText(this, R.string.prediction_error_review, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!historyHelper.updatePrediction(reading)) {
            reading.clearUnpersistedPredictionReview();
            syncReadingFromHistory(reading);
            Toast.makeText(this, R.string.prediction_error_review_save, Toast.LENGTH_SHORT).show();
            return;
        }
        renderPredictionTracking(reading);
        Toast.makeText(this, R.string.prediction_review_saved_toast, Toast.LENGTH_SHORT).show();
    }

    private void renderPredictionTracking(TarotReading reading) {
        boolean hasPrediction = reading.hasPrediction();
        predictionEntryLayout.setVisibility(hasPrediction ? View.GONE : View.VISIBLE);
        tvPredictionSaved.setVisibility(hasPrediction ? View.VISIBLE : View.GONE);
        predictionReviewLayout.setVisibility(hasPrediction ? View.VISIBLE : View.GONE);
        if (!hasPrediction) {
            mainHandler.removeCallbacks(deadlineRefresh);
            if (selectedPredictionDeadlineMillis > 0) {
                btnPredictionDeadline.setText(formatDate(selectedPredictionDeadlineMillis));
            }
            return;
        }

        String confidence = reading.getPredictionConfidencePercent() < 0 ? getString(R.string.prediction_confidence_unknown)
                : reading.getPredictionConfidencePercent() + "%";
        tvPredictionSaved.setText(getString(R.string.prediction_saved_summary,
                formatDate(reading.getPredictionRecordedAtMillis()), confidence,
                formatDate(reading.getPredictionDeadlineMillis()), reading.getPredictionText()));

        boolean reviewed = reading.hasPredictionReview();
        boolean deadlinePassed = System.currentTimeMillis() >= reading.getPredictionDeadlineMillis();
        if (reviewed) {
            tvPredictionReviewState.setText(getString(R.string.prediction_reviewed_state,
                    formatDate(reading.getPredictionReviewedAtMillis()), outcomeLabel(reading.getPredictionOutcome())));
            etPredictionReviewNote.setText(reading.getPredictionReviewNote());
            rgPredictionOutcome.check(radioIdForOutcome(reading.getPredictionOutcome()));
        } else if (deadlinePassed) {
            tvPredictionReviewState.setText(R.string.prediction_review_due);
        } else {
            tvPredictionReviewState.setText(getString(R.string.prediction_review_waiting,
                    formatDate(reading.getPredictionDeadlineMillis())));
        }

        setReviewControlsEnabled(!reviewed && deadlinePassed);
        mainHandler.removeCallbacks(deadlineRefresh);
        if (!reviewed && !deadlinePassed) {
            long remainingMillis = reading.getPredictionDeadlineMillis() - System.currentTimeMillis();
            mainHandler.postDelayed(deadlineRefresh, Math.min(remainingMillis, Integer.MAX_VALUE));
        }
    }

    private void syncReadingFromHistory(TarotReading attemptedReading) {
        TarotReading persistedReading = historyHelper.getReadingById(attemptedReading.getReadingId());
        if (persistedReading != null) {
            viewModel.replaceReading(persistedReading);
            renderPredictionTracking(persistedReading);
        }
    }

    private void setReviewControlsEnabled(boolean enabled) {
        for (int i = 0; i < rgPredictionOutcome.getChildCount(); i++) {
            rgPredictionOutcome.getChildAt(i).setEnabled(enabled);
        }
        etPredictionReviewNote.setEnabled(enabled);
        btnSavePredictionReview.setEnabled(enabled);
    }

    private int radioIdForOutcome(String outcome) {
        if (TarotReading.OUTCOME_OCCURRED.equals(outcome)) return R.id.rb_prediction_occurred;
        if (TarotReading.OUTCOME_NOT_OCCURRED.equals(outcome)) return R.id.rb_prediction_not_occurred;
        return R.id.rb_prediction_unclear;
    }

    private String outcomeLabel(String outcome) {
        if (TarotReading.OUTCOME_OCCURRED.equals(outcome)) {
            return getString(R.string.prediction_outcome_label_occurred);
        }
        if (TarotReading.OUTCOME_NOT_OCCURRED.equals(outcome)) {
            return getString(R.string.prediction_outcome_label_not_occurred);
        }
        return getString(R.string.prediction_outcome_label_unclear);
    }

    private String formatDate(long millis) {
        return DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(new Date(millis));
    }

    private void copyPromptToClipboard() {
        String prompt = etAiPrompt.getText().toString();
        if (prompt.isEmpty()) {
            Toast.makeText(this, "無 Prompt 內容可複製", Toast.LENGTH_SHORT).show();
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Tarot AI Prompt", prompt);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "已成功複製 AI 解牌 Prompt！可直接貼給 ChatGPT / Claude 解牌", Toast.LENGTH_LONG).show();
        }
    }

    private void shareReportText() {
        String prompt = etAiPrompt.getText().toString();
        if (prompt.isEmpty()) {
            Toast.makeText(this, "無報告內容可分享", Toast.LENGTH_SHORT).show();
            return;
        }

        TarotReading reading = viewModel.getReading();
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "塔羅高塔玩家報告 - " + (reading != null ? reading.getQuestion() : "占卜結果"));
        shareIntent.putExtra(Intent.EXTRA_TEXT, prompt);
        startActivity(Intent.createChooser(shareIntent, "分享塔羅玩家報告"));
    }
}
