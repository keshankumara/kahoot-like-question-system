package com.keshan.project.socket;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Server {
    private static final int PORT = 12345;
    private static final long QUESTION_TIMEOUT_MS = 15000;
    private final Map<String, ClientHandler> players = new HashMap<>();
    private final Map<String, Integer> scores = new HashMap<>();
    private final List<Question> questions = new ArrayList<>();
    private final Scanner adminScanner = new Scanner(System.in);
    private boolean questionActive = false;
    private String currentWinner = null;
    private int currentQuestionIndex = 0;

    public static void main(String[] args) {
        Server server = new Server();
        server.start();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started on port " + PORT);
            System.out.println("Admin steps:");
            System.out.println("1) Enter number of questions");
            System.out.println("2) Enter each question, 4 options, and correct index (0-3)");
            System.out.println("3) Wait for at least one client");
            System.out.println("4) Press Enter to start the quiz");

            new Thread(() -> acceptClients(serverSocket)).start();
            addQuestions();
            waitForClients();
            startQuiz();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void acceptClients(ServerSocket serverSocket) {
        while (true) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());
                ClientHandler handler = new ClientHandler(clientSocket, this);
                new Thread(handler).start();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void addQuestions() {
        System.out.println("Enter number of questions:");
        int n = adminScanner.nextInt();
        adminScanner.nextLine();

        for (int i = 0; i < n; i++) {
            System.out.println("Enter question " + (i + 1) + ":");
            String qText = adminScanner.nextLine();
            String[] opts = new String[4];
            for (int j = 0; j < 4; j++) {
                System.out.println("Option " + j + ":");
                opts[j] = adminScanner.nextLine();
            }
            System.out.println("Correct option index (0-3):");
            int correct = adminScanner.nextInt();
            adminScanner.nextLine();
            questions.add(new Question(qText, opts, correct));
        }
    }

    private void waitForClients() {
        while (players.isEmpty()) {
            System.out.println("Waiting for at least one client to connect...");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        System.out.println("Press Enter to start the quiz.");
        adminScanner.nextLine();
    }

    public synchronized void addPlayer(String name, ClientHandler handler) {
        players.put(name, handler);
        scores.put(name, 0);
        handler.sendMessage("Welcome " + name + "! Waiting for quiz to start...");
    }

    public synchronized void removePlayer(String name) {
        players.remove(name);
        scores.remove(name);
    }

    public synchronized void submitAnswer(String playerName, int answerIndex) {
        if (!questionActive || currentWinner != null) {
            return;
        }

        Question q = questions.get(currentQuestionIndex);
        if (answerIndex == q.getCorrectOption()) {
            currentWinner = playerName;
            scores.put(playerName, scores.get(playerName) + 1);
            broadcast("Correct answer: " + q.getOptions()[answerIndex] + " by " + playerName);
        }
    }

    private void startQuiz() {
        for (; currentQuestionIndex < questions.size(); currentQuestionIndex++) {
            Question q = questions.get(currentQuestionIndex);
            currentWinner = null;
            questionActive = true;
            broadcastObject(q);
            long startTime = System.currentTimeMillis();

            while (currentWinner == null && System.currentTimeMillis() - startTime < QUESTION_TIMEOUT_MS) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            if (currentWinner == null) {
                broadcast("No correct answers. Moving to next question.");
            }

            questionActive = false;
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        broadcast("Quiz ended! Final scores:");
        broadcastObject(scores);
        System.out.println("Quiz finished!");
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
}