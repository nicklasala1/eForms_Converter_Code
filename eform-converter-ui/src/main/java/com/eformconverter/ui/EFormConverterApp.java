package com.eformconverter.ui;

import com.eformconverter.ui.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class EFormConverterApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        MainView mainView = new MainView();
        Scene scene = new Scene(mainView.getRoot(), 1200, 800);

        String css = getClass().getResource("/css/app.css").toExternalForm();
        scene.getStylesheets().add(css);

        primaryStage.setTitle("eForms to PDF Converter");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.show();
    }
}
