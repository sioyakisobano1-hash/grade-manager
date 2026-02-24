package com.grademanager;

import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.*;

import java.util.*;

public class MainApp extends Application {

    private final Student me = new Student("自分");
    private final Map<String, Integer> subjectTotalDays = new LinkedHashMap<>();
    private final Map<String, VBox>    cardMap          = new LinkedHashMap<>();

    private FlowPane cardPane;
    private Label    summaryLabel;
    private Label    nameLabel;

    @Override
    public void start(Stage stage) {
        stage.setTitle("📖 成績手帳");

        subjectTotalDays.put("数学", 20);
        subjectTotalDays.put("英語", 18);
        subjectTotalDays.put("国語", 20);
        subjectTotalDays.put("理科", 16);
        subjectTotalDays.put("社会", 15);
        subjectTotalDays.forEach((s, d) -> me.getOrCreateRecord(s, d));

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f0f4f8;");
        root.setTop(buildHeader());
        root.setCenter(buildCenter());

        stage.setScene(new Scene(root, 960, 680));
        stage.setMinWidth(680);
        stage.setMinHeight(520);
        stage.show();
        rebuildCards();
        refreshSummary();
    }

    // ══════════════════════════════════════════════════════
    //  Header
    // ══════════════════════════════════════════════════════

    private Node buildHeader() {
        HBox box = new HBox(12);
        box.setPadding(new Insets(14, 20, 14, 20));
        box.setStyle("-fx-background-color: #1a252f;");
        box.setAlignment(Pos.CENTER_LEFT);

        Text icon = new Text("📖");
        icon.setFont(Font.font(26));
        icon.setFill(Color.WHITE);

        VBox titles = new VBox(2);
        Text title = new Text("成績手帳");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        title.setFill(Color.WHITE);

        nameLabel = new Label("👤 " + me.getName());
        nameLabel.setStyle("-fx-font-size:12; -fx-text-fill:#aab7c4; -fx-cursor:hand;");
        nameLabel.setOnMouseClicked(e -> {
            TextInputDialog d = new TextInputDialog(me.getName());
            d.setTitle("名前の変更"); d.setHeaderText(null); d.setContentText("名前:");
            d.showAndWait().filter(n -> !n.trim().isEmpty()).ifPresent(n -> {
                me.setName(n.trim());
                nameLabel.setText("👤 " + me.getName());
            });
        });
        titles.getChildren().addAll(title, nameLabel);

        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(right, Priority.ALWAYS);
        Button addBtn    = hBtn("＋ 科目追加", "#27ae60");
        Button manageBtn = hBtn("⚙ 科目管理",  "#e67e22");
        addBtn.setOnAction(e    -> showAddSubjectDialog());
        manageBtn.setOnAction(e -> showSubjectManagerDialog());
        right.getChildren().addAll(addBtn, manageBtn);

        box.getChildren().addAll(icon, titles, right);
        return box;
    }

    // ══════════════════════════════════════════════════════
    //  Center
    // ══════════════════════════════════════════════════════

    private Node buildCenter() {
        VBox box = new VBox(0);

        HBox summaryBar = new HBox();
        summaryBar.setPadding(new Insets(10, 20, 10, 20));
        summaryBar.setStyle("-fx-background-color: #2c3e50;");
        summaryBar.setAlignment(Pos.CENTER_LEFT);
        summaryLabel = new Label();
        summaryLabel.setStyle("-fx-font-size:13; -fx-text-fill:white;");

        HBox legend = new HBox(12);
        legend.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(legend, Priority.ALWAYS);
        for (String[] g : new String[][]{{"秀","#8e44ad"},{"優","#27ae60"},{"良","#2980b9"},
                                          {"可","#f39c12"},{"不可","#e74c3c"},{"未確定","#95a5a6"}}) {
            Label l = new Label(g[0]);
            l.setStyle("-fx-font-weight:bold; -fx-font-size:12; -fx-text-fill:" + g[1] + ";");
            legend.getChildren().add(l);
        }
        summaryBar.getChildren().addAll(summaryLabel, legend);

        cardPane = new FlowPane(16, 16);
        cardPane.setPadding(new Insets(20));

        ScrollPane scroll = new ScrollPane(cardPane);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color:transparent; -fx-background:#f0f4f8;");

        Label hint = new Label("💡 授業日ごとに「出席」か「欠席」を記録 ／ 全授業終了後にテスト点を入力");
        hint.setMaxWidth(Double.MAX_VALUE);
        hint.setStyle("-fx-background-color:#ecf0f1; -fx-font-size:11; -fx-text-fill:#7f8c8d; -fx-padding:6 16;");

        box.getChildren().addAll(summaryBar, scroll, hint);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return box;
    }

    // ══════════════════════════════════════════════════════
    //  Cards
    // ══════════════════════════════════════════════════════

    private void rebuildCards() {
        cardPane.getChildren().clear();
        cardMap.clear();
        for (String s : subjectTotalDays.keySet()) {
            VBox card = buildCard(s);
            cardMap.put(s, card);
            cardPane.getChildren().add(card);
        }
    }

    private void refreshCard(String subject) {
        VBox newCard = buildCard(subject);
        cardMap.put(subject, newCard);
        List<String> keys = new ArrayList<>(subjectTotalDays.keySet());
        int idx = keys.indexOf(subject);
        if (idx >= 0 && idx < cardPane.getChildren().size())
            cardPane.getChildren().set(idx, newCard);
        refreshSummary();
    }

    private VBox buildCard(String subject) {
        Student.SubjectRecord r = me.getOrCreateRecord(subject, subjectTotalDays.getOrDefault(subject, 0));
        int total    = r.totalDays;
        boolean done = r.isCourseComplete();   // 全授業終了フラグ

        String gradeText  = r.gradeLabel();
        String gradeColor = gradeColor(gradeText);

        // ── カード外枠 ──
        VBox card = new VBox(0);
        card.setPrefWidth(240); card.setMinWidth(220);
        card.setStyle("""
            -fx-background-color: white;
            -fx-border-color: #dce1e7;
            -fx-border-radius: 10;
            -fx-background-radius: 10;
            -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 6, 0, 0, 2);
            """);

        // カラーバー
        Pane colorBar = new Pane();
        colorBar.setPrefHeight(7);
        colorBar.setStyle("-fx-background-color:" + gradeColor + "; -fx-background-radius:10 10 0 0;");

        // ── タイトル行 ──
        HBox titleRow = new HBox(8);
        titleRow.setPadding(new Insets(13, 14, 7, 14));
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label subjectLbl = new Label(subject);
        subjectLbl.setStyle("-fx-font-size:17; -fx-font-weight:bold; -fx-text-fill:#2c3e50;");
        HBox.setHgrow(subjectLbl, Priority.ALWAYS);

        // 終了バッジ
        if (done) {
            Label doneBadge = new Label("授業終了");
            doneBadge.setStyle("-fx-font-size:10; -fx-text-fill:#7f8c8d; " +
                    "-fx-background-color:#ecf0f1; -fx-background-radius:4; -fx-padding:2 6;");
            titleRow.getChildren().add(doneBadge);
        }

        Label gradeBadge = new Label(gradeText);
        gradeBadge.setStyle("-fx-font-size:14; -fx-font-weight:bold; -fx-text-fill:" + gradeColor + "; " +
                "-fx-padding:2 8; -fx-background-color:" + gradeColor + "22; -fx-background-radius:6;");
        titleRow.getChildren().addAll(subjectLbl, gradeBadge);

        card.getChildren().addAll(colorBar, titleRow, new Separator());

        // ── 出席エリア ──
        VBox attArea = new VBox(8);
        attArea.setPadding(new Insets(11, 14, 11, 14));

        // カウント表示
        double rate      = r.attendanceRate() * 100;
        boolean attOk    = r.hasSufficientAttendance();
        boolean attFail  = r.isAttendanceDefinitelyFail();
        String  attColor = attFail ? "#e74c3c" : attOk ? "#27ae60" : "#f39c12";

        // 出席 / 欠席 / 残り
        HBox countRow = new HBox(16);
        countRow.setAlignment(Pos.CENTER_LEFT);
        countRow.getChildren().addAll(
            countBox("出席", r.attendedDays + "回", "#27ae60"),
            countBox("欠席", r.absentDays + "回",   "#e74c3c"),
            countBox("残り", r.remainingDays() + "回", "#7f8c8d")
        );

        // 出席率 + プログレスバー
        HBox rateRow = new HBox(8);
        rateRow.setAlignment(Pos.CENTER_LEFT);
        Label rateLbl = new Label(String.format("出席率  %.0f%%  / %d回", rate, total));
        rateLbl.setStyle("-fx-font-size:12; -fx-font-weight:bold; -fx-text-fill:" + attColor + ";");
        rateRow.getChildren().add(rateLbl);

        StackPane progressBar = buildProgressBar(
                (double) r.attendedDays / Math.max(total, 1),
                (double) r.absentDays/Math.max(total, 1),
                0.8, attColor);

        // あと何回ライン
        int neededMore = Math.max(0, (int) Math.ceil(total * 0.8) - r.attendedDays);
        String subMsg;
        if (attFail)        subMsg = "⛔ 出席不足確定（挽回不可）";
        else if (attOk)     subMsg = "✓ 出席条件クリア";
        else if (done)      subMsg = "⚠ 出席不足（授業終了）";
        else                subMsg = "あと " + neededMore + " 回出席で8割達成";
        Label subLbl = new Label(subMsg);
        subLbl.setStyle("-fx-font-size:11; -fx-text-fill:" + attColor + ";");

        // ── 出席 / 欠席 ボタン ──
        HBox btnRow = new HBox(8);
        btnRow.setAlignment(Pos.CENTER);
        btnRow.setPadding(new Insets(4, 0, 0, 0));

        Button attendBtn = new Button("✚  出席");
        attendBtn.setStyle("-fx-background-color:#27ae60; -fx-text-fill:white; -fx-font-weight:bold; " +
                "-fx-font-size:13; -fx-background-radius:6; -fx-cursor:hand; -fx-padding:7 0;");
        attendBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(attendBtn, Priority.ALWAYS);

        Button absentBtn = new Button("✖  欠席");
        absentBtn.setStyle("-fx-background-color:#e74c3c; -fx-text-fill:white; -fx-font-weight:bold; " +
                "-fx-font-size:13; -fx-background-radius:6; -fx-cursor:hand; -fx-padding:7 0;");
        absentBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(absentBtn, Priority.ALWAYS);

        Button undoBtn = new Button("↩");
        undoBtn.setStyle("-fx-background-color:#ecf0f1; -fx-text-fill:#7f8c8d; " +
                "-fx-font-size:13; -fx-background-radius:6; -fx-cursor:hand; -fx-padding:7 10;");
        undoBtn.setTooltip(new Tooltip("直前の出席/欠席を1つ取り消す"));

        // ボタン有効/無効
        boolean courseFull = r.recordedDays() >= total;
        attendBtn.setDisable(courseFull);
        absentBtn.setDisable(courseFull);
        undoBtn.setDisable(r.recordedDays() <= 0);

        attendBtn.setOnAction(e -> {
            if (r.recordedDays() < total) { r.attendedDays++; refreshCard(subject); }
        });
        absentBtn.setOnAction(e -> {
            if (r.recordedDays() < total) { r.absentDays++;  refreshCard(subject); }
        });
        undoBtn.setOnAction(e -> {
            // 直前の操作を取り消す（欠席が多い方を優先して減らす）
            if (r.absentDays > 0 && r.absentDays >= r.attendedDays - (int)(total * 0.8)) {
                r.absentDays--;
            } else if (r.attendedDays > 0) {
                r.attendedDays--;
            } else if (r.absentDays > 0) {
                r.absentDays--;
            }
            refreshCard(subject);
        });
        for (Button b : new Button[]{attendBtn, absentBtn}) {
            b.setOnMouseEntered(e -> b.setOpacity(0.85));
            b.setOnMouseExited(e  -> b.setOpacity(1.0));
        }

        btnRow.getChildren().addAll(attendBtn, absentBtn, undoBtn);
        attArea.getChildren().addAll(countRow, rateRow, progressBar, subLbl, btnRow);
        card.getChildren().add(attArea);
        card.getChildren().add(new Separator());

        // ── テストエリア ──
        VBox testArea = new VBox(8);
        testArea.setPadding(new Insets(10, 14, 14, 14));

        if (!done) {
            // 授業中 → テスト入力ロック
            Label lockLbl = new Label("🔒 テスト入力は授業終了後に解放");
            lockLbl.setStyle("-fx-font-size:12; -fx-text-fill:#bdc3c7; -fx-padding:4 0;");
            testArea.getChildren().add(lockLbl);
        } else {
            // 授業終了 → テスト入力アンロック
            Label testHeader = new Label("📝 テスト点を入力");
            testHeader.setStyle("-fx-font-size:12; -fx-font-weight:bold; -fx-text-fill:#2c3e50;");

            // 現在のテスト点表示
            String testValStr = r.testScore != null ? String.format("%.0f 点", r.testScore) : "未入力";
            String testValColor = r.testScore != null ? scoreColor(r.testScore) : "#bdc3c7";
            Label testValLbl = new Label(testValStr);
            testValLbl.setStyle("-fx-font-size:15; -fx-font-weight:bold; -fx-text-fill:" + testValColor + ";");

            // 入力フィールド
            HBox inputRow = new HBox(6);
            inputRow.setAlignment(Pos.CENTER_LEFT);
            TextField testField = new TextField(r.testScore != null ? String.format("%.0f", r.testScore) : "");
            testField.setPromptText("0 〜 100");
            testField.setPrefWidth(80);
            testField.setStyle("-fx-font-size:13;");

            Label errLbl = new Label();
            errLbl.setStyle("-fx-font-size:10; -fx-text-fill:#e74c3c;");
            errLbl.setWrapText(true); errLbl.setMaxWidth(140);

            Button saveBtn = new Button("確定");
            saveBtn.setStyle("-fx-background-color:#2980b9; -fx-text-fill:white; -fx-font-weight:bold; " +
                    "-fx-background-radius:5; -fx-cursor:hand; -fx-padding:5 14;");
            saveBtn.setOnMouseEntered(e -> saveBtn.setOpacity(0.85));
            saveBtn.setOnMouseExited(e  -> saveBtn.setOpacity(1.0));

            // バリデーション
            testField.textProperty().addListener((obs, ov, nv) -> {
                String t = nv.trim();
                if (t.isEmpty()) { errLbl.setText(""); saveBtn.setDisable(false); return; }
                try {
                    double v = Double.parseDouble(t);
                    if (v < 0)      { errLbl.setText("0以上を入力してください"); saveBtn.setDisable(true); }
                    else if (v > 100){ errLbl.setText("100を超えています");       saveBtn.setDisable(true); }
                    else             { errLbl.setText(""); saveBtn.setDisable(false); }
                } catch (NumberFormatException ex) { errLbl.setText("数値を入力"); saveBtn.setDisable(true); }
            });

            saveBtn.setOnAction(e -> {
                String t = testField.getText().trim();
                r.testScore = t.isEmpty() ? null : Double.parseDouble(t);
                refreshCard(subject);
            });

            inputRow.getChildren().addAll(testField, new Label("点"), saveBtn);

            // 総合点プレビュー
            Double comp = r.compositeScore();
            VBox resultBox = new VBox(4);
            if (comp != null) {
                HBox compRow = new HBox(8);
                compRow.setAlignment(Pos.CENTER_LEFT);
                Label compTitle = new Label("総合点");
                compTitle.setStyle("-fx-font-size:12; -fx-text-fill:#7f8c8d;");
                Label compVal = new Label(String.format("%.1f 点", comp));
                compVal.setStyle("-fx-font-size:16; -fx-font-weight:bold; -fx-text-fill:" + scoreColor(comp) + ";");
                compRow.getChildren().addAll(compTitle, compVal);
                resultBox.getChildren().add(compRow);
            }

            testArea.getChildren().addAll(testHeader, testValLbl, inputRow, errLbl);
            if (!resultBox.getChildren().isEmpty()) {
                testArea.getChildren().add(new Separator());
                testArea.getChildren().add(resultBox);
            }
        }

        card.getChildren().add(testArea);
        return card;
    }

    // ── プログレスバー ────────────────────────────────────────

    private StackPane buildProgressBar(double progress, double absenceProgress,double threshold, String fillColor) {
        double w = 212.0;

        Pane bg = new Pane();
        bg.setPrefSize(w, 10);
        bg.setStyle("-fx-background-color:#ecf0f1; -fx-background-radius:5;");
        Pane marker = new Pane();
        Pane absence = new Pane();
        StackPane stack = new StackPane();

        stack.getChildren().addAll(bg, absence, marker);
        
        marker.setPrefSize(w, 10);//2,14
        marker.setStyle("-fx-background-color:"+"blue"+"; -fx-background-radius:5;");//#e67e22

        absence.setPrefSize(w,10);
        absence.setStyle("-fx-background-color:"+"red"+"; -fx-background-radius:5;");

        marker.setScaleX(progress);
        marker.setTranslateX(((w-w*progress)/2.0)*(-1));

        absence.setScaleX(absenceProgress);
        absence.setTranslateX(((w-w*absenceProgress)/2.0));
        
        return stack;
    }

    // ── 小さいカウントボックス ────────────────────────────────────────

    private VBox countBox(String label, String value, String color) {
        VBox box = new VBox(2);
        box.setAlignment(Pos.CENTER);
        Label l = new Label(label);
        l.setStyle("-fx-font-size:10; -fx-text-fill:#95a5a6;");
        Label v = new Label(value);
        v.setStyle("-fx-font-size:14; -fx-font-weight:bold; -fx-text-fill:" + color + ";");
        box.getChildren().addAll(l, v);
        return box;
    }

    // ══════════════════════════════════════════════════════
    //  Dialogs
    // ══════════════════════════════════════════════════════

    private void showAddSubjectDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("科目を追加"); dialog.setHeaderText(null);
        ButtonType okType = new ButtonType("追加", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10); grid.setPadding(new Insets(20));
        TextField nameField = new TextField(); nameField.setPromptText("例: 物理");
        TextField daysField = new TextField(); daysField.setPromptText("例: 18");
        Label errLbl = new Label(); errLbl.setStyle("-fx-font-size:11; -fx-text-fill:#e74c3c;");
        grid.add(boldLabel("科目名"),    0, 0); grid.add(nameField, 1, 0);
        grid.add(boldLabel("総授業日数"),0, 1); grid.add(new HBox(6, daysField, new Label("回")), 1, 1);
        grid.add(errLbl, 1, 2);

        javafx.scene.Node okBtn = dialog.getDialogPane().lookupButton(okType);
        Runnable vld = () -> {
            boolean ok = !nameField.getText().trim().isEmpty();
            String ds = daysField.getText().trim();
            if (ds.isEmpty()) { errLbl.setText(""); ok = false; }
            else {
                try { int d = Integer.parseInt(ds); if (d <= 0) { errLbl.setText("1以上の値"); ok = false; } else errLbl.setText(""); }
                catch (NumberFormatException e) { errLbl.setText("整数を入力"); ok = false; }
            }
            okBtn.setDisable(!ok);
        };
        nameField.textProperty().addListener((o, ov, nv) -> vld.run());
        daysField.textProperty().addListener((o, ov, nv) -> vld.run());
        okBtn.setDisable(true);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn == okType) {
                String nm = nameField.getText().trim();
                int days = Integer.parseInt(daysField.getText().trim());
                if (!subjectTotalDays.containsKey(nm)) {
                    subjectTotalDays.put(nm, days);
                    me.getOrCreateRecord(nm, days);
                    rebuildCards(); refreshSummary();
                }
            }
            return null;
        });
        dialog.showAndWait();
    }

    private void showSubjectManagerDialog() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("科目管理"); dialog.setHeaderText("授業日数の変更・科目の削除");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(8); grid.setPadding(new Insets(16));
        grid.add(boldLabel("科目名"), 0, 0); grid.add(boldLabel("総授業日数"), 1, 0);
        grid.add(new Separator(), 0, 1, 3, 1);

        Label errLbl = new Label(); errLbl.setStyle("-fx-font-size:11; -fx-text-fill:#e74c3c;");

        Map<String, TextField> dayFields = new LinkedHashMap<>();
        List<String> toDelete = new ArrayList<>();
        int[] rr = {2};
        for (Map.Entry<String, Integer> e : subjectTotalDays.entrySet()) {
            String subj = e.getKey();
            Label lbl = new Label(subj); lbl.setMinWidth(80);
            TextField tf = new TextField(String.valueOf(e.getValue())); tf.setPrefWidth(70);
            Button del = new Button("削除");
            del.setStyle("-fx-background-color:#e74c3c; -fx-text-fill:white; -fx-background-radius:4; -fx-cursor:hand;");
            del.setOnAction(ev -> toDelete.add(subj));
            grid.add(lbl, 0, rr[0]);
            grid.add(new HBox(4, tf, new Label("回")), 1, rr[0]);
            grid.add(del, 2, rr[0]);
            dayFields.put(subj, tf); rr[0]++;
            tf.setTextFormatter(new TextFormatter<>(change -> {
                String tmp = change.getControlNewText();
                if(tmp.matches("[0-9]*")) {
                    errLbl.setText("");
                
                    return change;
                }else {
                    errLbl.setText("正の整数値を入力してください。");
                
                    return null;
                }
            }));
        }

        grid.add(errLbl,0,rr[0]);
        

        dialog.getDialogPane().setContent(new ScrollPane(grid) {{ setFitToWidth(true); setPrefHeight(280); }});
        dialog.getDialogPane().setPrefWidth(340);
        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                toDelete.forEach(s -> { subjectTotalDays.remove(s); me.removeSubject(s); });
                for (Map.Entry<String, TextField> e : dayFields.entrySet()) {
                    if (toDelete.contains(e.getKey())) continue;
                    try {
                        int d = Integer.parseInt(e.getValue().getText().trim());
                        if (d > 0) {
                            subjectTotalDays.put(e.getKey(), d);
                            Student.SubjectRecord rec = me.getRecord(e.getKey());
                            if (rec != null) rec.totalDays = d;
                        }
                    } catch (NumberFormatException ignored) {}
                }
                rebuildCards(); refreshSummary();
            }
            return null;
        });
        dialog.showAndWait();
    }

    // ══════════════════════════════════════════════════════
    //  Summary
    // ══════════════════════════════════════════════════════

    private void refreshSummary() {
        long total    = subjectTotalDays.size();
        long entered  = subjectTotalDays.keySet().stream()
                .filter(s -> { Student.SubjectRecord r = me.getRecord(s); return r != null && r.testScore != null; }).count();
        long passing  = subjectTotalDays.keySet().stream().filter(s -> {
            Student.SubjectRecord r = me.getRecord(s); if (r == null) return false;
            Double c = r.compositeScore();
            return r.hasSufficientAttendance() && c != null && c >= 60;
        }).count();
        long absFail  = subjectTotalDays.keySet().stream()
                .filter(s -> { Student.SubjectRecord r = me.getRecord(s); return r != null && r.isAttendanceDefinitelyFail(); }).count();
        double avg    = me.getOverallAverage();
        String avgStr = entered > 0 ? String.format("%.1f点", avg) : "-";

        String text = String.format("📚 %d科目  ／  テスト入力済み: %d科目  ／  平均: %s  ／  合格確定: %d科目",
                total, entered, avgStr, passing);
        if (absFail > 0) text += String.format("  ⚠ 不可確定: %d科目", absFail);
        summaryLabel.setText(text);
    }

    // ══════════════════════════════════════════════════════
    //  Helpers
    // ══════════════════════════════════════════════════════

    private Button hBtn(String text, String color) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color:" + color + "; -fx-text-fill:white; -fx-font-weight:bold; " +
                "-fx-background-radius:5; -fx-cursor:hand; -fx-padding:5 12;");
        btn.setOnMouseEntered(e -> btn.setOpacity(0.85));
        btn.setOnMouseExited(e  -> btn.setOpacity(1.0));
        return btn;
    }

    private Label boldLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight:bold; -fx-font-size:12;");
        return l;
    }

    private String gradeColor(String g) {
        return switch (g) {
            case "秀"   -> "#8e44ad";
            case "優"   -> "#27ae60";
            case "良"   -> "#2980b9";
            case "可"   -> "#f39c12";
            case "不可" -> "#e74c3c";
            default     -> "#95a5a6";   // 未確定
        };
    }

    private String scoreColor(double v) {
        return v >= 90 ? "#8e44ad" : v >= 80 ? "#27ae60" : v >= 70 ? "#2980b9" : v >= 60 ? "#f39c12" : "#e74c3c";
    }

    public static void main(String[] args) { launch(args); }
}
