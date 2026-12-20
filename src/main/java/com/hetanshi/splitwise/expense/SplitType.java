package com.hetanshi.splitwise.expense;

/** How an expense's amount is divided between the people sharing it. */
public enum SplitType {
    EQUAL,       // everyone pays the same
    EXACT,       // each person's amount is given in rupees
    PERCENTAGE,  // each person's percentage is given
    SHARES       // each person's number of shares is given (e.g. 2:1:1)
}
