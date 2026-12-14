package com.hms.ui.shell;

import com.hms.domain.DomainException;

import javax.swing.JTextField;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class DateField extends JTextField {

    public DateField() {
        super(10);
        putClientProperty("JTextField.placeholderText", "yyyy-mm-dd");
        setToolTipText("Format: yyyy-MM-dd");
    }

    /** @return the date, or null if the field is blank. */
    public LocalDate getDate() {
        String s = getText().trim();
        if (s.isEmpty()) return null;
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            throw new DomainException("Date must be in the format yyyy-MM-dd (e.g. 2026-12-31).");
        }
    }

    public void setDate(LocalDate d) {
        setText(d == null ? "" : d.toString());
    }
}
