package com.example.expense_tracker.service.implementation;

import com.example.expense_tracker.model.Expense;
import com.example.expense_tracker.model.User;
import com.example.expense_tracker.repository.ExpenseRepository;
import com.example.expense_tracker.service.ExcelService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Iterator;
import java.util.List;

@Service
public class ExcelServiceImpl implements ExcelService {

    private final ExpenseRepository expenseRepository;

    public ExcelServiceImpl(ExpenseRepository expenseRepository) {
        this.expenseRepository = expenseRepository;
    }

    @Override
    public void exportExpenses(List<Expense> expenses, HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"expenses.xlsx\"");

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Расходы");

            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Дата");
            headerRow.createCell(1).setCellValue("Описание");
            headerRow.createCell(2).setCellValue("Категория");
            headerRow.createCell(3).setCellValue("Сумма");

            int rowNum = 1;
            for (Expense expense : expenses) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(expense.getDate().toString());
                row.createCell(1).setCellValue(expense.getDescription());
                row.createCell(2).setCellValue(expense.getCategory());
                row.createCell(3).setCellValue(expense.getAmount().doubleValue());
            }
            workbook.write(response.getOutputStream());
        }
    }

    @Override
    public void importExpenses(MultipartFile file, User user) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();

            if (rows.hasNext()) {
                rows.next();
            }

            while (rows.hasNext()) {
                Row currentRow = rows.next();
                try {
                    String dateStr = currentRow.getCell(0).getStringCellValue();
                    String description = currentRow.getCell(1).getStringCellValue();
                    String category = currentRow.getCell(2).getStringCellValue();
                    double amount = currentRow.getCell(3).getNumericCellValue();

                    Expense expense = new Expense();
                    expense.setDate(LocalDate.parse(dateStr));
                    expense.setDescription(description);
                    expense.setCategory(category);
                    expense.setAmount(BigDecimal.valueOf(amount));
                    expense.setUser(user);

                    expenseRepository.save(expense);
                } catch (Exception e) {
                    System.err.println("Ошибка при чтении строки: " + e.getMessage());
                }
            }
        }
    }
}