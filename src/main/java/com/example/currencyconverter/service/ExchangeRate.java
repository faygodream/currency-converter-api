package com.example.currencyconverter.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Exchange rate of a single currency pair, as published on {@code date}.
 */
public record ExchangeRate(String from, String to, BigDecimal rate, LocalDate date) {
}
