package org.example;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

public class Main {

    public static Map<String, double[]> foodDataMap = new HashMap<>();

    public static void main(String[] args) {
        loadSamplesCsv();
        SwingUtilities.invokeLater(Main::createAndShowStartUI);
    }

    private static void loadSamplesCsv() {
        String filePath = "samples.csv";
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            br.readLine(); // Skip header line
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                if (values.length == 3) {
                    String foodName = values[0].trim().replace("\"", "");
                    try {
                        int calories = Integer.parseInt(values[1].trim());
                        double proteins = Double.parseDouble(values[2].trim());
                        foodDataMap.put(foodName, new double[]{calories, proteins});
                    } catch (NumberFormatException e) {
                        System.err.println("Skipping row with invalid number format: " + line);
                    }
                } else {
                    System.err.println("Skipping malformed row in samples.csv (expected 3 columns): " + line);
                }
            }
            System.out.println("Loaded " + foodDataMap.size() + " food items from CSV.");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Could not find or read samples.csv.\nPlease ensure it has three columns: name,calories,proteins", "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void rewriteSamplesCsv() {
        String filePath = "samples.csv";
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath, false))) { // false to overwrite
            pw.println("name,calories,proteins");
            Map<String, double[]> sortedMap = new TreeMap<>(foodDataMap);
            for (Map.Entry<String, double[]> entry : sortedMap.entrySet()) {
                String name = entry.getKey();
                if (name.contains(",")) {
                    name = "\"" + name + "\"";
                }
                pw.printf("%s,%d,%.1f%n", name, (int) entry.getValue()[0], entry.getValue()[1]);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Error rewriting samples.csv: " + e.getMessage(), "File Write Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    public static void createAndShowStartUI() {
        JFrame startFrame = new JFrame("Calorie Tracker");
        startFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        startFrame.setSize(300, 250); // Increased height for the new button
        startFrame.setLocationRelativeTo(null);

        // create UI components
        JButton newDayButton = new JButton("New Day");
        JButton loadDayButton = new JButton("Load Day");
        JButton calorieGraphButton = new JButton("Show Calories Graph");
        JButton proteinGraphButton = new JButton("Show Protein Graph");

        // set up layout
        JPanel panel = new JPanel(new GridLayout(4, 1, 10, 10)); // Changed to 4 rows
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.add(newDayButton);
        panel.add(loadDayButton);
        panel.add(calorieGraphButton);
        panel.add(proteinGraphButton); // Added new button

        // actions to the buttons
        newDayButton.addActionListener(e -> showNewDayDialog(startFrame));
        loadDayButton.addActionListener(e -> showLoadDayDialog(startFrame));
        calorieGraphButton.addActionListener(e -> showCalorieGraph(startFrame));
        proteinGraphButton.addActionListener(e -> showProteinGraph(startFrame)); // Action for new button

        startFrame.add(panel);
        startFrame.setVisible(true);
    }

    private static void showNewDayDialog(JFrame parentFrame) {
        JTextField dayNameField = new JTextField(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE));
        JPanel panel = new JPanel(new GridLayout(2, 1));
        panel.add(new JLabel("Enter a name for the new day:"));
        panel.add(dayNameField);

        int result = JOptionPane.showConfirmDialog(parentFrame, panel, "Create New Day", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String dayName = dayNameField.getText();
            if (dayName != null && !dayName.trim().isEmpty()) {
                parentFrame.dispose();
                MainWindow mainWindow = new MainWindow(dayName.trim());
                mainWindow.setVisible(true);
            } else {
                JOptionPane.showMessageDialog(parentFrame, "Day name cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static void showLoadDayDialog(JFrame parentFrame) {
        File daysDir = new File("days");
        if (!daysDir.exists() || !daysDir.isDirectory() || daysDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".csv")).length == 0) {
            JOptionPane.showMessageDialog(parentFrame, "No saved days found in the 'days' directory.", "No Days Found", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String[] savedDays = Arrays.stream(daysDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".csv")))
                .map(file -> file.getName().replace(".csv", "")).toArray(String[]::new);

        String chosenDay = (String) JOptionPane.showInputDialog(parentFrame, "Choose a day to load:", "Load Day", JOptionPane.PLAIN_MESSAGE, null, savedDays, savedDays[0]);

        if (chosenDay != null) {
            parentFrame.dispose();
            File dayFile = new File(daysDir, chosenDay + ".csv");
            MainWindow mainWindow = new MainWindow(chosenDay, dayFile);
            mainWindow.setVisible(true);
        }
    }

    private static void showCalorieGraph(JFrame parentFrame) {
        File daysDir = new File("days");
        if (!daysDir.exists() || !daysDir.isDirectory()) {
            JOptionPane.showMessageDialog(parentFrame, "The 'days' directory does not exist.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Map<LocalDate, Double> calorieData = new TreeMap<>();
        File[] dayFiles = daysDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".csv"));

        if (dayFiles == null || dayFiles.length == 0) {
            JOptionPane.showMessageDialog(parentFrame, "No saved day files found in the 'days' directory.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        for (File dayFile : dayFiles) {
            String fileName = dayFile.getName().replace(".csv", "");
            try {
                LocalDate date = LocalDate.parse(fileName);
                double totalCalories = calculateTotalCalories(dayFile);
                calorieData.put(date, totalCalories);
            } catch (DateTimeParseException e) {
                System.out.println("Skipping file with non-date name: " + dayFile.getName());
            }
        }

        if (calorieData.isEmpty()) {
            JOptionPane.showMessageDialog(parentFrame, "No valid day files with date names (e.g., YYYY-MM-DD.csv) were found.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        new ChartViewer(calorieData, "Calorie Intake Over Time", "Total Calories (kcal)", "Total Calories");
    }

    private static void showProteinGraph(JFrame parentFrame) {
        File daysDir = new File("days");
        if (!daysDir.exists() || !daysDir.isDirectory()) {
            JOptionPane.showMessageDialog(parentFrame, "The 'days' directory does not exist.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Map<LocalDate, Double> proteinData = new TreeMap<>();
        File[] dayFiles = daysDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".csv"));

        if (dayFiles == null || dayFiles.length == 0) {
            JOptionPane.showMessageDialog(parentFrame, "No saved day files found in the 'days' directory.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        for (File dayFile : dayFiles) {
            String fileName = dayFile.getName().replace(".csv", "");
            try {
                LocalDate date = LocalDate.parse(fileName);
                double totalProteins = calculateTotalProteins(dayFile);

                // Only add days with more than 0 protein to the graph
                if (totalProteins > 0) {
                    proteinData.put(date, totalProteins);
                }

            } catch (DateTimeParseException e) {
                System.out.println("Skipping file with non-date name: " + dayFile.getName());
            }
        }

        if (proteinData.isEmpty()) {
            JOptionPane.showMessageDialog(parentFrame, "No days with protein data were found.", "No Data", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Calling the generic ChartViewer with protein-specific titles
        new ChartViewer(proteinData, "Protein Intake Over Time", "Total Proteins (g)", "Total Proteins");
    }

    private static double calculateTotalCalories(File dayFile) {
        double total = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(dayFile))) {
            String line;
            boolean inFoodSection = false;
            while ((line = br.readLine()) != null) {
                if (line.trim().startsWith("# FOOD DIARY")) {
                    inFoodSection = true;
                    br.readLine(); // skip header
                    continue;
                }

                if (inFoodSection) {
                    String[] parts = line.replace("\"", "").split(",");
                    try {
                        // Calories are always at index 1
                        int calories = Integer.parseInt(parts[1].trim());
                        // Quantity is always the last part
                        double quantity = Double.parseDouble(parts[parts.length - 1].trim());
                        total += calories * quantity;
                    } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                        System.err.println("Skipping malformed food entry in file: " + dayFile.getName() + " | Line: " + line);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + dayFile.getName());
            e.printStackTrace();
        }
        return total;
    }

    private static double calculateTotalProteins(File dayFile) {
        double total = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(dayFile))) {
            String line;
            boolean inFoodSection = false;
            while ((line = br.readLine()) != null) {
                if (line.trim().startsWith("# FOOD DIARY")) {
                    inFoodSection = true;
                    br.readLine(); // skip header
                    continue;
                }

                if (inFoodSection) {
                    String[] parts = line.replace("\"", "").split(",");
                    try {
                        if (parts.length == 4) {
                            double protein = Double.parseDouble(parts[2].trim());
                            double quantity = Double.parseDouble(parts[3].trim());
                            total += protein * quantity;
                        }
                    } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                        System.err.println("Skipping malformed food entry in file: " + dayFile.getName() + " | Line: " + line);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + dayFile.getName());
            e.printStackTrace();
        }
        return total;
    }
}