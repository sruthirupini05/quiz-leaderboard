package com.quiz;

public class Main {
    public static void main(String[] args) {
        String regNo = "AP23110010192"; 

        QuizLeaderboardSystem system = new QuizLeaderboardSystem(regNo);
        system.run();
    }
}
