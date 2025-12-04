package com.pratham.final_prj;

import com.google.firebase.firestore.*;
import java.util.*;
import org.json.JSONArray;

public class QuizRepo {
    private final QuizDao dao;
    private final FirebaseFirestore db;

    public QuizRepo(QuizDao dao) {
        this.dao = dao;
        this.db = FirebaseFirestore.getInstance();
    }

    public void fetchAndCacheQuiz(final String quizId, final Runnable onDone) {
        db.collection("quizzes").document(quizId).get()
                .addOnSuccessListener(qdoc -> {
                    if (!qdoc.exists()) { if (onDone != null) onDone.run(); return; }
                    final QuizEntity qe = new QuizEntity();
                    qe.quizId = qdoc.getId();
                    qe.title = qdoc.getString("title");
                    qe.description = qdoc.getString("description");
                    qe.status = qdoc.getString("status");
                    qe.fetchedAt = System.currentTimeMillis();

                    AppExecutors.diskIO().execute(() -> {
                        dao.insertQuiz(qe);
                        // fetch questions
                        db.collection("quizzes").document(quizId).collection("questions")
                                .get().addOnSuccessListener(qs -> {
                                    final List<QuestionEntity> list = new ArrayList<>();
                                    for (DocumentSnapshot ds : qs.getDocuments()) {
                                        QuestionEntity qe2 = new QuestionEntity();
                                        qe2.questionId = ds.getId();
                                        qe2.quizId = quizId;
                                        qe2.text = ds.getString("text");
                                        try {
                                            Object opts = ds.get("options");
                                            JSONArray a;
                                            if (opts instanceof List) {
                                                a = new JSONArray((List)opts);
                                            } else if (opts instanceof String) {
                                                a = new JSONArray((String)opts);
                                            } else a = new JSONArray();
                                            qe2.optionsJson = a.toString();
                                        } catch (Exception ex) {
                                            qe2.optionsJson = "[]";
                                        }
                                        Long idx = ds.contains("correctIndex") ? ds.getLong("correctIndex") : 0L;
                                        qe2.correctIndex = idx.intValue();
                                        list.add(qe2);
                                    }
                                    AppExecutors.diskIO().execute(() -> {
                                        dao.insertQuestions(list);
                                        if (onDone != null) onDone.run();
                                    });
                                }).addOnFailureListener(e -> {
                                    if (onDone != null) onDone.run();
                                });
                    });
                })
                .addOnFailureListener(e -> {
                    if (onDone != null) onDone.run();
                });
    }
}
