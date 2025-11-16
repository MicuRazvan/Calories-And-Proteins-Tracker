package org.example;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

public class FoodTableModel extends AbstractTableModel {

    private final String[] columnNames = {"Aliment", "Calories", "Proteins", "Quantity", "Total Kcal", "Total Proteins", "Total Day Kcal", "Total Day Proteins", "Action"};
    private final List<Object[]> data = new ArrayList<>();

    public void addNewRow() {
        addRow(new Object[]{"air", 0, 0.0, 0.0});
    }

    public void addRow(Object[] row) {
        data.add(row);
        fireTableRowsInserted(data.size() - 1, data.size() - 1);
        fireTableRowsUpdated(data.size(), data.size());
    }

    public void clearData() {
        int rowCount = data.size();
        if (rowCount == 0) return;
        data.clear();
        fireTableRowsDeleted(0, rowCount - 1);
    }

    public void removeRow(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < data.size()) {
            data.remove(rowIndex);
            fireTableRowsDeleted(rowIndex, rowIndex);
            fireTableRowsUpdated(data.size(), data.size());
        }
    }

    public List<Object[]> getData() {
        return data;
    }

    @Override
    public int getRowCount() {
        return data.size() + 1;
    }

    @Override
    public int getColumnCount() {
        return columnNames.length;
    }

    @Override
    public String getColumnName(int column) {
        return columnNames[column];
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        if (rowIndex >= data.size()) return false;
        return columnIndex <= 3 || columnIndex == 8;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        if (rowIndex == data.size()) {
            switch (columnIndex) {
                case 6: // Total Day Kcal
                    double totalKcal = data.stream().mapToDouble(row -> (Integer) row[1] * (Double) row[3]).sum();
                    return String.format("%.2f", totalKcal);
                case 7: // Total Day Proteins
                    double totalProteins = data.stream().mapToDouble(row -> (Double) row[2] * (Double) row[3]).sum();
                    return String.format("%.2f", totalProteins);
                default:
                    return "";
            }
        }

        Object[] rowData = data.get(rowIndex);
        switch (columnIndex) {
            case 0: case 1: case 2: case 3:
                return rowData[columnIndex];
            case 4: // Total Kcal
                return String.format("%.2f", (Integer) rowData[1] * (Double) rowData[3]);
            case 5: // Total Proteins
                return String.format("%.2f", (Double) rowData[2] * (Double) rowData[3]);
            case 8:
                return "Delete";
            default:
                return "";
        }
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        if (rowIndex >= data.size()) return;

        Object[] rowData = data.get(rowIndex);
        try {
            switch (columnIndex) {
                case 0: rowData[columnIndex] = aValue; break;
                case 1: rowData[columnIndex] = Integer.parseInt(aValue.toString()); break;
                case 2: rowData[columnIndex] = Double.parseDouble(aValue.toString()); break;
                case 3: rowData[columnIndex] = Double.parseDouble(aValue.toString()); break;
            }
            fireTableCellUpdated(rowIndex, columnIndex);
            fireTableCellUpdated(rowIndex, 4); // update total kcal
            fireTableCellUpdated(rowIndex, 5); // update total proteins
            fireTableRowsUpdated(getRowCount() - 1, getRowCount() - 1); // update total day row
        } catch (NumberFormatException e) {
            System.err.println("Invalid number format entered.");
        }
    }
}