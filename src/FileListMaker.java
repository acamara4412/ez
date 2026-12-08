import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class FileListMaker {
    private static ArrayList<String> list = new ArrayList<>();
    private static Scanner in = new Scanner(System.in);
    private static boolean needsToBeSaved = false; // Dirty flag
    private static String currentFileName = null;  // Tracks loaded/saved filename

    public static void main(String[] args) {
        boolean done = false;
        String cmd;

        do {
            displayMenu();
            cmd = getRegExString("Enter a command [A, D, I, M, O, S, C, V, Q]", "[AaDdIiMmOoSsCcVvQq]").toUpperCase();

            try {
                switch (cmd) {
                    case "A":
                        addItem();
                        break;
                    case "D":
                        deleteItem();
                        break;
                    case "I":
                        insertItem();
                        break;
                    case "M":
                        moveItem();
                        break;
                    case "O":
                        openFile();
                        break;
                    case "S":
                        saveCurrentList();
                        break;
                    case "C":
                        clearList();
                        break;
                    case "V":
                        viewList();
                        break;
                    case "Q":
                        done = quitProgram();
                        break;
                }
            } catch (IOException e) {
                System.out.println("\n[File Error]: Something went wrong with the file operation: " + e.getMessage());
            }
        } while (!done);

        System.out.println("Goodbye!");
    }

    // --- MENU DISPLAY ---
    private static void displayMenu() {
        System.out.println("\n==========================================");
        System.out.println("Current File: " + (currentFileName == null ? "[Unsaved New List]" : currentFileName)
                + (needsToBeSaved ? " *" : ""));
        System.out.println("A - Add   | D - Delete | I - Insert | M - Move");
        System.out.println("O - Open  | S - Save   | C - Clear  | V - View | Q - Quit");
        System.out.println("==========================================");
    }

    // --- LIST EDITING METHODS (Set dirty flag = true) ---
    private static void addItem() {
        String item = getNonZeroLenString("Enter the item to add");
        list.add(item);
        needsToBeSaved = true;
        System.out.println("Item added.");
    }

    private static void deleteItem() {
        if (list.isEmpty()) {
            System.out.println("The list is empty. Nothing to delete.");
            return;
        }
        viewList();
        int index = getRangedInt("Enter the item number to delete", 1, list.size()) - 1;
        String removed = list.remove(index);
        needsToBeSaved = true;
        System.out.println("Removed: " + removed);
    }

    private static void insertItem() {
        String item = getNonZeroLenString("Enter the item to insert");
        int index = getRangedInt("Enter the position number to insert at", 1, list.size() + 1) - 1;
        list.add(index, item);
        needsToBeSaved = true;
        System.out.println("Item inserted.");
    }

    private static void moveItem() {
        if (list.size() < 2) {
            System.out.println("Need at least 2 items in the list to move.");
            return;
        }
        viewList();
        int fromIndex = getRangedInt("Enter the item number you want to move", 1, list.size()) - 1;
        int toIndex = getRangedInt("Enter the new position number for this item", 1, list.size()) - 1;

        String itemToMove = list.remove(fromIndex);
        list.add(toIndex, itemToMove);
        needsToBeSaved = true;
        System.out.println("Moved '" + itemToMove + "' to position " + (toIndex + 1) + ".");
    }

    private static void clearList() {
        if (list.isEmpty()) {
            System.out.println("The list is already empty.");
            return;
        }
        if (getYNConfirm("Are you sure you want to clear the entire list?")) {
            list.clear();
            needsToBeSaved = true;
            System.out.println("List cleared.");
        }
    }

    private static void viewList() {
        System.out.println("\n--- Current List ---");
        if (list.isEmpty()) {
            System.out.println("[The list is currently empty]");
        } else {
            for (int i = 0; i < list.size(); i++) {
                System.out.printf("%3d: %s%n", (i + 1), list.get(i));
            }
        }
        System.out.println("--------------------");
    }

    // --- FILE & STATE MANAGEMENT METHODS (Throw IOException to main) ---
    private static void openFile() throws IOException {
        if (needsToBeSaved) {
            if (getYNConfirm("You have unsaved changes! Do you want to save your current list before opening a new one?")) {
                saveCurrentList();
            }
        }

        JFileChooser chooser = new JFileChooser();
        File workingDirectory = new File(System.getProperty("user.dir"));
        chooser.setCurrentDirectory(workingDirectory);

        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = chooser.getSelectedFile();
            Path filePath = selectedFile.toPath();

            List<String> lines = Files.readAllLines(filePath);
            list.clear();
            list.addAll(lines);

            currentFileName = selectedFile.getName();
            needsToBeSaved = false; // Freshly loaded file is clean
            System.out.println("Loaded file: " + currentFileName);
            viewList();
        } else {
            System.out.println("File open canceled.");
        }
    }

    private static void saveCurrentList() throws IOException {
        if (currentFileName == null) {
            String baseName = getNonZeroLenString("Enter a base filename to save (without .txt)");
            if (!baseName.toLowerCase().endsWith(".txt")) {
                baseName += ".txt";
            }
            currentFileName = baseName;
        }
        saveFile(currentFileName);
    }

    // Common static file-saving helper method using Java NIO
    private static void saveFile(String fileName) throws IOException {
        Path filePath = Paths.get(System.getProperty("user.dir"), fileName);
        Files.write(filePath, list);
        needsToBeSaved = false;
        System.out.println("Saved list to " + fileName);
    }

    private static boolean quitProgram() throws IOException {
        if (needsToBeSaved) {
            if (getYNConfirm("You have unsaved changes! Would you like to save before quitting?")) {
                saveCurrentList();
            } else {
                if (!getYNConfirm("Are you sure you want to quit without saving? All changes will be lost.")) {
                    return false; // Cancel quit
                }
            }
        }
        return true;
    }

    // --- SIMPLE INPUT HELPERS (Replaces SafeInput) ---
    private static String getNonZeroLenString(String prompt) {
        String retString;
        do {
            System.out.print(prompt + ": ");
            retString = in.nextLine().trim();
        } while (retString.isEmpty());
        return retString;
    }

    private static String getRegExString(String prompt, String regEx) {
        String response;
        boolean gotAVal = false;
        do {
            System.out.print(prompt + ": ");
            response = in.nextLine().trim();
            if (response.matches(regEx)) {
                gotAVal = true;
            } else {
                System.out.println("Invalid input. Try again.");
            }
        } while (!gotAVal);
        return response;
    }

    private static int getRangedInt(String prompt, int low, int high) {
        int retVal = 0;
        boolean done = false;
        do {
            System.out.print(prompt + " [" + low + " - " + high + "]: ");
            if (in.hasNextInt()) {
                retVal = in.nextInt();
                in.nextLine(); // clear buffer
                if (retVal >= low && retVal <= high) {
                    done = true;
                } else {
                    System.out.println("Number is out of range [" + low + " - " + high + "].");
                }
            } else {
                System.out.println("Invalid number. Try again.");
                in.nextLine(); // clear bad input
            }
        } while (!done);
        return retVal;
    }

    private static boolean getYNConfirm(String prompt) {
        String response = getRegExString(prompt + " [Y/N]", "[YyNn]");
        return response.equalsIgnoreCase("Y");
    }
}