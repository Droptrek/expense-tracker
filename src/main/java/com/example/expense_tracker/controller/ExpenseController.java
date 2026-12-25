package com.example.expense_tracker.controller;

import com.example.expense_tracker.model.Expense;
import com.example.expense_tracker.model.User;
import com.example.expense_tracker.service.ExcelService;
import com.example.expense_tracker.service.ExpenseService;
import com.example.expense_tracker.service.UserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;
    private final UserService userService;
    private final ExcelService excelService;

    @Value("${app.currency-symbol:₽}")
    private String currencySymbol;

    public ExpenseController(ExpenseService expenseService, UserService userService, ExcelService excelService) {
        this.expenseService = expenseService;
        this.userService = userService;
        this.excelService = excelService;
    }

    @GetMapping({"/", "/expenses"})
    public String listExpenses(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "reset", required = false) String reset,
            Authentication authentication,
            HttpSession session,
            Model model) {

        if ("true".equals(reset)) {
            session.removeAttribute("f_category");
            session.removeAttribute("f_from");
            session.removeAttribute("f_to");
            session.removeAttribute("f_sort");
            return "redirect:/expenses";
        }

        if (category != null || from != null || to != null || sort != null) {
            session.setAttribute("f_category", category);
            session.setAttribute("f_from", from != null ? from.toString() : null);
            session.setAttribute("f_to", to != null ? to.toString() : null);
            session.setAttribute("f_sort", sort);
        } else {

            category = (String) session.getAttribute("f_category");
            String fromStr = (String) session.getAttribute("f_from");
            String toStr = (String) session.getAttribute("f_to");
            sort = (String) session.getAttribute("f_sort");

            if (fromStr != null) from = LocalDate.parse(fromStr);
            if (toStr != null) to = LocalDate.parse(toStr);
            if (sort == null) sort = "date_desc";
        }

        User currentUser = userService.findByUsername(authentication.getName());
        List<Expense> expenses = expenseService.filterExpenses(currentUser, category, from, to);


        Comparator<Expense> comparator = switch (sort) {
            case "date_asc" -> Comparator.comparing(Expense::getDate);
            case "desc_asc" -> Comparator.comparing(Expense::getDescription);
            case "desc_desc" -> Comparator.comparing(Expense::getDescription).reversed();
            case "cat_asc" -> Comparator.comparing(Expense::getCategory);
            case "cat_desc" -> Comparator.comparing(Expense::getCategory).reversed();
            case "amount_asc" -> Comparator.comparing(Expense::getAmount);
            case "amount_desc" -> Comparator.comparing(Expense::getAmount).reversed();
            default -> Comparator.comparing(Expense::getDate).reversed();
        };

        expenses = expenses.stream().sorted(comparator).toList();
        BigDecimal total = expenseService.calculateTotal(expenses);

        model.addAttribute("expenses", expenses);
        model.addAttribute("total", total);
        model.addAttribute("currencySymbol", currencySymbol);
        model.addAttribute("category", category);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("sort", sort);

        return "expenses/list";
    }

    @GetMapping("/expenses/charts")
    public String showCharts(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(value = "reset", required = false) String reset,
            Authentication authentication,
            HttpSession session,
            Model model) {

        if ("true".equals(reset)) {
            session.removeAttribute("f_category");
            session.removeAttribute("f_from");
            session.removeAttribute("f_to");
            return "redirect:/expenses/charts";
        }

        if (category == null && from == null && to == null) {
            category = (String) session.getAttribute("f_category");
            String fromStr = (String) session.getAttribute("f_from");
            String toStr = (String) session.getAttribute("f_to");
            if (fromStr != null) from = LocalDate.parse(fromStr);
            if (toStr != null) to = LocalDate.parse(toStr);
        }

        User currentUser = userService.findByUsername(authentication.getName());
        List<Expense> expenses = expenseService.filterExpenses(currentUser, category, from, to);

        Map<LocalDate, BigDecimal> dateTotals = expenses.stream()
                .collect(Collectors.groupingBy(
                        Expense::getDate,
                        TreeMap::new,
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)
                ));

        List<String> labels = dateTotals.keySet().stream()
                .map(date -> date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
                .collect(Collectors.toList());

        List<BigDecimal> values = new ArrayList<>(dateTotals.values());

        model.addAttribute("chartLabels", labels);
        model.addAttribute("chartValues", values);

        model.addAttribute("category", category);
        model.addAttribute("from", from);
        model.addAttribute("to", to);

        return "expenses/charts";
    }

    @GetMapping("/expenses/new")
    public String showAddForm(Model model) {
        model.addAttribute("expense", new Expense());
        return "expenses/addForm";
    }

    @PostMapping("/expenses/create")
    public String createExpense(@Valid @ModelAttribute("expense") Expense expense,
                                BindingResult bindingResult,
                                Authentication authentication) {
        if (bindingResult.hasErrors()) {
            return "expenses/addForm";
        }
        User currentUser = userService.findByUsername(authentication.getName());
        expense.setUser(currentUser);
        expenseService.createExpense(expense);
        return "redirect:/expenses";
    }

    @GetMapping("/expenses/edit/{id}")
    public String showEditForm(@PathVariable Long id, Authentication authentication, Model model) {
        User currentUser = userService.findByUsername(authentication.getName());
        Expense expense = expenseService.getExpenseById(id);
        if (!expense.getUser().getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException("У вас нет прав на редактирование этой записи");
        }
        model.addAttribute("expense", expense);
        return "expenses/editForm";
    }

    @PostMapping("/expenses/update/{id}")
    public String updateExpense(@PathVariable Long id,
                                @Valid @ModelAttribute("expense") Expense expense,
                                BindingResult bindingResult,
                                Authentication authentication) {
        if (bindingResult.hasErrors()) {
            return "expenses/editForm";
        }
        User currentUser = userService.findByUsername(authentication.getName());
        Expense existingExpense = expenseService.getExpenseById(id);
        if (!existingExpense.getUser().getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException("У вас нет прав на редактирование этой записи");
        }
        expenseService.updateExpense(id, expense.getDescription(), expense.getAmount(), expense.getCategory(), expense.getDate());
        return "redirect:/expenses";
    }

    @PostMapping("/expenses/delete/{id}")
    public String deleteExpense(@PathVariable Long id, Authentication authentication) {
        User currentUser = userService.findByUsername(authentication.getName());
        Expense expense = expenseService.getExpenseById(id);
        if (!expense.getUser().getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException("У вас нет прав на удаление этой записи");
        }
        expenseService.deleteExpense(id);
        return "redirect:/expenses";
    }

    @GetMapping("/expenses/export")
    public void exportToExcel(Authentication authentication,
                              @RequestParam(value = "category", required = false) String category,
                              @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                              HttpSession session,
                              HttpServletResponse response) throws IOException {

        if (category == null && from == null && to == null) {
            category = (String) session.getAttribute("f_category");
            String fromStr = (String) session.getAttribute("f_from");
            String toStr = (String) session.getAttribute("f_to");
            if (fromStr != null) from = LocalDate.parse(fromStr);
            if (toStr != null) to = LocalDate.parse(toStr);
        }

        User currentUser = userService.findByUsername(authentication.getName());
        List<Expense> expenses = expenseService.filterExpenses(currentUser, category, from, to);
        excelService.exportExpenses(expenses, response);
    }

    @PostMapping("/expenses/import")
    public String importFromExcel(@RequestParam("file") MultipartFile file, Authentication authentication) {
        try {
            User currentUser = userService.findByUsername(authentication.getName());
            excelService.importExpenses(file, currentUser);
        } catch (IOException e) {
            System.err.println("Ошибка импорта: " + e.getMessage());
        }
        return "redirect:/expenses";
    }
}