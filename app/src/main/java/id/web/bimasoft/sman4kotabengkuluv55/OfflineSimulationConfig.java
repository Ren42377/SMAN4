package id.web.bimasoft.sman4kotabengkuluv55;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class OfflineSimulationConfig {
    static final int MIN_QUESTIONS = 1;
    static final int MAX_QUESTIONS = 100;
    private static final int DEFAULT_DURATION_MINUTES = 0;

    String username;
    String fullName;
    String subject;
    String subjectCode;
    String examTitle;
    String subtest;
    String testDate;
    String testTime;
    String status;
    boolean useToken;
    String sessionToken;
    int durationMinutes;
    final ArrayList<Question> questions = new ArrayList<>();

    static final class Question {
        String text;
        final ArrayList<String> options = new ArrayList<>();

        Question(String text, List<String> options) {
            this.text = text;
            this.options.addAll(options);
        }
    }

    private OfflineSimulationConfig() {
    }

    static OfflineSimulationConfig createDefault() {
        OfflineSimulationConfig config = new OfflineSimulationConfig();
        config.username = "siswa01";
        config.fullName = "Nama Siswa";
        config.subject = "Pendidikan Agama Islam";
        config.subjectCode = "SIMULASI-UJIAN";
        config.examTitle = "Simulasi ujian";
        config.subtest = "SIMULASI UJIAN";
        config.testDate = "0000-00-00";
        config.testTime = "00:00";
        config.status = "AKTIF";
        config.useToken = false;
        config.sessionToken = "";
        config.durationMinutes = DEFAULT_DURATION_MINUTES;
        config.questions.add(defaultQuestion(1));
        return config;
    }

    static Question defaultQuestion(int number) {
        return new Question(
                "",
                listOf("", "", "", "", "")
        );
    }

    static OfflineSimulationConfig fromJson(String json) {
        return fromJson(json, true);
    }

    static OfflineSimulationConfig fromJsonForEditor(String json) {
        return fromJson(json, false);
    }

    private static OfflineSimulationConfig fromJson(String json, boolean applyDefaults) {
        if (json == null || json.trim().isEmpty()) {
            return createDefault();
        }
        try {
            JSONObject object = new JSONObject(json);
            OfflineSimulationConfig config = new OfflineSimulationConfig();
            config.username = object.optString("username", "siswa01");
            config.fullName = object.optString("fullName", "Nama Siswa");
            config.subject = object.optString("subject", "Pendidikan Agama Islam");
            config.subjectCode = object.optString("subjectCode", "SIMULASI-UJIAN");
            config.examTitle = object.optString("examTitle", "Simulasi ujian");
            config.subtest = object.optString("subtest", "SIMULASI UJIAN");
            config.testDate = object.optString("testDate", "0000-00-00");
            config.testTime = object.optString("testTime", "00:00");
            config.status = object.optString("status", "AKTIF");
            config.useToken = object.optBoolean("useToken", false);
            config.sessionToken = object.optString("sessionToken", "");
            config.durationMinutes = object.optInt("durationMinutes", DEFAULT_DURATION_MINUTES);

            JSONArray questionsArray = object.optJSONArray("questions");
            if (questionsArray != null) {
                int count = Math.min(questionsArray.length(), MAX_QUESTIONS);
                for (int i = 0; i < count; i++) {
                    JSONObject questionObject = questionsArray.optJSONObject(i);
                    if (questionObject == null) continue;
                    ArrayList<String> options = new ArrayList<>();
                    JSONArray optionsArray = questionObject.optJSONArray("options");
                    if (optionsArray != null) {
                        for (int j = 0; j < optionsArray.length(); j++) {
                            options.add(optionsArray.optString(j, ""));
                        }
                    }
                    config.questions.add(new Question(questionObject.optString("text", ""), options));
                }
            }
            if (applyDefaults) {
                config.normalize();
            } else {
                config.normalizeForEditor();
            }
            return config;
        } catch (JSONException e) {
            return createDefault();
        }
    }

    String toJsonString() {
        return toJsonString(true);
    }

    String toJsonStringForEditor() {
        return toJsonString(false);
    }

    private String toJsonString(boolean applyDefaults) {
        try {
            if (applyDefaults) {
                normalize();
            } else {
                normalizeForEditor();
            }
            JSONObject object = new JSONObject();
            object.put("username", nullToEmpty(username));
            object.put("fullName", nullToEmpty(fullName));
            object.put("subject", nullToEmpty(subject));
            object.put("subjectCode", nullToEmpty(subjectCode));
            object.put("examTitle", nullToEmpty(examTitle));
            object.put("subtest", nullToEmpty(subtest));
            object.put("testDate", nullToEmpty(testDate));
            object.put("testTime", nullToEmpty(testTime));
            object.put("status", nullToEmpty(status));
            object.put("useToken", useToken);
            object.put("sessionToken", nullToEmpty(sessionToken));
            object.put("durationMinutes", durationMinutes);
            JSONArray questionsArray = new JSONArray();
            for (Question question : questions) {
                JSONObject questionObject = new JSONObject();
                questionObject.put("text", nullToEmpty(question.text));
                JSONArray optionsArray = new JSONArray();
                normalizeOptions(question.options, applyDefaults);
                for (String option : question.options) {
                    optionsArray.put(nullToEmpty(option));
                }
                questionObject.put("options", optionsArray);
                questionsArray.put(questionObject);
            }
            object.put("questions", questionsArray);
            return object.toString();
        } catch (JSONException e) {
            return createDefault().toJsonString();
        }
    }

    void normalize() {
        username = fallback(username, "siswa01");
        fullName = fallback(fullName, "Nama Siswa");
        subject = fallback(subject, "Pendidikan Agama Islam");
        subjectCode = fallback(subjectCode, "SIMULASI-UJIAN");
        examTitle = fallback(examTitle, "Simulasi ujian");
        subtest = fallback(subtest, "SIMULASI UJIAN");
        testDate = fallback(testDate, "0000-00-00");
        testTime = fallback(testTime, "00:00");
        status = fallback(status, "AKTIF");
        sessionToken = trimToEmpty(sessionToken);
        durationMinutes = clamp(durationMinutes, 0, 240);
        normalizeQuestions(true);
    }

    void normalizeForEditor() {
        username = trimToEmpty(username);
        fullName = trimToEmpty(fullName);
        subject = trimToEmpty(subject);
        subjectCode = trimToEmpty(subjectCode);
        examTitle = trimToEmpty(examTitle);
        subtest = trimToEmpty(subtest);
        testDate = trimToEmpty(testDate);
        testTime = trimToEmpty(testTime);
        status = trimToEmpty(status);
        sessionToken = trimToEmpty(sessionToken);
        durationMinutes = clamp(durationMinutes, 0, 240);
        normalizeQuestions(false);
    }

    private void normalizeQuestions(boolean applyDefaults) {
        while (questions.size() > MAX_QUESTIONS) {
            questions.remove(questions.size() - 1);
        }
        while (questions.size() < MIN_QUESTIONS) {
            questions.add(defaultQuestion(questions.size() + 1));
        }
        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            question.text = applyDefaults ? fallback(question.text, "Teks soal " + (i + 1)) : trimToEmpty(question.text);
            normalizeOptions(question.options, applyDefaults);
        }
    }

    private static void normalizeOptions(ArrayList<String> options, boolean applyDefaults) {
        while (options.size() < 5) {
            options.add("");
        }
        while (options.size() > 5) {
            options.remove(options.size() - 1);
        }
        for (int i = 0; i < options.size(); i++) {
            String defaultValue = "Pilihan " + (char) ('A' + i);
            options.set(i, applyDefaults ? fallback(options.get(i), defaultValue) : trimToEmpty(options.get(i)));
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String fallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private static ArrayList<String> listOf(String a, String b, String c, String d, String e) {
        ArrayList<String> values = new ArrayList<>();
        values.add(a);
        values.add(b);
        values.add(c);
        values.add(d);
        values.add(e);
        return values;
    }
}
