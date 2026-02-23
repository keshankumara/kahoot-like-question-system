package com.keshan.project.socket;

import java.io.*;
import java.net.*;
import java.util.*;

public class Client {
    private static final String SERVER_IP = "localhost";
    private static final int SERVER_PORT = 12345;

    public static void main(String[] args) {
        try (Socket socket = new Socket(SERVER_IP, SERVER_PORT);
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
             Scanner sc = new Scanner(System.in)) {

            System.out.println((String) in.readObject());
            String name = sc.nextLine();
            out.writeObject(name);
            out.flush();

            Thread listener = new Thread(() -> {
                try {
                    while (true) {
                        Object obj = in.readObject();
                        if (obj instanceof String) {
                            System.out.println(obj);
                        } else if (obj instanceof Question) {
                            Question q = (Question) obj;
                            System.out.println("\nQuestion: " + q.getQuestionText());
                            String[] opts = q.getOptions();
                            for (int i = 0; i < opts.length; i++) {
                                System.out.println(i + ": " + opts[i]);
                            }
                            System.out.print("Your answer (0-3): ");
                            int ans = sc.nextInt();
                            out.writeObject(ans);
                            out.flush();
                        } else if (obj instanceof Map<?, ?>) {
                            System.out.println("Final Scores: " + obj);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
            listener.start();
            listener.join();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}