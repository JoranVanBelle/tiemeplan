package io.joranvanbelle.tiemeplan.app;

import io.joranvanbelle.tiemeplan.service.AppState;
import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.ScenarioPersistenceService;
import io.joranvanbelle.tiemeplan.service.ThemeService;
import io.joranvanbelle.tiemeplan.service.converters.LanguageStringConverter;
import io.joranvanbelle.tiemeplan.service.export.ExportService;
import io.joranvanbelle.tiemeplan.service.export.ExportTheme;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.navigation.NavigationService;
import io.joranvanbelle.tiemeplan.ui.navigation.Screen;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;

public class TiemeplanApp extends Application {

    private final ThemeService themeService = new ThemeService();
    private final LanguageService languageService = new LanguageService();
    private NavigationService navigationService;
    private final ScenarioViewModel scenarioViewModel = AppState.getInstance().getScenarioViewModel();

    @Override
    public void start(Stage stage) {
        languageService.initialize();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        BorderPane contentPane = new BorderPane();
        contentPane.getStyleClass().add("content-pane");
        navigationService = new NavigationService(contentPane);
        ScreenFactory screenFactory = new ScreenFactory(navigationService, scenarioViewModel,
                AppState.getInstance()::getLastResult, AppState.getInstance()::setLastResult,
                AppState.getInstance().getSolverService(), new ExportService(), new ScenarioPersistenceService(),
                () -> themeService.getCurrentTheme() == ThemeService.Theme.DARK ? ExportTheme.DARK
                        : ExportTheme.LIGHT,
                getHostServices()::showDocument,
                languageService);
        screenFactory.createProviders().forEach(navigationService::register);

        root.setCenter(contentPane);

        ToolBar toolBar = new ToolBar();
        toolBar.getStyleClass().add("toolbar");
        toolBar.setPadding(new Insets(6, 12, 6, 12));

        Label appTitle = new InfoLabel("Tiemeplan");
        appTitle.getStyleClass().add("app-title");
        toolBar.getItems().add(appTitle);

        ToggleGroup navigationGroup = new ToggleGroup();
        var navigationButtons = new java.util.EnumMap<Screen, ToggleButton>(Screen.class);
        ToggleButton defaultButton = null;
        for (Screen screen : Screen.values()) {
            ToggleButton button = new ToggleButton();
            button.textProperty().bind(languageService.text(screen.getTitle()));
            button.getStyleClass().add("nav-button");
            button.setToggleGroup(navigationGroup);
            navigationButtons.put(screen, button);
            button.setAccessibleText("Open " + screen.getTitle());
            button.setOnAction(_ -> {
                navigationService.navigateTo(screen);
            });
            toolBar.getItems().add(button);
            if (screen == Screen.SETUP) {
                defaultButton = button;
            }
        }
        navigationService.setScreenChangeListener(screen -> {
            ToggleButton activeButton = navigationButtons.get(screen);
            if (activeButton != null) {
                activeButton.setSelected(true);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ComboBox<LanguageService.Language> languageSelector = new ComboBox<>();
        languageSelector.getItems().setAll(LanguageService.Language.values());
        languageSelector.setConverter(new LanguageStringConverter(languageSelector, languageService));
        languageSelector.setValue(languageService.currentLanguage());
        languageSelector.accessibleTextProperty().bind(languageService.text("navbar.language"));
        var tooltip = new Tooltip();
        tooltip.textProperty().bind(languageService.text("navbar.language"));
        languageSelector.setTooltip(tooltip);
        languageSelector.getStyleClass().add("language-selector");
        languageSelector.valueProperty().addListener((_, _, language) -> {
            if (language != null && language != languageService.currentLanguage()) {
                languageService.apply(language);
            }
        });

        Button themeToggle = new Button();
        themeToggle.textProperty().bind(languageService.text("navbar.theme"));
        themeToggle.getStyleClass().addAll("nav-button", "theme-toggle");

        toolBar.getItems().addAll(spacer, languageSelector, themeToggle);
        root.setTop(toolBar);

        Scene scene = new Scene(root, 1200, 800);
        themeService.initialize(scene);
        themeToggle.setOnAction(_ -> themeService.toggleTheme());

        stage.setTitle("Tiemeplan");
        stage.getIcons().add(loadAppIcon());
        stage.setMinWidth(1000);
        stage.setMinHeight(700);
        stage.setScene(scene);
        stage.show();

        if (defaultButton != null) {
            defaultButton.setSelected(true);
        }
        navigationService.navigateTo(Screen.SETUP);
    }

    private Image loadAppIcon() {
        var iconUrl = TiemeplanApp.class.getResource("/packaging/icon.png");
        return iconUrl == null ? createFallbackIcon() : new Image(iconUrl.toExternalForm());
    }

    private Image createFallbackIcon() {
        int size = 64;
        int background = 0xff315f88;
        int foreground = 0xffffffff;
        WritableImage icon = new WritableImage(size, size);
        PixelWriter pixels = icon.getPixelWriter();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean isT = (y >= 16 && y < 24 && x >= 14 && x < 50)
                        || (y >= 24 && y < 49 && x >= 28 && x < 36);
                pixels.setArgb(x, y, isT ? foreground : background);
            }
        }
        return icon;
    }
}
