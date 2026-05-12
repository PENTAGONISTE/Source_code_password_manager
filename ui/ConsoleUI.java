package com.passwordmanager.ui;

import com.passwordmanager.exceptions.*;
import com.passwordmanager.model.Category;
import com.passwordmanager.model.User;
import com.passwordmanager.model.entries.*;
import com.passwordmanager.service.AuthService;
import com.passwordmanager.service.Vault;
import com.passwordmanager.storage.FileStorage;
import com.passwordmanager.utils.EncryptionUtils;
import com.passwordmanager.utils.PasswordUtils;

import java.util.*;

/**
 * Console-based user interface for the Password Manager.
 *
 * Implements the full menu system:
 *   - Welcome / Registration / Login
 *   - Main menu with all vault operations
 *   - Sub-menus for each entry type
 *
 * All user interaction goes through this class.
 * Business logic stays in Vault and AuthService.
 */
public class ConsoleUI {

    // ── ANSI color codes for a polished console look ──────────────────────────
    private static final String RESET  = "\u001B[0m";
    private static final String BOLD   = "\u001B[1m";
    private static final String GREEN  = "\u001B[32m";
    private static final String CYAN   = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED    = "\u001B[31m";
    private static final String BLUE   = "\u001B[34m";
    private static final String DIM    = "\u001B[2m";

    // ── Services ──────────────────────────────────────────────────────────────

    private final Scanner      scanner;
    private final FileStorage  storage;
    private final AuthService  authService;
    private Vault              vault;
    private User               currentUser;

    // ── Constructor ───────────────────────────────────────────────────────────

    public ConsoleUI() {
        this.scanner     = new Scanner(System.in);
        this.storage     = new FileStorage();
        this.authService = new AuthService(storage);
    }

    // ── Entry point ───────────────────────────────────────────────────────────

    /**
     * Starts the application: initializes storage, shows welcome screen,
     * handles registration/login, then launches the main menu loop.
     */
    public void start() {
        try {
            storage.init();
        } catch (StorageException e) {
            printError("Failed to initialize storage: " + e.getMessage());
            return;
        }

        printBanner();

        // Determine whether to register or login
        String masterKey;
        if (!authService.userExists()) {
            masterKey = runRegistration();
        } else {
            masterKey = runLogin();
        }

        if (masterKey == null) return; // Auth failed

        // Initialize and load the vault
        vault = new Vault(masterKey, storage);
        try {
            vault.load();
        } catch (StorageException e) {
            printWarning("Could not load vault: " + e.getMessage() + " — starting empty.");
        }

        printSuccess("Welcome back, " + currentUser.getUsername() + "! Vault loaded ("
            + vault.getTotalCount() + " entries).");

        runMainMenu();
    }

    // ── Banner ────────────────────────────────────────────────────────────────

	   private void printBanner() {
	    String MAGENTA = "\u001B[35m";
	    String WHITE   = "\u001B[37m";

	    // ── ENSAM CASA Logo ───────────────────────────────────────────────────────
	    System.out.println(CYAN + BOLD);
	    System.out.println("  ███████╗███╗   ██╗███████╗ █████╗ ███╗   ███╗");
	    System.out.println("  ██╔════╝████╗  ██║██╔════╝██╔══██╗████╗ ████║");
	    System.out.println("  █████╗  ██╔██╗ ██║███████╗███████║██╔████╔██║");
	    System.out.println("  ██╔══╝  ██║╚██╗██║╚════██║██╔══██║██║╚██╔╝██║");
	    System.out.println("  ███████╗██║ ╚████║███████║██║  ██║██║ ╚═╝ ██║");
	    System.out.println("  ╚══════╝╚═╝  ╚═══╝╚══════╝╚═╝  ╚═╝╚═╝     ╚═╝");
	    System.out.println(YELLOW + BOLD);
	    System.out.println("         ██████╗ █████╗ ███████╗ █████╗ ");
	    System.out.println("        ██╔════╝██╔══██╗██╔════╝██╔══██╗");
	    System.out.println("        ██║     ███████║███████╗███████║");
	    System.out.println("        ██║     ██╔══██║╚════██║██╔══██║");
	    System.out.println("        ╚██████╗██║  ██║███████║██║  ██║");
	    System.out.println("         ╚═════╝╚═╝  ╚═╝╚══════╝╚═╝  ╚═╝");
	    System.out.println(RESET);

	    // ── Divider ───────────────────────────────────────────────────────────────
	    System.out.println(DIM + CYAN + "  " + "═".repeat(58) + RESET);

	    // ── Project title ─────────────────────────────────────────────────────────
	    System.out.println(BOLD + WHITE);
	    System.out.println("  ██████╗  █████╗ ███████╗███████╗██╗    ██╗██████╗ ");
	    System.out.println("  ██╔══██╗██╔══██╗██╔════╝██╔════╝██║    ██║██╔══██╗");
	    System.out.println("  ██████╔╝███████║███████╗███████╗██║ █╗ ██║██║  ██║");
	    System.out.println("  ██╔═══╝ ██╔══██║╚════██║╚════██║██║███╗██║██║  ██║");
	    System.out.println("  ██║     ██║  ██║███████║███████║╚███╔███╔╝██████╔╝ ");
	    System.out.println("  ╚═╝     ╚═╝  ╚═╝╚══════╝╚══════╝ ╚══╝╚══╝╚═════╝  ");
	    System.out.println("  ███╗   ███╗ █████╗ ███╗   ██╗ █████╗  ██████╗ ███████╗██████╗ ");
	    System.out.println("  ████╗ ████║██╔══██╗████╗  ██║██╔══██╗██╔════╝ ██╔════╝██╔══██╗");
	    System.out.println("  ██╔████╔██║███████║██╔██╗ ██║███████║██║  ███╗█████╗  ██████╔╝ ");
	    System.out.println("  ██║╚██╔╝██║██╔══██║██║╚██╗██║██╔══██║██║   ██║██╔══╝  ██╔══██╗");
	    System.out.println("  ██║ ╚═╝ ██║██║  ██║██║ ╚████║██║  ██║╚██████╔╝███████╗██║  ██║");
	    System.out.println("  ╚═╝     ╚═╝╚═╝  ╚═╝╚═╝  ╚═══╝╚═╝  ╚═╝ ╚═════╝╚══════╝╚═╝  ╚═╝");
	    System.out.println(RESET);

	    // ── Divider ───────────────────────────────────────────────────────────────
	    System.out.println(DIM + CYAN + "  " + "═".repeat(58) + RESET);

	    // ── Professor ─────────────────────────────────────────────────────────────
	    System.out.println(YELLOW + "  Encadré par  : " + BOLD + "Prof. SEKKATE SARA" + RESET);
	    System.out.println();

	    // ── Team members ──────────────────────────────────────────────────────────
	    System.out.println(CYAN + BOLD + "  Réalisé par  :" + RESET);
	    System.out.println(GREEN + "    ➤  AFOUAR AMINE" + RESET);
	    System.out.println(GREEN + "    ➤  ZOUHRI SALAHEDDINE" + RESET);
	    System.out.println(GREEN + "    ➤  BIDIR ANAS" + RESET);
	    System.out.println(GREEN + "    ➤  ELHYANI ABDERRAHMAN" + RESET);
	    System.out.println();

	    // ── Bottom divider ────────────────────────────────────────────────────────
	    System.out.println(DIM + CYAN + "  " + "═".repeat(58) + RESET);
	    System.out.println(DIM + "  Secure. Simple. Yours.                    2025-2026" + RESET);
	    System.out.println();
	}

    // ── Registration ──────────────────────────────────────────────────────────

    /**
     * Guides the user through first-time account setup.
     * Returns the chosen master key on success, or null on failure.
     */
    private String runRegistration() {
        printHeader("First Launch — Create Your Account");
        System.out.println("No account found. Let's set one up.\n");

        String username = prompt("Choose a username: ");

        String masterKey = null;
        while (masterKey == null) {
            String key1 = promptPassword("Choose a master key: ");
            try {
                PasswordUtils.validate(key1);
            } catch (WeakPasswordException e) {
                printError("Weak master key: " + e.getMessage());
                continue;
            }
            String key2 = promptPassword("Confirm master key: ");
            if (!key1.equals(key2)) {
                printError("Keys do not match. Try again.");
                continue;
            }
            masterKey = key1;
        }

        try {
            currentUser = authService.register(username, masterKey);
            printSuccess("Account created for " + username + ". Keep your master key safe!");
        } catch (StorageException e) {
            printError("Registration failed: " + e.getMessage());
            return null;
        }
        return masterKey;
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    /**
     * Prompts for the master key and authenticates the user.
     * Returns the master key on success, or null if locked out.
     */
    private String runLogin() {
        printHeader("Unlock Your Vault");

        while (!authService.isLocked()) {
            String masterKey = promptPassword("Enter master key: ");
            try {
                currentUser = authService.login(masterKey);
                return masterKey;
            } catch (InvalidMasterKeyException e) {
                if (e.getAttemptsRemaining() == 0) {
                    printError("Too many failed attempts. Exiting for security.");
                    return null;
                }
                printError(e.getMessage());
            } catch (StorageException e) {
                printError("Storage error: " + e.getMessage());
                return null;
            }
        }
        return null;
    }

    // ── Main menu ─────────────────────────────────────────────────────────────

    /**
     * Main application loop. Dispatches user input to the appropriate handler.
     */
    private void runMainMenu() {
        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = prompt("Your choice: ").trim();

            switch (choice) {
                case "1"  -> listAllEntries();
                case "2"  -> addEntryMenu();
                case "3"  -> viewEntryDetails();
                case "4"  -> editEntryMenu();
                case "5"  -> deleteEntry();
                case "6"  -> searchEntries();
                case "7"  -> generatePassword();
                case "8"  -> exportVault();
                case "0"  -> {
                    printSuccess("Vault locked. Goodbye, " + currentUser.getUsername() + "!");
                    running = false;
                }
                default   -> printWarning("Unknown option. Please enter a number from the menu.");
            }
        }
        scanner.close();
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println(CYAN + "╔══════════════════════════════════╗");
        System.out.println("║         MAIN MENU                ║");
        System.out.println("╠══════════════════════════════════╣" + RESET);
        System.out.println("  [1] List all entries");
        System.out.println("  [2] Add new entry");
        System.out.println("  [3] View entry details");
        System.out.println("  [4] Edit an entry");
        System.out.println("  [5] Delete an entry");
        System.out.println("  [6] Search entries");
        System.out.println("  [7] Generate password");
        System.out.println("  [8] Export vault");
        System.out.println("  [0] Lock & Exit");
        System.out.println(CYAN + "╚══════════════════════════════════╝" + RESET);
        System.out.printf(DIM + "  Vault: %d entries | User: %s%n" + RESET,
            vault.getTotalCount(), currentUser.getUsername());
    }

    // ── [1] List all entries ──────────────────────────────────────────────────

    private void listAllEntries() {
        printHeader("All Entries");

        if (vault.getTotalCount() == 0) {
            printWarning("Your vault is empty. Use [2] to add entries.");
            return;
        }

        vault.getEntriesMap().forEach((category, list) -> {
            if (!list.isEmpty()) {
                System.out.println(YELLOW + "\n  ▸ " + category.getDisplayName()
                    + " (" + list.size() + ")" + RESET);
                System.out.println(DIM + "  " + "─".repeat(55) + RESET);
                System.out.printf(DIM + "  %-8s %-6s %-22s %-18s%n" + RESET,
                    "ID", "TYPE", "TITLE", "USERNAME");
                for (PasswordEntry e : list) {
                    System.out.printf("  %-8s " + BLUE + "%-6s" + RESET + " %-22s %-18s%n",
                        e.getId(), e.getType(),
                        truncate(e.getTitle(), 22),
                        truncate(e.getUsername(), 18));
                }
            }
        });
    }

    // ── [2] Add entry ─────────────────────────────────────────────────────────

    private void addEntryMenu() {
        printHeader("Add New Entry");
        System.out.println("  [1] Basic Entry     (website login)");
        System.out.println("  [2] Secure Entry    (login + 2FA/TOTP)");
        System.out.println("  [3] Note Entry      (secure text note)");
        System.out.println("  [0] Cancel");
        System.out.println();

        String choice = prompt("Entry type: ").trim();
        switch (choice) {
            case "1" -> addBasicEntry();
            case "2" -> addSecureEntry();
            case "3" -> addNoteEntry();
            case "0" -> {}
            default  -> printWarning("Invalid choice.");
        }
    }

    private void addBasicEntry() {
        printHeader("New Basic Entry");
        String title    = prompt("Title (e.g. Gmail):  ");
        String username = prompt("Username/Email:      ");
        String url      = prompt("URL (e.g. gmail.com):");
        Category cat    = promptCategory();
        String password = promptNewPassword();
        if (password == null) return;

        try {
            BasicEntry entry = new BasicEntry(title, username, password, url, cat, vault.getMasterKey());
            vault.addEntry(entry);
            printSuccess("Entry '" + title + "' added successfully! [ID: " + entry.getId() + "]");
        } catch (DuplicateEntryException e) {
            printError(e.getMessage());
        } catch (StorageException e) {
            printError("Failed to save: " + e.getMessage());
        }
    }

    private void addSecureEntry() {
        printHeader("New Secure Entry");
        String title    = prompt("Title:               ");
        String username = prompt("Username/Email:      ");
        String url      = prompt("URL:                 ");
        String totpKey  = prompt("TOTP Secret (or Enter to skip): ");
        String notes    = prompt("Notes (or Enter to skip):       ");
        Category cat    = promptCategory();
        String password = promptNewPassword();
        if (password == null) return;

        try {
            SecureEntry entry = new SecureEntry(title, username, password,
                totpKey, notes, url, cat, vault.getMasterKey());
            vault.addEntry(entry);
            printSuccess("Secure entry '" + title + "' added! [ID: " + entry.getId() + "]");
        } catch (DuplicateEntryException e) {
            printError(e.getMessage());
        } catch (StorageException e) {
            printError("Failed to save: " + e.getMessage());
        }
    }

    private void addNoteEntry() {
        printHeader("New Note Entry");
        String title    = prompt("Title (e.g. GitHub API Key): ");
        String owner    = prompt("Owner/Label:                 ");
        String content  = promptMultiline("Note content (end with a blank line):");
        String tagsRaw  = prompt("Tags (comma-separated, e.g. api,github): ");
        Category cat    = promptCategory();

        List<String> tags = Arrays.stream(tagsRaw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();

        try {
            NoteEntry entry = new NoteEntry(title, owner, content, tags, cat, vault.getMasterKey());
            vault.addEntry(entry);
            printSuccess("Note '" + title + "' added! [ID: " + entry.getId() + "]");
        } catch (DuplicateEntryException e) {
            printError(e.getMessage());
        } catch (StorageException e) {
            printError("Failed to save: " + e.getMessage());
        }
    }

    // ── [3] View entry ────────────────────────────────────────────────────────

    private void viewEntryDetails() {
        if (vault.getTotalCount() == 0) { printWarning("Vault is empty."); return; }

        String id = prompt("Enter entry ID to view: ").trim().toUpperCase();
        try {
            PasswordEntry entry = vault.findById(id);
            System.out.println();
            System.out.println(entry.getDetails());

            // Offer to reveal password
            System.out.println();
            String reveal = prompt("Reveal password/content? (y/N): ").trim();
            if (reveal.equalsIgnoreCase("y")) {
                String plain = entry.decrypt(vault.getMasterKey());
                System.out.println(GREEN + "  → Decrypted: " + plain + RESET);

                // If SecureEntry, also show TOTP
                if (entry instanceof SecureEntry se) {
                    String totp = se.decryptTotpKey(vault.getMasterKey());
                    if (!totp.equals("NONE")) {
                        System.out.println(GREEN + "  → TOTP Key:  " + totp + RESET);
                    }
                }
                // If NoteEntry, show full content
                if (entry instanceof NoteEntry ne) {
                    System.out.println(GREEN + "  → Full content:\n" + plain + RESET);
                }
            }
        } catch (EntryNotFoundException e) {
            printError(e.getMessage());
        }
    }

    // ── [4] Edit entry ────────────────────────────────────────────────────────

    private void editEntryMenu() {
        if (vault.getTotalCount() == 0) { printWarning("Vault is empty."); return; }

        String id = prompt("Enter entry ID to edit: ").trim().toUpperCase();
        try {
            PasswordEntry entry = vault.findById(id);
            System.out.println("\nEditing: " + entry.getTitle() + " [" + entry.getType() + "]");
            System.out.println("  Leave a field blank to keep the current value.\n");

            String newTitle = prompt("New title [" + entry.getTitle() + "]: ").trim();
            if (!newTitle.isEmpty()) entry.setTitle(newTitle);

            String newUser = prompt("New username [" + entry.getUsername() + "]: ").trim();
            if (!newUser.isEmpty()) entry.setUsername(newUser);

            // Type-specific fields
            if (entry instanceof BasicEntry be) {
                String newUrl = prompt("New URL [" + be.getUrl() + "]: ").trim();
                if (!newUrl.isEmpty()) be.setUrl(newUrl);

                String changePwd = prompt("Change password? (y/N): ").trim();
                if (changePwd.equalsIgnoreCase("y")) {
                    String newPwd = promptNewPassword();
                    if (newPwd != null) be.updatePassword(newPwd, vault.getMasterKey());
                }
            }

            if (entry instanceof SecureEntry se) {
                String newUrl = prompt("New URL [" + se.getUrl() + "]: ").trim();
                if (!newUrl.isEmpty()) se.setUrl(newUrl);

                String newNotes = prompt("New notes [" + se.getNotes() + "]: ").trim();
                if (!newNotes.isEmpty()) se.setNotes(newNotes);

                String changePwd = prompt("Change password? (y/N): ").trim();
                if (changePwd.equalsIgnoreCase("y")) {
                    String newPwd = promptNewPassword();
                    if (newPwd != null) se.updatePassword(newPwd, vault.getMasterKey());
                }
            }

            if (entry instanceof NoteEntry ne) {
                String changeContent = prompt("Change note content? (y/N): ").trim();
                if (changeContent.equalsIgnoreCase("y")) {
                    String newContent = promptMultiline("New content (blank line to end):");
                    ne.updateContent(newContent, vault.getMasterKey());
                }
            }

            vault.save();
            printSuccess("Entry updated successfully.");

        } catch (EntryNotFoundException e) {
            printError(e.getMessage());
        } catch (StorageException e) {
            printError("Failed to save changes: " + e.getMessage());
        }
    }

    // ── [5] Delete entry ──────────────────────────────────────────────────────

    private void deleteEntry() {
        if (vault.getTotalCount() == 0) { printWarning("Vault is empty."); return; }

        String id = prompt("Enter entry ID to delete: ").trim().toUpperCase();
        try {
            PasswordEntry entry = vault.findById(id);
            String confirm = prompt("Delete '" + entry.getTitle() + "'? This cannot be undone. (yes/N): ");
            if (confirm.equalsIgnoreCase("yes")) {
                vault.removeEntry(id);
                printSuccess("Entry deleted.");
            } else {
                System.out.println("Deletion cancelled.");
            }
        } catch (EntryNotFoundException e) {
            printError(e.getMessage());
        } catch (StorageException e) {
            printError("Failed to delete: " + e.getMessage());
        }
    }

    // ── [6] Search ────────────────────────────────────────────────────────────

    private void searchEntries() {
        String query = prompt("Search (title / username / url / tag): ").trim();
        List<PasswordEntry> results = vault.search(query);

        if (results.isEmpty()) {
            printWarning("No entries found for: \"" + query + "\"");
            return;
        }

        printSuccess(results.size() + " result(s) for \"" + query + "\":");
        System.out.println(DIM + "  " + "─".repeat(55) + RESET);
        System.out.printf(DIM + "  %-8s %-6s %-22s %-18s%n" + RESET, "ID", "TYPE", "TITLE", "USERNAME");
        for (PasswordEntry e : results) {
            System.out.printf("  %-8s " + BLUE + "%-6s" + RESET + " %-22s %-18s%n",
                e.getId(), e.getType(),
                truncate(e.getTitle(), 22),
                truncate(e.getUsername(), 18));
        }
    }

    // ── [7] Generate password ─────────────────────────────────────────────────

    private void generatePassword() {
        printHeader("Password Generator");
        String lengthInput = prompt("Password length [16]: ").trim();
        int length = 16;
        try {
            if (!lengthInput.isEmpty()) length = Integer.parseInt(lengthInput);
            if (length < 8) { printWarning("Minimum length is 8. Using 8."); length = 8; }
        } catch (NumberFormatException e) {
            printWarning("Invalid number. Using default length 16.");
        }

        String generated = PasswordUtils.generate(length);
        String strength  = PasswordEntry.evaluateStrength(generated);

        System.out.println();
        System.out.println(GREEN + "  Generated: " + generated + RESET);
        System.out.println("  Strength:  " + PasswordUtils.strengthBar(strength));
        System.out.println();
        System.out.println(DIM + "  Tip: copy this password before adding a new entry." + RESET);
    }

    // ── [8] Export vault ──────────────────────────────────────────────────────

    private void exportVault() {
        printHeader("Export Vault");
        System.out.println("  [1] Export entry list to text file (no passwords)");
        System.out.println("  [2] Export as CSV (no passwords)");
        System.out.println("  [0] Cancel");

        String choice = prompt("Choice: ").trim();
        if (choice.equals("0")) return;

        String path = prompt("Output file path [export.txt]: ").trim();
        if (path.isEmpty()) path = "export.txt";

        try {
            if (choice.equals("1")) {
                storage.exportToFile(vault.getAllEntries(), path);
                printSuccess("Exported " + vault.getTotalCount() + " entries to " + path);
            } else if (choice.equals("2")) {
                java.nio.file.Files.writeString(java.nio.file.Paths.get(path),
                    vault.exportToCsv());
                printSuccess("CSV exported to " + path);
            }
        } catch (Exception e) {
            printError("Export failed: " + e.getMessage());
        }
    }

    // ── Input helpers ─────────────────────────────────────────────────────────

    /** Prompts for input and returns the trimmed line. */
    private String prompt(String message) {
        System.out.print("  " + message);
        return scanner.nextLine();
    }

    /**
     * Prompts for a password. Uses Console.readPassword() if available
     * (hides input), falls back to plain Scanner in IDEs.
     */
    private String promptPassword(String message) {
        System.out.print("  " + message);
        java.io.Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword();
            return new String(chars);
        }
        // Fallback for IDEs (input is visible)
        return scanner.nextLine();
    }

    /** Prompts for a new password with strength validation and confirm step. */
    private String promptNewPassword() {
        while (true) {
            System.out.println("  " + DIM + "(or type 'gen' to auto-generate)" + RESET);
            String pwd = promptPassword("Password: ");

            if (pwd.equals("gen")) {
                String generated = PasswordUtils.generate(16);
                System.out.println(GREEN + "  Generated: " + generated + RESET);
                return generated;
            }

            try {
                PasswordUtils.validate(pwd);
            } catch (WeakPasswordException e) {
                printError(e.getMessage());
                continue;
            }

            String confirm = promptPassword("Confirm:  ");
            if (!pwd.equals(confirm)) {
                printError("Passwords do not match. Try again.");
                continue;
            }

            String strength = PasswordEntry.evaluateStrength(pwd);
            System.out.println(GREEN + "  Strength: " + PasswordUtils.strengthBar(strength) + RESET);
            return pwd;
        }
    }

    /** Prompts for multi-line input, terminated by an empty line. */
    private String promptMultiline(String header) {
        System.out.println("  " + header);
        StringBuilder sb = new StringBuilder();
        String line;
        while (!(line = scanner.nextLine()).isEmpty()) {
            sb.append(line).append("\n");
        }
        return sb.toString().trim();
    }

    /** Prompts the user to pick a category from the enum values. */
    private Category promptCategory() {
        System.out.println("  Categories:");
        Category[] cats = Category.values();
        for (int i = 0; i < cats.length; i++) {
            System.out.println("    [" + (i + 1) + "] " + cats[i].getDisplayName());
        }
        while (true) {
            String input = prompt("Category [1-" + cats.length + "]: ").trim();
            try {
                int idx = Integer.parseInt(input) - 1;
                if (idx >= 0 && idx < cats.length) return cats[idx];
            } catch (NumberFormatException ignored) {}
            printWarning("Invalid selection. Enter a number between 1 and " + cats.length + ".");
        }
    }

    // ── Print helpers ─────────────────────────────────────────────────────────

    private void printHeader(String title) {
        System.out.println();
        System.out.println(BOLD + "  ── " + title + " " + "─".repeat(Math.max(0, 38 - title.length())) + RESET);
    }

    private void printSuccess(String msg) {
        System.out.println(GREEN + "  ✔ " + msg + RESET);
    }

    private void printError(String msg) {
        System.out.println(RED + "  ✖ " + msg + RESET);
    }

    private void printWarning(String msg) {
        System.out.println(YELLOW + "  ⚠ " + msg + RESET);
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 3) + "..." : s;
    }
}
