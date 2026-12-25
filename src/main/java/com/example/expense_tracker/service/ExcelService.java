package com.example.expense_tracker.service;

import com.example.expense_tracker.model.Expense;
import com.example.expense_tracker.model.User;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface ExcelService {
    void exportExpenses(List<Expense> expenses, HttpServletResponse response) throws IOException;
    void importExpenses(MultipartFile file, User user) throws IOException;
}