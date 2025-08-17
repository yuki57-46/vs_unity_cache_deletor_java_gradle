package vs_unity_cache_deletor_java_gradle;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

public class FileProcessor {

    // --- 定数定義 ---
    private static final Set<String> VS_TARGET_FILES = Set.of("Browse.VC.db", "Solution.VC.db");
    private static final Set<String> VS_TARGET_DIRS = Set.of("ipch");
    private static final Set<String> VS_CLEAN_TARGET_DIR = Set.of(".vs");

    private static final Set<String> UNITY_TARGET_DIRS = Set.of("Library", "Temp", "Obj", "Build", "Builds", "Logs", "UserSettings", ".gradle");
    private static final Set<String> UNITY_TARGET_FILES_PATTERNS = Set.of(".csproj", ".sln");

    private static final Set<String> DEFAULT_IGNORE_DIRS = Set.of("XR", "Unity/Hub");

    /**
     * 指定されたディレクトリを探索し、対象となるファイル/フォルダのパスをテキストファイルに書き込みます。
     */
    public static void writeFilePathToText(String directoryPath, String outputFilePath, boolean isVsChecked, boolean isUnityChecked) {
        if (directoryPath == null || directoryPath.isEmpty()) {
            System.err.println("無効なフォルダパスです: " + directoryPath);
            return;
        }
        
        // 計測
        long startTime = System.currentTimeMillis();

        Set<String> foundPaths = new HashSet<>();
        Path startDir = Paths.get(directoryPath);

        // 堅牢な再帰的ファイル探索を開始
        walkAndFind(startDir, foundPaths, isVsChecked, isUnityChecked);

        List<String> sortedPaths = new ArrayList<>(foundPaths);
        sortPathsByHierarchy(sortedPaths);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputFilePath))) {
            for (String path : sortedPaths) {
                writer.write(path);
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        // 計測終了
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        System.out.println("file processing completed in " + duration + " ms");
    }

    /**
     * ファイルとディレクトリを再帰的に探索するメインのメソッド。
     */
    private static void walkAndFind(Path root, Set<String> foundPaths, boolean isVsChecked, boolean isUnityChecked) {
          if (root == null || !Files.exists(root) || Files.isSymbolicLink(root)) {
            return; // 無効なパスやシンボリックリンクは無視
          }

        // Files.walkFileTreeを使用して、効率の良い再帰的探索を行う
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {

                /**
                 * ディレクトリのだった場合の処理。
                 * @param dir ディレクトリのパス
                 * @param attrs ディレクトリの属性
                 * @return FileVisitResult.CONTINUE でサブディレクトリの探索を続ける
                 */
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    // デバッグ用出力
                    //System.out.println("Current path: " + dir.toAbsolutePath());


                    // Unityプロジェクトの判定
                    if (isUnityChecked && isUnityProject(dir.toFile())) {
                        walkInsideUnityProject(dir.toFile(), foundPaths);
                    }

                    // VSキャッシュの判定
                    String dirName = (dir.getFileName() != null) ? dir.getFileName().toString() : dir.toString();
                    if (isVsChecked) { // VS_CLEAN_TARGET_DIR モード
                        if (VS_CLEAN_TARGET_DIR.contains(dirName)) {
                            foundPaths.add(dir.toAbsolutePath().toString());
                        }
                    } else { // 通常のVSキャッシュファイル検索モード
                        if (VS_TARGET_DIRS.contains(dirName)) {
                            foundPaths.add(dir.toAbsolutePath().toString());
                        }
                    }

                    return FileVisitResult.CONTINUE; // サブディレクトリの探索を続ける
                }

                /**
                 * ファイルだった場合の処理。
                 * @param file ファイルのパス
                 * @param attrs ファイルの属性
                 * @return FileVisitResult.CONTINUE で次のファイルへ進む
                 */
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    // 特定のファイルパターンにマッチする場合、パスを追加
                    if (!isVsChecked && VS_TARGET_FILES.contains(file.getFileName().toString())) {
                        foundPaths.add(file.toAbsolutePath().toString());
                    }
                    return FileVisitResult.CONTINUE; // 次のファイルへ進む
                }

                /**
                 * ファイルの訪問に失敗した場合の処理。
                 * アクセス権限などのエラーは無視して続行します。
                 * @param file ファイルのパス
                 * @param exc 発生した例外
                 * @return FileVisitResult.CONTINUE で探索を続ける
                 */
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    // アクセス権限などのエラー → 無視して続行
                    // AccessDeniedExceptionは無視する
                    if (exc instanceof AccessDeniedException) {
                        return FileVisitResult.CONTINUE;
                    }
                    System.err.println("Failed: " + file + " (" + exc + ")");
                    return FileVisitResult.CONTINUE;
                }

            });

        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    /**
     * Unityプロジェクトかどうかを判定します。
     */
    private static boolean isUnityProject(File directory) {
        if (directory == null || !directory.isDirectory()) return false;
        return new File(directory, "ProjectSettings/ProjectVersion.txt").exists() &&
               new File(directory, "Packages/manifest.json").exists();
    }

    /**
     * Unityプロジェクトのルート内を探索し、キャッシュファイルやフォルダを見つけます。
     */
    private static void walkInsideUnityProject(File projectRoot, Set<String> foundPaths) {

        try {
            Files.walkFileTree(projectRoot.toPath(), new SimpleFileVisitor<>() {

                /**
                 * ディレクトリの訪問時の処理。
                 * @param dir ディレクトリのパス
                 * @param attrs ディレクトリの属性
                 * @return FileVisitResult.CONTINUE でサブディレクトリの探索を続ける
                 */
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    String dirName = (dir.getFileName() != null) ? dir.getFileName().toString() : dir.toString();

                    if (DEFAULT_IGNORE_DIRS.contains(dirName) || dir.toString().contains("Unity/Hub") || dir.toString().contains("XR/Temp")) {
                        return FileVisitResult.SKIP_SUBTREE; // 除外ディレクトリは探索しない
                    }

                    // 対象ディレクトリの追加
                    if (UNITY_TARGET_DIRS.contains(dirName)) {
                        foundPaths.add(dir.toAbsolutePath().toString());
                        return FileVisitResult.SKIP_SUBTREE; // 中身は探索しない
                    }

                    return FileVisitResult.CONTINUE; // サブディレクトリの探索を続ける
                }

                /**
                 * ファイルの訪問時の処理。
                 * @param file ファイルのパス
                 * @param attrs ファイルの属性
                 * @return FileVisitResult.CONTINUE で次のファイルへ進む
                 */
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String fileName = file.getFileName().toString();
                    for (String pattern : UNITY_TARGET_FILES_PATTERNS) {
                        if (fileName.endsWith(pattern)) {
                            foundPaths.add(file.toAbsolutePath().toString());
                            break; // 一つでもマッチすれば追加
                        }
                    }

                    return FileVisitResult.CONTINUE; // 次のファイルへ進む
                }

                /**
                 * ファイルの訪問に失敗した場合の処理。
                 * アクセス権限などのエラーは無視して続行します。
                 * @param file ファイルのパス
                 * @param exc 発生した例外
                 * @return FileVisitResult.CONTINUE で探索を続ける
                 */
                @Override
                public FileVisitResult visitFileFailed(Path file, IOException exc) {
                    return FileVisitResult.CONTINUE; // 無視
                }
            });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /**
     * Pythonのソートロジックを再現したカスタムソート
     */
    private static void sortPathsByHierarchy(List<String> paths) {
        paths.sort((path1, path2) -> {
            File file1 = new File(path1);
            File file2 = new File(path2);

            // isDirectory()でディレクトリ=0, ファイル=1 として比較
            int type1 = file1.isDirectory() ? 0 : 1;
            int type2 = file2.isDirectory() ? 0 : 1;
            // ディレクトリが先、ファイルが後になるように並べる
            int typeCompare = Integer.compare(type1, type2);
            if (typeCompare != 0) return typeCompare;

            // ディレクトリの深さを比較
            // パスをスラッシュで分割して深さを計算
            int depth1 = path1.split("[/\\\\]").length;
            int depth2 = path2.split("[/\\\\]").length;
            // 階層が浅いほうが先に来るように
            int depthCompare = Integer.compare(depth1, depth2);
            if (depthCompare != 0) return depthCompare;

            // 拡張子を比較
            String ext1 = getExtension(path1);
            String ext2 = getExtension(path2);
            // 拡張子の文字順で比較
            int extCompare = ext1.compareTo(ext2);
            if (extCompare != 0) return extCompare;


            return path1.compareToIgnoreCase(path2);
        });
    }

    /**
     * ファイルパスから拡張子を取得するヘルパーメソッド
     */
    private static String getExtension(String fileName) {
        int lastIndexOf = fileName.lastIndexOf(".");
        if (lastIndexOf == -1 || lastIndexOf == 0) {
            return "";
        }
        return fileName.substring(lastIndexOf).toLowerCase();
    }


    public static void deleteFilesPathFromList(String outputFile) {
        Path outputPath = getOutputPath(outputFile);

        if (Files.exists(outputPath) && Files.isRegularFile(outputPath)) {
            try (BufferedReader reader = Files.newBufferedReader(outputPath)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    Path target = Paths.get(line.trim());
                    try {
                        if (Files.isRegularFile(target)) {
                            Files.delete(target);
                        } else if (Files.isDirectory(target)) {
                            deleteDirectoryRecursively(target);
                        }
                    } catch (IOException e) {
                        showError("エラー", "以下のファイルまたはディレクトリを削除できませんでした:\n" + target);
                    }
                }
            } catch (IOException e) {
                showError("エラー", "ファイルの読み込みに失敗しました:\n" + outputFile);
                return;
            }

            showInfo("完了", "削除しました");

            // txtファイル自体の削除の確認
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION, "txtファイルを削除しますか？", ButtonType.YES, ButtonType.NO);
            confirmAlert.setHeaderText("確認");
            Optional<ButtonType> result = confirmAlert.showAndWait();

            if (result.isPresent() && result.get() == ButtonType.YES) {
                try {
                    Files.delete(outputPath);
                    showInfo("完了", "削除しました");
                } catch (IOException e) {
                    showError("エラー", "txtファイルの削除に失敗しました:\n" + outputFile);
                }
            } else {
                showInfo("完了", "削除しませんでした");
            }
        } else {
            showError("エラー", "output.txtが存在しません");
        }
    }

    private static Path getOutputPath(String outputFile) {
        Path outputPath = getPath(outputFile);
        return outputPath;
    }

    private static Path getPath(String outputFile) {
        Path outputPath = Paths.get(outputFile);
        return outputPath;
    }

    private static void deleteDirectoryRecursively(Path dir) throws IOException {
        if (Files.exists(dir)) {

            Files.walk(dir)
                    .sorted((a,b) -> b.compareTo(a)) // 子→親の順で削除
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        }
    }

    private static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText(title);
        alert.showAndWait();
    }
}
