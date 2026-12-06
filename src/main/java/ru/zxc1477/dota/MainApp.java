package ru.zxc1477.dota;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.zxc1477.dota.model.PlayerStats;
import ru.zxc1477.dota.service.OpenDotaService;

public class MainApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(MainApp.class);
    private final OpenDotaService apiService = new OpenDotaService();

    private TextField inputField;
    private Button checkButton;
    private ProgressIndicator spinner;

    private VBox errorBanner;
    private Label errorLabel;

    private Label totalGamesValue;
    private Label totalWinrateValue;
    private Label recentWinrateValue;
    private Label recentDeltaLabel;
    private Label maxBreakValue;
    private Label maxBreakDateLabel;
    private Label heroesValue;
    private Label recentHeroesValue;

    private VBox verdictCard;
    private Label verdictTitle;
    private Label verdictText;
    private Label statusLabel;

    @Override
    public void start(Stage primaryStage) {
        log.info("Запуск приложения Dota 2 Account Checker");
        primaryStage.setTitle("Dota 2 Account Checker");
        primaryStage.setMinWidth(540);
        primaryStage.setMinHeight(560);

        VBox root = new VBox(16);
        root.setPadding(new Insets(22));
        root.getStyleClass().add("root");

        // Header
        HBox header = buildHeader();

        // Search box
        HBox searchBox = buildSearchBox();

        // Error banner (hidden by default)
        errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.getStyleClass().add("error-text");
        errorBanner = new VBox(errorLabel);
        errorBanner.getStyleClass().add("error-banner");
        setVisibleManaged(errorBanner, false);

        // Stats grid (2x2)
        GridPane statsGrid = buildStatsGrid();

        // Heroes grid (1x2: all time & last 50 matches)
        GridPane heroesGrid = buildHeroesGrid();

        // Verdict card
        verdictTitle = new Label("Ожидание проверки");
        verdictTitle.getStyleClass().add("stat-label");
        verdictText = new Label("Введите ссылку на профиль Dotabuff, OpenDota или Steam32 ID, чтобы проанализировать аккаунт.");
        verdictText.setWrapText(true);
        verdictText.getStyleClass().add("stat-sub");
        verdictText.setStyle("-fx-font-size: 12px; -fx-text-fill: #c9d1d9;");
        verdictCard = new VBox(6, verdictTitle, verdictText);
        verdictCard.getStyleClass().add("stat-card");

        // Footer
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        statusLabel = new Label("Готов к работе • OpenDota API");
        statusLabel.getStyleClass().add("footer-text");
        HBox footer = new HBox(statusLabel);
        footer.setAlignment(Pos.CENTER_LEFT);

        root.getChildren().addAll(header, searchBox, errorBanner, statsGrid, heroesGrid, verdictCard, spacer, footer);

        Scene scene = new Scene(root, 620, 620);
        var cssUrl = getClass().getResource("/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        } else {
            log.warn("Файл стилей /styles.css не найден");
        }

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private HBox buildHeader() {
        Label badge = new Label("DOTA 2");
        badge.getStyleClass().add("accent-badge");

        Label title = new Label("Account Checker");
        title.getStyleClass().add("header-title");

        HBox titleRow = new HBox(10, badge, title);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subtitle = new Label("Анализ винрейта, любимых героев и перерывов между играми");
        subtitle.getStyleClass().add("header-subtitle");

        VBox headerText = new VBox(4, titleRow, subtitle);
        return new HBox(headerText);
    }

    private HBox buildSearchBox() {
        inputField = new TextField();
        inputField.setPromptText("Ссылка Dotabuff / OpenDota или Steam32 ID (например, 123456789)");
        inputField.getStyleClass().add("search-field");
        inputField.setOnAction(e -> runCheck());
        HBox.setHgrow(inputField, Priority.ALWAYS);

        spinner = new ProgressIndicator();
        spinner.setPrefSize(22, 22);
        setVisibleManaged(spinner, false);

        checkButton = new Button("Проверить");
        checkButton.getStyleClass().add("primary-button");
        checkButton.setOnAction(e -> runCheck());

        HBox searchBox = new HBox(10, inputField, spinner, checkButton);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("search-box");
        return searchBox;
    }

    private GridPane buildStatsGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col1, col2);

        totalGamesValue = new Label("—");
        totalGamesValue.getStyleClass().add("stat-value");
        VBox gamesCard = createCard("ВСЕГО МАТЧЕЙ", totalGamesValue, null);

        totalWinrateValue = new Label("—");
        totalWinrateValue.getStyleClass().add("stat-value");
        VBox totalWrCard = createCard("ОБЩИЙ ВИНРЕЙТ", totalWinrateValue, null);

        recentWinrateValue = new Label("—");
        recentWinrateValue.getStyleClass().add("stat-value");
        recentDeltaLabel = new Label("За последние 20 игр");
        recentDeltaLabel.getStyleClass().add("stat-sub");
        VBox recentWrCard = createCard("НЕДАВНИЙ ВИНРЕЙТ", recentWinrateValue, recentDeltaLabel);

        maxBreakValue = new Label("—");
        maxBreakValue.getStyleClass().add("stat-value");
        maxBreakDateLabel = new Label("Дата окончания перерыва");
        maxBreakDateLabel.getStyleClass().add("stat-sub");
        VBox breakCard = createCard("МАКС. ПЕРЕРЫВ", maxBreakValue, maxBreakDateLabel);

        grid.add(gamesCard, 0, 0);
        grid.add(totalWrCard, 1, 0);
        grid.add(recentWrCard, 0, 1);
        grid.add(breakCard, 1, 1);
        return grid;
    }

    private GridPane buildHeroesGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col1, col2);

        heroesValue = new Label("—");
        heroesValue.setWrapText(true);
        heroesValue.getStyleClass().add("stat-value");
        heroesValue.setStyle("-fx-font-size: 15px;");
        VBox allHeroesCard = createCard("ЛЮБИМЫЕ ГЕРОИ (ВСЕГО)", heroesValue, null);

        recentHeroesValue = new Label("—");
        recentHeroesValue.setWrapText(true);
        recentHeroesValue.getStyleClass().add("stat-value");
        recentHeroesValue.setStyle("-fx-font-size: 15px;");
        VBox recentHeroesCard = createCard("ЗА ПОСЛЕДНИЕ 50 МАТЧЕЙ", recentHeroesValue, null);

        grid.add(allHeroesCard, 0, 0);
        grid.add(recentHeroesCard, 1, 0);
        return grid;
    }

    private VBox createCard(String title, Label valueLabel, Label subLabel) {
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("stat-label");
        VBox card = subLabel == null
                ? new VBox(6, titleLbl, valueLabel)
                : new VBox(6, titleLbl, valueLabel, subLabel);
        card.getStyleClass().add("stat-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private void runCheck() {
        String rawInput = inputField.getText();
        log.info("Пользователь нажал 'Проверить' с вводом: '{}'", rawInput);
        setLoading(true);
        setVisibleManaged(errorBanner, false);
        statusLabel.setText("Загрузка данных из OpenDota...");

        Thread worker = new Thread(() -> {
            try {
                String accountId = apiService.extractAccountId(rawInput);
                PlayerStats stats = apiService.getStats(accountId);
                Platform.runLater(() -> {
                    updateStatsUI(accountId, stats);
                    setLoading(false);
                });
            } catch (Exception ex) {
                log.error("Ошибка при получении статистики для ввода '{}'", rawInput, ex);
                Platform.runLater(() -> {
                    showError(ex.getMessage());
                    setLoading(false);
                });
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    private void updateStatsUI(String accountId, PlayerStats stats) {
        totalGamesValue.setText(String.valueOf(stats.totalGames()));

        totalWinrateValue.setText(String.format("%.2f%%", stats.totalWinrate()));
        applyWinrateStyle(totalWinrateValue, stats.totalWinrate());

        recentWinrateValue.setText(String.format("%.2f%%", stats.recentWinrate()));
        applyWinrateStyle(recentWinrateValue, stats.recentWinrate());

        double delta = stats.recentWinrate() - stats.totalWinrate();
        String sign = delta >= 0 ? "+" : "";
        recentDeltaLabel.setText(String.format("%s%.2f%% к общему винрейту (20 игр)", sign, delta));

        maxBreakValue.setText(stats.maxBreakDays() + " дн.");
        maxBreakDateLabel.setText("Закончился: " + stats.maxBreakDate());

        String heroes = stats.topHeroes().isBlank() ? "Нет данных" : stats.topHeroes();
        heroesValue.setText(heroes);

        String recentHeroes = stats.recentTopHeroes().isBlank() ? "Нет данных" : stats.recentTopHeroes();
        recentHeroesValue.setText(recentHeroes);

        updateVerdict(stats);
        statusLabel.setText("Профиль " + accountId + " успешно загружен");
    }

    private void updateVerdict(PlayerStats stats) {
        verdictCard.getStyleClass().removeAll("stat-card", "verdict-card-ok", "verdict-card-warn");
        boolean longBreak = stats.maxBreakDays() >= 30;
        boolean suddenSpike = (stats.recentWinrate() - stats.totalWinrate()) >= 12.0 && stats.totalGames() >= 50;

        if (longBreak || suddenSpike) {
            verdictCard.getStyleClass().add("verdict-card-warn");
            verdictTitle.setText("ВНИМАНИЕ: ПОДОЗРИТЕЛЬНАЯ АКТИВНОСТЬ");
            StringBuilder reason = new StringBuilder();
            if (longBreak) {
                reason.append("• Зафиксирован долгий перерыв (").append(stats.maxBreakDays()).append(" дн.). ");
            }
            if (suddenSpike) {
                reason.append("• Резкий рост недавнего винрейта относительно общего.");
            }
            verdictText.setText(reason.toString().trim());
        } else {
            verdictCard.getStyleClass().add("verdict-card-ok");
            verdictTitle.setText("ПРОФИЛЬ ВЫГЛЯДИТ СТАБИЛЬНО");
            verdictText.setText("Существенных перерывов (>30 дн.) и аномальных скачков винрейта не обнаружено.");
        }
    }

    private void applyWinrateStyle(Label label, double winrate) {
        label.getStyleClass().removeAll("stat-good", "stat-warn", "stat-bad");
        if (winrate >= 52.0) {
            label.getStyleClass().add("stat-good");
        } else if (winrate >= 48.0) {
            label.getStyleClass().add("stat-warn");
        } else {
            label.getStyleClass().add("stat-bad");
        }
    }

    private void showError(String message) {
        errorLabel.setText("Ошибка: " + (message == null || message.isBlank() ? "Неизвестная ошибка" : message));
        setVisibleManaged(errorBanner, true);
        statusLabel.setText("Ошибка при загрузке профиля");
    }

    private void setLoading(boolean loading) {
        checkButton.setDisable(loading);
        inputField.setDisable(loading);
        setVisibleManaged(spinner, loading);
    }

    private static void setVisibleManaged(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
