package com.passwordmanager;

import com.passwordmanager.ui.ConsoleUI;

/**
 * Application entry point.
 *
 * Launch:   java -jar PasswordManager.jar
 *           OR: java -cp . com.passwordmanager.Main
 *
 * The application stores its data in a local 'data/' directory
 * relative to where the JAR is run from.
 */
public class Main {

    public static void main(String[] args) {
        ConsoleUI ui = new ConsoleUI();
        ui.start();
    }
}
