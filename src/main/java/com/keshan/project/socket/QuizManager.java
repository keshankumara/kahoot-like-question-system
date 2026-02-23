package com.keshan.project.socket;

import java.util.*;

public class QuizManager {
    private List<Question> questions = new ArrayList<>();
    private Map<String, Integer> scores = new HashMap<>();
    private Map<String, ClientHandler> players = new HashMap<>();
    private boolean questionActive = false;
    private String currentWinner = null;

    public void adminInput() {
        Scanner sc = new Scanner(System.in);
        System.out.println("Enter number of questions:");
        int n = sc.nextInt();
        sc.nextLine();

        for (int i = 0; i < n; i++) {
            System.out.println("Enter question " + (i+1));
            String qText = sc.nextLine();
            String[] options = new String[4];
            for (int j = 0; j < 4; j++) {
                System.out.println("Option " + (j+1) + ": ");
                options[j] = sc.nextLine();
            }
            System.out.println("Correct option index (0-3): ");
            int correct = sc.nextInt();
            sc.nextLine();
            questions.add(new Question(qText, options, correct));
        }

        startQuiz();
    }

    public void addPlayer(String name, ClientHandler handler) {
        players.put(name, handler);
        scores.put(name, 0);
        handler.sendMessage("Welcome " + name + "! Waiting for quiz to start...");
    }

    public synchronized void submitAnswer(String playerName, int answerIndex) {
        if (!questionActive || currentWinner != null) return;

        Question currentQ = questions.get(0);
        if (answerIndex == currentQ.getCorrectOption()) {
            currentWinner = playerName;
            scores.put(playerName, scores.get(playerName) + 1);
            broadcast("Correct answer: " + currentQ.getOptions()[answerIndex] + " by " + playerName);
            nextQuestion();
        }
    }

    private void broadcast(String message) {
        for (ClientHandler ch : players.values()) {
            ch.sendMessage(message);
        }
    }

    private void broadcastObject(Object obj) {
        for (ClientHandler ch : players.values()) {
            ch.sendObject(obj);
        }
    }

    private void startQuiz() {
        for (Question q : questions) {
            currentWinner = null;
            questionActive = true;
            broadcastObject(q);
            System.out.println("Question sent: " + q.getQuestionText());

            // Wait until first correct answer
            while (currentWinner == null) {
                try { Thread.sleep(100); } catch (InterruptedException e) {}
            }
        }
        endQuiz();
    }

    private void nextQuestion() {
        questionActive = false;
        try { Thread.sleep(2000); } catch (InterruptedException e) {}
    }

    private void endQuiz() {
        broadcast("Quiz ended! Showing scores:");
        broadcastObject(scores);
    }
}