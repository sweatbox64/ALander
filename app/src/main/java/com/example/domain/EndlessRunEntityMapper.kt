package com.example.domain

object EndlessRunEntityMapper {
    fun parseCsv(csv: String): Set<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}
