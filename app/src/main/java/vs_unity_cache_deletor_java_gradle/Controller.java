package vs_unity_cache_deletor_java_gradle;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Alert.AlertType;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.scene.control.Alert;
import javafx.scene.control.TextArea;

public class Controller {

    private static final String OUTPUT_FILE_PATH = "output.txt"; // 出力ファイルのパス
    
    @FXML
    private Button folderSelect;

    @FXML
    private Button outputTextDisplay;

    @FXML
    private Button listDelete;

    @FXML
    private Button exitApp;

    @FXML
    private CheckBox unityCheck;

    @FXML
    private CheckBox vsCheck;

    @FXML
    void writeFilePathToText(ActionEvent event) {
        // フォルダ選択ダイアログを開く
        DirectoryChooser directoryChooser = new DirectoryChooser(); // フォルダ選択ダイアログのインスタンスを作成
        directoryChooser.setTitle("フォルダを選択");
        Stage stage = (Stage) folderSelect.getScene().getWindow(); // 現在のウィンドウを取得

        // 選択されたフォルダのパスを取得
        File selectDirectory = directoryChooser.showDialog(stage);
        if (selectDirectory == null) {
            // フォルダが選択されなかった場合の処理
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("フォルダ選択エラー");
            alert.setHeaderText("フォルダが選択されていません");
            alert.setContentText("フォルダを選択してください。");
            alert.showAndWait();
            return; // 処理を中断
        }

        String folderPath = selectDirectory.getAbsolutePath(); // 選択されたフォルダのパスを取得
        // System.out.println("選択されたフォルダのパス: " + folderPath); // パスをコンソールに出力
        System.out.println("selected folder path: " + folderPath); // パスをコンソールに出力

        String outputFilePath = OUTPUT_FILE_PATH; // 出力ファイルのパスを設定

        boolean isVsChecked = vsCheck.isSelected(); // Visual Studioのチェックボックスの状態を取得
        boolean isUnityChecked = unityCheck.isSelected(); // Unityのチェックボックスの状態を取得

        FileProcessor.writeFilePathToText(folderPath, outputFilePath, isVsChecked, isUnityChecked); // ファイルパスをテキストファイルに書き込む

        Alert alert = new Alert(AlertType.INFORMATION);
        alert.setTitle("処理完了");
        alert.setHeaderText("ファイルパスの書き込みが完了しました");
        alert.setContentText("ファイルパスの書き込みが完了しました。\n" +
                            "出力先: " + outputFilePath);
        alert.showAndWait(); // アラートを表示
    }

    @FXML
    void displayTextFile(ActionEvent event) {
        // 出力ファイルのパスを指定
        String outputFilePath = OUTPUT_FILE_PATH; // 出力ファイルのパスを設定
        Path path = Paths.get(outputFilePath); // パスを取得

        // ファイルが存在するか確認
        if (!Files.exists(path)) {
            Alert alert = new Alert(AlertType.WARNING);
            alert.setTitle("ファイルエラー");
            alert.setHeaderText("出力ファイルが存在しません");
            alert.setContentText("出力ファイルが見つかりません。先にファイルパスを書き込んでください。");
            alert.showAndWait();
            return; // 処理を中断
        }

        try {
            // ファイルの全内容を文字列として読み込む
            String context = Files.readString(path, StandardCharsets.UTF_8);

            // 内容表示用のAlertを作成
            Alert alert = new Alert(AlertType.INFORMATION);
            alert.setTitle("出力ファイルの内容");
            alert.setHeaderText(outputFilePath + " の内容");

            // スクロール可能にするために`TextArea`を使用
            TextArea textArea = new TextArea(context);
            textArea.setEditable(false); // 編集不可に設定
            textArea.setWrapText(true); // テキストの折り返しを有効にする

            // ダイアログのサイズを設定
            textArea.setMaxWidth(Double.MAX_VALUE);
            textArea.setMaxHeight(Double.MAX_VALUE);
            alert.getDialogPane().setPrefSize(720, 300);

            // ダイアログにTextAreaをセット
            alert.getDialogPane().setContent(textArea);
            alert.showAndWait(); // アラートを表示

        } catch (IOException e) {
            // ファイル読み込みエラーの処理
            e.printStackTrace(); // エラーのスタックトレースを出力
            Alert alert = new Alert(AlertType.ERROR);
            alert.setTitle("ファイル読み込みエラー");
            alert.setHeaderText(outputFilePath + " の読み込みに失敗しました");
            alert.setContentText("ファイルの読み込み中にエラーが発生しました。\n" + e.getMessage());
            alert.showAndWait(); // アラートを表示
        }
    }

    @FXML
    void deleteFilePathFromList(ActionEvent event) {
        // 出力ファイルのパスを指定
        String outputFilePath = OUTPUT_FILE_PATH; // 出力ファイルのパスを
        Path path = Paths.get(outputFilePath); // パスを取得

        // ファイルが存在するか確認
        if (!Files.exists(path)) {
            Alert alert = new Alert(AlertType.WARNING);
            alert.setTitle("ファイルエラー");
            alert.setHeaderText("出力ファイルが存在しません");
            alert.setContentText("出力ファイルが見つかりません。先にファイルパスを書き込んでください。");
            alert.showAndWait();
            return; // 処理を中断
        }

        FileProcessor.deleteFilesPathFromList(outputFilePath);
    }

    @FXML
    void destroy(ActionEvent event) {
        // アプリケーションを終了
        Stage stage = (Stage) exitApp.getScene().getWindow(); // 現在のウィンドウを取得
        stage.close(); // ウィンドウを閉じる

    }

}
