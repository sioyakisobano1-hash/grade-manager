package com.grademanager;

import java.util.*;

/**
 * 成績モデル（1人分）
 *
 * 出席点   = 出席日数 ÷ 総授業日数 × 100
 * テスト点 = 100点満点
 * 総合点   = 出席点×50% + テスト点×50%（満点100点）
 *
 * 不可確定条件:
 *   (1) 授業終了（出席+欠席 == 総授業日数）かつ出席率 < 80%
 *   (2) 残り全部出席しても80%に届かない
 *   (3) 総合点 ≤ 59
 */
public class Student {

    private String name;
    private final Map<String, SubjectRecord> subjectMap = new LinkedHashMap<>();

    public Student(String name) { this.name = name; }

    // ── 科目レコード ────────────────────────────────────────

    public static class SubjectRecord {
        public int    totalDays;
        public int    attendedDays;
        public int    absentDays;     // 欠席日数
        public Double testScore;

        public SubjectRecord(int totalDays) {
            this.totalDays    = totalDays;
            this.attendedDays = 0;
            this.absentDays   = 0;
            this.testScore    = null;
        }

        /** 記録済み授業日数（出席 + 欠席） */
        public int recordedDays() { return attendedDays + absentDays; }

        /** 授業が全て終わったか */
        public boolean isCourseComplete() { return recordedDays() >= totalDays; }

        /** 残り授業日数 */
        public int remainingDays() { return Math.max(0, totalDays - recordedDays()); }

        /** 出席率（現時点の確定出席 / 総授業日数） */
        public double attendanceRate() {
            if (totalDays <= 0) return 0.0;
            return (double) attendedDays / totalDays;
        }

        /** 出席点（0〜100） */
        public double attendanceScore() { return attendanceRate() * 100.0; }

        /** 現時点で出席率80%以上か */
        public boolean hasSufficientAttendance() { return attendanceRate() >= 0.8; }

        /**
         * 出席が確定的に不可か
         * → 残り全部出ても80%に届かない場合
         */
        public boolean isAttendanceDefinitelyFail() {
            if (totalDays <= 0) return false;
            int required = (int) Math.ceil(totalDays * 0.8);
            int maxReachable = attendedDays + remainingDays();
            return maxReachable < required;
        }

        /** 総合点（テスト未入力ならnull） */
        public Double compositeScore() {
            if (testScore == null) return null;
            return attendanceScore() * 0.5 + testScore * 0.5;
        }

        /**
         * 評価ラベル
         * 不可確定 → "不可"
         * 未確定   → "未確定"
         * 確定済み → 秀/優/良/可/不可
         */
        public String gradeLabel() {
            if (isAttendanceDefinitelyFail()) return "不可";
            if (testScore == null) return "未確定";
            Double c = compositeScore();
            if (c == null) return "未確定";
            return Student.scoreToGrade(c);
        }
    }

    // ── プロパティ ────────────────────────────────────────

    public String getName() { return name; }
    public void setName(String n) { this.name = n; }

    public Map<String, SubjectRecord> getSubjectMap() { return subjectMap; }

    public SubjectRecord getOrCreateRecord(String subject, int totalDays) {
        return subjectMap.computeIfAbsent(subject, k -> new SubjectRecord(totalDays));
    }

    public SubjectRecord getRecord(String subject) { return subjectMap.get(subject); }
    public void removeSubject(String subject) { subjectMap.remove(subject); }

    // ── 集計 ────────────────────────────────────────

    public double getOverallAverage() {
        return subjectMap.values().stream()
                .map(SubjectRecord::compositeScore)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0.0);
    }

    public static String scoreToGrade(double score) {
        if (score >= 90) return "秀";
        if (score >= 80) return "優";
        if (score >= 70) return "良";
        if (score >= 60) return "可";
        return "不可";
    }
}
