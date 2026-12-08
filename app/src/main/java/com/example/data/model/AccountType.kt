package com.example.data.model

enum class AccountType(val displayName: String) {
    BANK("Bank Account"),
    CASH("Cash"),
    CREDIT_CARD("Credit Card"),
    WALLET("Digital Wallet"),
    INVESTMENT("Investment");

    companion object {
        fun fromString(value: String): AccountType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BANK
        }
    }
}
