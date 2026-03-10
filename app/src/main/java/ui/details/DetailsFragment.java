package ui.details;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;

import database.CountryNote;

import com.example.countryexplorerd.MainActivity;
import com.example.countryexplorerd.R;
import com.example.countryexplorerd.viewmodel.CountryViewModel;
import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class DetailsFragment extends Fragment {

    private String countryName;
    private String countryRegion;
    private EditText etNote;
    private MaterialButton btnVisited;
    private CountryViewModel viewModel;
    private boolean isVisited = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_details, container, false);

        viewModel = new ViewModelProvider(requireActivity()).get(CountryViewModel.class);

        ImageButton btnBack = view.findViewById(R.id.btnBackDetails);
        TextView tvFlag = view.findViewById(R.id.details_flag);
        TextView tvName = view.findViewById(R.id.details_name);
        TextView tvCapital = view.findViewById(R.id.details_capital);
        TextView tvCurrency = view.findViewById(R.id.details_currency);
        TextView tvLanguage = view.findViewById(R.id.details_language);
        TextView tvInfo = view.findViewById(R.id.details_info);

        MaterialButton btnMap = view.findViewById(R.id.btnOpenMap);
        MaterialButton btnShare = view.findViewById(R.id.btnShare);
        btnVisited = view.findViewById(R.id.btnVisited);

        etNote = view.findViewById(R.id.etCountryNote);
        etNote.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        etNote.setRawInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        MaterialButton btnSaveNote = view.findViewById(R.id.btnSaveNote);
        MaterialButton btnDeleteNote = view.findViewById(R.id.btnDeleteNote);

        if (getArguments() != null) {
            countryName = getArguments().getString("country_name", "");
            countryRegion = getArguments().getString("country_region", "");
            String capital = getArguments().getString("country_capital", "");

            tvName.setText(countryName);
            tvFlag.setText(getArguments().getString("country_flag", "🏳️"));
            tvCapital.setText(capital);
            tvCurrency.setText(getArguments().getString("country_currency", "Не указана"));
            tvLanguage.setText(getArguments().getString("country_language", "Не указан"));
            tvInfo.setText(getArguments().getString("country_info", "Описание скоро появится..."));

            // Загружаем фотографии
            LinearLayout photosContainer = view.findViewById(R.id.photosContainer);
            HorizontalScrollView photosScrollView = view.findViewById(R.id.photosScrollView);
            TextView tvPhotosTitle = view.findViewById(R.id.tvPhotosTitle);
            loadPhotos(photosContainer, photosScrollView, tvPhotosTitle, countryName);

            loadNote();
            checkVisited();

            if (btnMap != null) {
                btnMap.setOnClickListener(v -> {
                    try {
                        Uri mapUri = Uri.parse("geo:0,0?q=" + Uri.encode(countryName + " " + capital));
                        Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
                        startActivity(mapIntent);
                    } catch (Exception e) {
                        Toast.makeText(getContext(), "Приложение Карт не найдено", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            if (btnShare != null) {
                btnShare.setOnClickListener(v -> {
                    String info = getArguments().getString("country_info", "");
                    String shareText = "Страна: " + countryName + "\nИнфо: " + info;
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.setType("text/plain");
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                    startActivity(Intent.createChooser(sendIntent, "Поделиться"));
                });
            }

            if (btnVisited != null) {
                btnVisited.setOnClickListener(v -> toggleVisited());
            }

            if (btnSaveNote != null) {
                btnSaveNote.setOnClickListener(v -> saveNote());
            }

            if (btnDeleteNote != null) {
                btnDeleteNote.setOnClickListener(v -> deleteNote());
            }
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        }

        return view;
    }

    private void loadPhotos(LinearLayout container, HorizontalScrollView scrollView, TextView title, String name) {
        try {
            InputStream is = requireContext().getAssets().open("photos.json");
            byte[] buffer = new byte[is.available()];
            is.read(buffer);
            is.close();
            String json = new String(buffer, StandardCharsets.UTF_8);

            JSONObject root = new JSONObject(json);
            if (!root.has(name)) return;

            JSONArray photos = root.getJSONObject(name).getJSONArray("photos");

            // Считаем непустые ссылки
            int validCount = 0;
            for (int i = 0; i < photos.length(); i++) {
                if (!photos.getString(i).isEmpty()) validCount++;
            }
            if (validCount == 0) return;

            title.setVisibility(View.VISIBLE);
            scrollView.setVisibility(View.VISIBLE);

            float density = getResources().getDisplayMetrics().density;
            int cardWidth  = (int) (260 * density);
            int cardHeight = (int) (170 * density);
            int marginBetween = (int) (12 * density);
            int cornerRadius  = (int) (16 * density);

            boolean isFirst = true;
            for (int i = 0; i < photos.length(); i++) {
                String url = photos.getString(i);
                if (url.isEmpty()) continue;

                // Карточка с тенью
                androidx.cardview.widget.CardView card = new androidx.cardview.widget.CardView(requireContext());
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(cardWidth, cardHeight);
                if (!isFirst) cardParams.setMarginStart(marginBetween);
                card.setLayoutParams(cardParams);
                card.setRadius(cornerRadius);
                card.setCardElevation(6 * density);
                card.setUseCompatPadding(false);

                // Фото внутри карточки
                ImageView img = new ImageView(requireContext());
                img.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.MATCH_PARENT));
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);

                card.addView(img);
                container.addView(card);

                Glide.with(this)
                        .load(url)
                        .placeholder(android.R.color.darker_gray)
                        .error(android.R.color.darker_gray)
                        .centerCrop()
                        .into(img);

                isFirst = false;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void checkVisited() {
        new Thread(() -> {
            isVisited = viewModel.isVisited(countryName);
            if (getActivity() != null) {
                getActivity().runOnUiThread(this::updateVisitedButton);
            }
        }).start();
    }

    private void updateVisitedButton() {
        if (btnVisited == null) return;
        if (isVisited) {
            btnVisited.setText("✅ Посещено!");
            btnVisited.setBackgroundColor(0xFF10B981);
        } else {
            btnVisited.setText("✈️ Отметить как посещённую");
            btnVisited.setBackgroundColor(0xFF6366F1);
        }
    }

    private void toggleVisited() {
        if (isVisited) {
            viewModel.removeVisited(countryName);
            isVisited = false;
            Toast.makeText(getContext(), "Убрано из посещённых", Toast.LENGTH_SHORT).show();
        } else {
            viewModel.addVisited(countryName, countryRegion);
            isVisited = true;
            Toast.makeText(getContext(), "✈️ Добавлено в путешествия!", Toast.LENGTH_SHORT).show();
        }
        updateVisitedButton();
    }

    private void loadNote() {
        new Thread(() -> {
            CountryNote note = MainActivity.db.noteDao().getNoteByCountry(countryName);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (note != null && etNote != null) {
                        etNote.setText(note.getNoteText());
                        etNote.setHint("Редактировать заметку...");
                    } else if (etNote != null) {
                        etNote.setHint("Добавьте свою заметку о стране...");
                    }
                });
            }
        }).start();
    }

    private void saveNote() {
        if (etNote == null) return;
        String noteText = etNote.getText().toString().trim();
        if (noteText.isEmpty()) {
            Toast.makeText(getContext(), "Заметка пустая", Toast.LENGTH_SHORT).show();
            return;
        }
        new Thread(() -> {
            CountryNote note = new CountryNote(countryName, noteText);
            MainActivity.db.noteDao().insert(note);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() ->
                        Toast.makeText(getContext(), "Заметка сохранена ✓", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void deleteNote() {
        new Thread(() -> {
            MainActivity.db.noteDao().deleteByCountry(countryName);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (etNote != null) {
                        etNote.setText("");
                        etNote.setHint("Добавьте свою заметку о стране...");
                    }
                    Toast.makeText(getContext(), "Заметка удалена", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}