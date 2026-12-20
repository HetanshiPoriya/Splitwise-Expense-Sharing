package com.hetanshi.splitwise.expense;

import com.hetanshi.splitwise.group.Group;
import com.hetanshi.splitwise.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paid_by", nullable = false)
    private User paidBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(nullable = false)
    private String description;

    // Money is always BigDecimal, never double. NUMERIC(12,2) in the DB.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    // Stored as the text "EQUAL", not as 0, so reordering the enum can't corrupt data.
    @Enumerated(EnumType.STRING)
    @Column(name = "split_type", nullable = false, length = 20)
    private SplitType splitType;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Splits belong to the expense: saving the expense saves them (cascade),
    // and removing one from this list deletes it (orphanRemoval).
    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExpenseSplit> splits = new ArrayList<>();

    protected Expense() {
    }

    public Expense(Group group, User paidBy, User createdBy, String description,
                   BigDecimal amount, SplitType splitType, LocalDate expenseDate) {
        this.group = group;
        this.paidBy = paidBy;
        this.createdBy = createdBy;
        this.description = description;
        this.amount = amount.setScale(2, RoundingMode.UNNECESSARY);   // 4000 -> 4000.00
        this.splitType = splitType;
        this.expenseDate = expenseDate;
    }

    /** Keeps both sides of the relationship in sync. */
    public void addSplit(User user, BigDecimal amountOwed) {
        splits.add(new ExpenseSplit(this, user, amountOwed));
    }

    public Long getId() {
        return id;
    }

    public Group getGroup() {
        return group;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public SplitType getSplitType() {
        return splitType;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<ExpenseSplit> getSplits() {
        return splits;
    }
}
