package com.example.stock.service;

import java.math.BigDecimal;

public record StatsStock(long nbProduits, BigDecimal valeurStock, long nbAlertes, long nbRuptures, long nbEntrepots) {
}
