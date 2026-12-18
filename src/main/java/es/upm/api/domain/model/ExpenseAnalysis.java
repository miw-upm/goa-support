package es.upm.api.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public record ExpenseAnalysis(DocumentType documentType, Supplier supplier, String invoiceNumber,
                              LocalDate issueDate, String description, List<Expense> expenses,
                              BigDecimal withholdingTax, BigDecimal total, Boolean balanced, List<String> warnings) {

    public enum DocumentType { INVOICE, TICKET, RECEIPT, OTHER }

    public record Supplier(String name, String identity) {
    }

    public record Expense(BigDecimal baseAmount, Integer vatRate, BigDecimal vatAmount, String taxCategory) {
        private boolean validVat() {
            return baseAmount != null && vatRate != null && vatAmount != null
                    && baseAmount.multiply(BigDecimal.valueOf(vatRate)).movePointLeft(2)
                    .setScale(2, RoundingMode.HALF_UP).compareTo(vatAmount) == 0;
        }
    }

    public ExpenseAnalysis {
        expenses = expenses == null ? List.of() : List.copyOf(expenses);
        var messages = warnings == null ? new ArrayList<String>() : new ArrayList<>(warnings);
        // Verify the figures independently of the model's answer.
        balanced = false;
        if (expenses.isEmpty() || total == null || withholdingTax == null) {
            messages.add("Faltan importes para comprobar el total");
        } else if (!expenses.stream().allMatch(Expense::validVat)) {
            messages.add("Revisar el desglose de IVA, incompleto o incorrecto");
        } else {
            var calculated = expenses.stream().map(line -> line.baseAmount().add(line.vatAmount()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(withholdingTax);
            balanced = calculated.compareTo(total) == 0;
            if (!balanced) {
                messages.add("El total no coincide con las bases más el IVA menos la retención");
            }
        }
        warnings = List.copyOf(messages);
    }
}
