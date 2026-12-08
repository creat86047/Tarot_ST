package com.example.tarot;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tarot.data.TarotDeck;
import com.example.tarot.model.TarotCard;
import com.example.tarot.model.TarotReading;
import com.example.tarot.viewmodel.ReadingSessionViewModel;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class DrawActivity extends BaseActivity {

    private TextView tvDrawQuestion;
    private TextView tvDrawPrompt;
    private TextView tvDeckStatus;
    private MaterialButton btnDrawCard;
    private MaterialButton btnGoReport;
    private RecyclerView rvDrawnCards;

    private DrawnCardAdapter drawnCardAdapter;
    private ReadingSessionViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_draw);

        setupEdgeToEdgePadding(findViewById(R.id.main));
        setupTopHeaderBar();

        viewModel = new ViewModelProvider(this).get(ReadingSessionViewModel.class);

        // Get Intent Extras if present and initialize ViewModel
        String question = getIntent().getStringExtra(ReadingSessionViewModel.EXTRA_QUESTION);
        String spreadName = getIntent().getStringExtra(ReadingSessionViewModel.EXTRA_SPREAD_NAME);
        List<String> positionMeanings = getIntent().getStringArrayListExtra(ReadingSessionViewModel.EXTRA_POSITIONS);

        viewModel.initialize(question, spreadName, positionMeanings, TarotDeck.getAllCards(this));

        // Views Initialization
        tvDrawQuestion = findViewById(R.id.tv_draw_question);
        tvDrawPrompt = findViewById(R.id.tv_draw_prompt);
        tvDeckStatus = findViewById(R.id.tv_deck_status);
        btnDrawCard = findViewById(R.id.btn_draw_card);
        MaterialButton btnShuffleDeck = findViewById(R.id.btn_shuffle_deck);
        btnGoReport = findViewById(R.id.btn_go_report);
        rvDrawnCards = findViewById(R.id.rv_drawn_cards);

        tvDrawQuestion.setText("問題：" + (viewModel.getQuestion() != null ? viewModel.getQuestion() : ""));

        // RecyclerView Setup
        drawnCardAdapter = new DrawnCardAdapter(viewModel.getPositionMeanings(), viewModel.getDrawnCards());
        rvDrawnCards.setLayoutManager(new LinearLayoutManager(this));
        rvDrawnCards.setAdapter(drawnCardAdapter);

        updateUIStatus();

        // Button Listeners
        btnDrawCard.setOnClickListener(v -> drawNextCard());

        btnShuffleDeck.setOnClickListener(v -> {
            viewModel.shuffle(TarotDeck.getAllCards(this));
            updateUIStatus();
            drawnCardAdapter.updateData(viewModel.getPositionMeanings(), viewModel.getDrawnCards());
            Toast.makeText(this, "已重新打亂 78 張牌庫與重置抽牌狀態！", Toast.LENGTH_SHORT).show();
        });

        btnGoReport.setOnClickListener(v -> {
            if (!viewModel.canOpenReport()) {
                Toast.makeText(this, "請先抽完所有位置的卡牌！", Toast.LENGTH_SHORT).show();
                return;
            }

            TarotReading reading = viewModel.createReading();

            Intent intent = new Intent(DrawActivity.this, ReportActivity.class);
            intent.putExtra(ReportActivity.EXTRA_READING, (android.os.Parcelable) reading);
            startActivity(intent);
        });
    }

    private void drawNextCard() {
        TarotCard card = viewModel.drawNextCard();
        if (card == null) {
            Toast.makeText(this, "所有卡牌已抽完且已鎖定！", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "第 " + viewModel.getCurrentDrawIndex() + " 張牌已抽出並【鎖定】：\n" + card.getDisplayName(), Toast.LENGTH_SHORT).show();

        drawnCardAdapter.updateData(viewModel.getPositionMeanings(), viewModel.getDrawnCards());
        rvDrawnCards.smoothScrollToPosition(viewModel.getCurrentDrawIndex() - 1);

        updateUIStatus();
    }

    private void updateUIStatus() {
        tvDeckStatus.setText("牌庫剩餘：" + viewModel.getRemainingCardCount() + " 張 / 78 張（正逆位已隨機打亂）");

        List<String> positions = viewModel.getPositionMeanings();
        int currentIndex = viewModel.getCurrentDrawIndex();

        if (currentIndex < positions.size()) {
            String currentMeaning = positions.get(currentIndex);
            tvDrawPrompt.setText("請點擊下方「抽取卡牌」，抽取 第 " + (currentIndex + 1) + " 張牌\n【" + currentMeaning + "】");
            btnDrawCard.setEnabled(true);
            btnGoReport.setEnabled(false);
        } else {
            tvDrawPrompt.setText("🎉 全牌陣 " + positions.size() + " 張卡牌已全數抽完並即刻鎖定！");
            btnDrawCard.setEnabled(false);
            btnGoReport.setEnabled(true);
        }
    }
}
